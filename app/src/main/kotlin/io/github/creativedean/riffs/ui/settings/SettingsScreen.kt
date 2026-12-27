// SPDX-License-Identifier: AGPL-3.0-or-later

package io.github.creativedean.riffs.ui.settings

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.creativedean.riffs.R
import io.github.creativedean.riffs.backup.Backup
import io.github.creativedean.riffs.backup.FileLocation
import io.github.creativedean.riffs.ui.NotificationsNotice
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter

// D-033: the content is validated whatever type the provider declares.
private val IMPORT_TYPES = arrayOf(Backup.MIME_TYPE, "text/plain")

private val BACKUP_DATE: DateTimeFormatter = DateTimeFormatter.ofPattern("d MMM yyyy, HH:mm")

/** Stateful entry: owns the two system file pickers and hands what they return to the view model. */
@Composable
internal fun SettingsRoute(
    viewModel: SettingsViewModel,
    notifications: NotificationsNotice,
    onAbout: () -> Unit,
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val create =
        rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument(Backup.MIME_TYPE)) {
            viewModel.onExportDestination(it?.toLocation())
        }
    val open =
        rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) {
            viewModel.onImportSource(it?.toLocation())
        }
    LaunchedEffect(state.exportFileName) {
        state.exportFileName?.let {
            create.launch(it)
            viewModel.onExportDestinationAsked()
        }
    }
    if (state.importSource != null) {
        ImportConfirmation(onConfirm = viewModel::confirmImport, onCancel = viewModel::cancelImport)
    }
    SettingsScreen(
        uiState = state,
        notifications = notifications,
        actions = SettingsActions(viewModel::requestExport, { open.launch(IMPORT_TYPES) }, onAbout),
    )
}

private fun Uri.toLocation() = FileLocation(toString())

internal class SettingsActions(
    val onExport: () -> Unit,
    val onImport: () -> Unit,
    val onAbout: () -> Unit,
)

@Composable
internal fun SettingsScreen(
    uiState: SettingsUiState,
    notifications: NotificationsNotice,
    actions: SettingsActions,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(24.dp),
    ) {
        Text(
            text = stringResource(R.string.nav_settings),
            style = MaterialTheme.typography.headlineMedium,
            modifier = Modifier.semantics { heading() },
        )
        NotificationsSection(notifications, uiState.records)
        BackupSection(uiState, actions)
        Section(R.string.settings_app) {
            Text("${stringResource(R.string.label_version)} ${installedVersion()}")
            SettingsButton(R.string.label_about, actions.onAbout)
        }
    }
}

@Composable
private fun NotificationsSection(
    notifications: NotificationsNotice,
    records: SettingsRecords?,
) {
    Section(R.string.settings_notifications) {
        notificationStatus(notifications.off, records)?.let {
            Text(stringResource(it), style = MaterialTheme.typography.bodyLarge)
        }
        Note(R.string.notification_approx)
        Note(R.string.notification_public)
        Note(R.string.notification_lock_note)
        SettingsButton(R.string.open_settings, notifications.onOpenSettings)
    }
}

@Composable
private fun BackupSection(
    uiState: SettingsUiState,
    actions: SettingsActions,
) {
    Section(R.string.settings_data_backup) {
        Text(stringResource(R.string.data_local))
        uiState.records?.let { records ->
            val lastBackup = records.lastBackup
            Text(
                if (lastBackup == null) {
                    stringResource(R.string.backup_empty)
                } else {
                    stringResource(R.string.last_backup, BACKUP_DATE.format(lastBackup))
                },
            )
        }
        Note(R.string.backup_warning)
        Note(R.string.export_local_only)
        val idle = uiState.working == null
        SettingsButton(R.string.export_data, actions.onExport, enabled = idle)
        SettingsButton(R.string.import_data, actions.onImport, enabled = idle)
        val status = if (uiState.working == BackupWork.EXPORT) R.string.export_preparing else uiState.message?.text
        status?.let {
            Text(stringResource(it), modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite })
        }
    }
}

@Composable
private fun Section(
    @StringRes title: Int,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = stringResource(title),
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier.semantics { heading() },
        )
        content()
    }
}

@Composable
private fun Note(
    @StringRes text: Int,
) {
    Text(
        text = stringResource(text),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

@Composable
private fun SettingsButton(
    @StringRes label: Int,
    onClick: () -> Unit,
    enabled: Boolean = true,
) {
    OutlinedButton(onClick = onClick, enabled = enabled, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
        Text(stringResource(label))
    }
}

@Preview
@Composable
private fun SettingsPreview() =
    SettingsScreen(
        SettingsUiState(records = SettingsRecords(notificationsRequested = false, lastBackup = null)),
        NotificationsNotice(off = true),
        SettingsActions({}, {}, {}),
    )

@Preview
@Composable
private fun SettingsExportingPreview() =
    SettingsScreen(
        SettingsUiState(
            working = BackupWork.EXPORT,
            records = SettingsRecords(true, LocalDateTime.parse("2026-11-15T09:00")),
        ),
        NotificationsNotice(off = true),
        SettingsActions({}, {}, {}),
    )

@Preview
@Composable
private fun SettingsMessagePreview() =
    SettingsScreen(
        SettingsUiState(message = SettingsMessage.IMPORT_ERROR),
        NotificationsNotice(),
        SettingsActions({}, {}, {}),
    )
