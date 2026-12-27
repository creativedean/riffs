// SPDX-License-Identifier: AGPL-3.0-or-later

package io.github.creativedean.riffs.ui.settings

import android.os.Build
import androidx.annotation.StringRes
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.github.creativedean.riffs.R
import io.github.creativedean.riffs.backup.Backup
import io.github.creativedean.riffs.backup.BackupImport
import io.github.creativedean.riffs.backup.ExportReadiness
import io.github.creativedean.riffs.backup.ExportResult
import io.github.creativedean.riffs.backup.FileLocation
import io.github.creativedean.riffs.backup.ImportError
import io.github.creativedean.riffs.backup.ImportResult
import io.github.creativedean.riffs.database.StorageFailure
import io.github.creativedean.riffs.preferences.Preferences
import io.github.creativedean.riffs.preferences.PreferencesEntity
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.Clock
import java.time.LocalDateTime

/** The backup work in progress; no other is started meanwhile. */
internal enum class BackupWork { EXPORT, IMPORT }

/** The outcome of the last backup action, with the copy that reports it (docs/ui-copy.md). */
internal enum class SettingsMessage(
    @StringRes val text: Int,
) {
    EXPORT_NO_DATA(R.string.export_no_data),
    EXPORT_SUCCESS(R.string.export_success),
    EXPORT_CANCELLED(R.string.export_cancelled),
    EXPORT_TOO_LARGE(R.string.export_too_large),
    EXPORT_ERROR(R.string.export_error),
    EXPORT_PARTIAL(R.string.export_partial_warning),
    IMPORT_SUCCESS(R.string.import_success),
    IMPORT_ERROR(R.string.import_error),
    IMPORT_TOO_LARGE(R.string.import_too_large),
    IMPORT_RESCHEDULE_ERROR(R.string.import_reschedule_error),
}

/** What `preferences` recorded about this device; [lastBackup] is in its current time zone. */
internal data class SettingsRecords(
    val notificationsRequested: Boolean,
    val lastBackup: LocalDateTime?,
)

/**
 * The copy of the notification status, or null while it is not yet known whether a permission that
 * is [off] was ever asked for.
 */
@StringRes
internal fun notificationStatus(
    off: Boolean,
    records: SettingsRecords?,
): Int? =
    when {
        !off -> R.string.notification_status_on

        // Before Android 13 there is no permission to request: off means the user turned them off.
        Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU -> R.string.notification_status_off

        records == null -> null

        records.notificationsRequested -> R.string.notification_status_off

        else -> R.string.notification_status_unset
    }

internal data class SettingsUiState(
    val working: BackupWork? = null,
    /** Set when the screen must ask for a destination; cleared by `onExportDestinationAsked`. */
    val exportFileName: String? = null,
    /** A file that passed validation and waits for the user to confirm the replacement. */
    val importSource: FileLocation? = null,
    val message: SettingsMessage? = null,
    /** Null until it is read, or when it cannot be, so no wrong status is shown meanwhile. */
    val records: SettingsRecords? = null,
)

private const val SUBSCRIBE_TIMEOUT_MS = 5_000L

/** SCR-011: the export and import entries, over `backup`, and what `preferences` recorded. */
internal class SettingsViewModel(
    private val backup: Backup,
    private val backupImport: BackupImport,
    preferences: Preferences,
    clock: Clock,
    private val dispatcher: CoroutineDispatcher = Dispatchers.IO,
) : ViewModel() {
    private val mutableUiState = MutableStateFlow(SettingsUiState())
    private val records =
        preferences
            .observe()
            .map<PreferencesEntity, SettingsRecords?> { stored ->
                val lastBackup = stored.lastBackupAt?.let { LocalDateTime.ofInstant(it, clock.zone) }
                SettingsRecords(stored.notificationsRequested, lastBackup)
            }.catch { if (it is StorageFailure) emit(null) else throw it }
            .onStart { emit(null) }

    val uiState: StateFlow<SettingsUiState> =
        combine(mutableUiState, records) { state, records -> state.copy(records = records) }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(SUBSCRIBE_TIMEOUT_MS), SettingsUiState())

    fun requestExport() =
        perform(BackupWork.EXPORT, SettingsMessage.EXPORT_ERROR) {
            when (backup.readiness()) {
                ExportReadiness.READY -> SettingsUiState(exportFileName = backup.suggestedFileName())
                ExportReadiness.NO_DATA -> SettingsUiState(message = SettingsMessage.EXPORT_NO_DATA)
                ExportReadiness.TOO_LARGE -> SettingsUiState(message = SettingsMessage.EXPORT_TOO_LARGE)
                ExportReadiness.INVALID -> SettingsUiState(message = SettingsMessage.EXPORT_ERROR)
            }
        }

    fun onExportDestinationAsked() = mutableUiState.update { it.copy(exportFileName = null) }

    /** [destination] is null when the user left the picker without choosing one. */
    fun onExportDestination(destination: FileLocation?) {
        if (destination == null) {
            mutableUiState.value = SettingsUiState(message = SettingsMessage.EXPORT_CANCELLED)
            return
        }
        perform(BackupWork.EXPORT, SettingsMessage.EXPORT_ERROR) {
            SettingsUiState(message = backup.export(destination).message())
        }
    }

    fun onImportSource(source: FileLocation?) {
        if (source == null) return
        perform(BackupWork.IMPORT, SettingsMessage.IMPORT_ERROR) {
            val error = backupImport.check(source)
            if (error == null) SettingsUiState(importSource = source) else SettingsUiState(message = error.message())
        }
    }

    fun cancelImport() = mutableUiState.update { it.copy(importSource = null) }

    fun confirmImport() {
        val source = mutableUiState.value.importSource ?: return
        perform(BackupWork.IMPORT, SettingsMessage.IMPORT_ERROR) {
            SettingsUiState(message = backupImport.import(source).message())
        }
    }

    /**
     * Runs one backup action off the main thread. It is not cancelled with the screen: a half-written
     * file, or restored data without its alarms, is worse than a result nobody reads.
     */
    private fun perform(
        work: BackupWork,
        failure: SettingsMessage,
        action: suspend () -> SettingsUiState,
    ) {
        if (mutableUiState.value.working != null) return
        mutableUiState.value = SettingsUiState(working = work)
        viewModelScope.launch {
            mutableUiState.value =
                try {
                    withContext(dispatcher + NonCancellable) { action() }
                } catch (cancellation: CancellationException) {
                    throw cancellation
                } catch (_: Exception) {
                    SettingsUiState(message = failure)
                }
        }
    }
}

private fun ExportResult.message(): SettingsMessage =
    when (this) {
        ExportResult.Success -> {
            SettingsMessage.EXPORT_SUCCESS
        }

        ExportResult.TooLarge -> {
            SettingsMessage.EXPORT_TOO_LARGE
        }

        is ExportResult.Failure -> {
            if (partialFileMayRemain) SettingsMessage.EXPORT_PARTIAL else SettingsMessage.EXPORT_ERROR
        }
    }

private fun ImportResult.message(): SettingsMessage =
    when (this) {
        ImportResult.Success -> SettingsMessage.IMPORT_SUCCESS
        is ImportResult.Rejected -> error.message()
        is ImportResult.RestoredWithoutSchedule -> SettingsMessage.IMPORT_RESCHEDULE_ERROR
    }

private fun ImportError.message(): SettingsMessage =
    if (this == ImportError.FILE_TOO_LARGE) SettingsMessage.IMPORT_TOO_LARGE else SettingsMessage.IMPORT_ERROR
