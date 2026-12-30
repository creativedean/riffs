// SPDX-License-Identifier: AGPL-3.0-or-later

package io.github.creativedean.riffs.ui.recovery

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.github.creativedean.riffs.backup.ExportResult
import io.github.creativedean.riffs.backup.FileLocation
import io.github.creativedean.riffs.backup.MigrationBackup
import io.github.creativedean.riffs.database.LocalData
import io.github.creativedean.riffs.database.OpenResult
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * State of the data recovery gate (SCR-015). [onDeleted] runs after the file is gone and
 * [onRecovered] after a retry reads it again or a confirmed migration finishes.
 */
internal class DataRecoveryViewModel(
    private val data: LocalData,
    private val migrationBackup: MigrationBackup,
    private val onDeleted: () -> Unit,
    private val onRecovered: suspend () -> Unit,
    private val dispatcher: CoroutineDispatcher = Dispatchers.IO,
) : ViewModel() {
    private val state = MutableStateFlow<DataRecoveryUiState>(DataRecoveryUiState.Opening)
    val uiState: StateFlow<DataRecoveryUiState> = state.asStateFlow()

    init {
        attempt { data.open() }
        // The other activity may replace the instance while this screen stays on.
        viewModelScope.launch { data.instance.collect { recheck() } }
        viewModelScope.launch {
            data.damaged.collect { damaged ->
                if (damaged && state.value !is DataRecoveryUiState.Damaged) {
                    state.value = DataRecoveryUiState.Damaged()
                }
            }
        }
    }

    /** The other activity may have recovered the data meanwhile, or a temporary failure may be over. */
    fun recheck() {
        if (!state.value.blocked) return
        viewModelScope.launch {
            val found = data.open()
            val shown = state.value
            if (!shown.blocked) return@launch
            // Found again as damaged, or still waiting for the migration confirmation: keep the screen.
            if (found == OpenResult.DAMAGED && shown is DataRecoveryUiState.Damaged) return@launch
            if (found == OpenResult.MIGRATION_REQUIRED && shown is DataRecoveryUiState.MigrationRequired) {
                return@launch
            }
            state.value = found.toState()
            if (found == OpenResult.READABLE && shown !is DataRecoveryUiState.Damaged) onRecovered()
        }
    }

    fun retry() {
        if (!state.value.blocked) return
        attempt(then = onRecovered) { data.reopen() }
    }

    fun requestDelete() {
        if (state.value is DataRecoveryUiState.Damaged) state.value = DataRecoveryUiState.Damaged(true)
    }

    fun keepData() {
        val shown = state.value
        if (shown is DataRecoveryUiState.Damaged && shown.confirmingDelete) {
            state.value = DataRecoveryUiState.Damaged()
        }
        if (shown is DataRecoveryUiState.MigrationRequired && shown.confirming) {
            state.value = shown.copy(confirming = false)
        }
    }

    /** Deletes only from the open confirmation, so one action alone never removes anything. */
    fun confirmDelete() {
        if (state.value != DataRecoveryUiState.Damaged(confirmingDelete = true)) return
        attempt {
            if (data.delete()) onDeleted()
            data.open()
        }
    }

    /** The file name the system picker suggests for the migration backup. */
    val suggestedFileName: String = migrationBackup.suggestedFileName()

    /** [destination] is null when the user left the picker without choosing one. */
    fun onExportDestination(destination: FileLocation?) {
        val shown = state.value as? DataRecoveryUiState.MigrationRequired ?: return
        if (shown.exporting || shown.confirming) return
        if (destination == null) {
            state.value = shown.copy(message = MigrationMessage.EXPORT_CANCELLED)
        } else {
            state.value = shown.copy(exporting = true, message = null)
            viewModelScope.launch {
                val result =
                    try {
                        withContext(dispatcher + NonCancellable) { migrationBackup.export(destination) }
                    } catch (cancellation: CancellationException) {
                        throw cancellation
                    } catch (_: Exception) {
                        ExportResult.Failure(partialFileMayRemain = false)
                    }
                val current = state.value as? DataRecoveryUiState.MigrationRequired ?: return@launch
                state.value =
                    when (result) {
                        ExportResult.Success -> {
                            current.copy(
                                exported = true,
                                exporting = false,
                                message = MigrationMessage.EXPORT_SUCCESS,
                            )
                        }

                        ExportResult.TooLarge -> {
                            current.copy(
                                exported = false,
                                exporting = false,
                                message = MigrationMessage.EXPORT_TOO_LARGE,
                            )
                        }

                        is ExportResult.Failure -> {
                            current.copy(
                                exported = false,
                                exporting = false,
                                message =
                                    if (result.partialFileMayRemain) {
                                        MigrationMessage.EXPORT_PARTIAL
                                    } else {
                                        MigrationMessage.EXPORT_ERROR
                                    },
                            )
                        }
                    }
            }
        }
    }

    fun requestMigrate() {
        val shown = state.value as? DataRecoveryUiState.MigrationRequired ?: return
        if (shown.exported && !shown.exporting) state.value = shown.copy(confirming = true)
    }

    /** Runs the destructive migration only from the open confirmation after a successful backup. */
    fun confirmMigration() {
        val shown = state.value as? DataRecoveryUiState.MigrationRequired ?: return
        if (!shown.exported || !shown.confirming) return
        attempt(then = onRecovered) { data.migrate() }
    }

    /** [then] runs only once the state is ready, so damage it finds still replaces the state. */
    private fun attempt(
        then: suspend () -> Unit = {},
        open: suspend () -> OpenResult,
    ) {
        state.value = DataRecoveryUiState.Opening
        viewModelScope.launch {
            val found = open()
            state.value = found.toState()
            if (found == OpenResult.READABLE) then()
        }
    }

    private val DataRecoveryUiState.blocked: Boolean
        get() =
            this is DataRecoveryUiState.Damaged ||
                this == DataRecoveryUiState.Unavailable ||
                this is DataRecoveryUiState.MigrationRequired

    private fun OpenResult.toState(): DataRecoveryUiState =
        when (this) {
            OpenResult.READABLE -> DataRecoveryUiState.Ready
            OpenResult.UNAVAILABLE -> DataRecoveryUiState.Unavailable
            OpenResult.DAMAGED -> DataRecoveryUiState.Damaged()
            OpenResult.MIGRATION_REQUIRED -> DataRecoveryUiState.MigrationRequired()
        }
}
