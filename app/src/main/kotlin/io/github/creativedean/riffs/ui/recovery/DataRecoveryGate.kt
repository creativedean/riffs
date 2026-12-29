// SPDX-License-Identifier: AGPL-3.0-or-later

package io.github.creativedean.riffs.ui.recovery

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import io.github.creativedean.riffs.AppContainer
import io.github.creativedean.riffs.RiffsApplication
import io.github.creativedean.riffs.backup.Backup
import io.github.creativedean.riffs.backup.FileLocation
import io.github.creativedean.riffs.schedule.recover
import io.github.creativedean.riffs.ui.ScreenStores

/**
 * The blocking startup state (SCR-015): [content] shows only while the data can be read, over the
 * graph of the database open at that moment.
 */
@Composable
internal fun DataRecoveryGate(
    application: RiffsApplication,
    content: @Composable (AppContainer) -> Unit,
) {
    val viewModel =
        viewModel<DataRecoveryViewModel>(
            factory =
                viewModelFactory {
                    initializer {
                        DataRecoveryViewModel(
                            data = application.localData,
                            migrationBackup = application.migrationBackup,
                            onDeleted = { application.container.notifier.dismissAll() },
                            onRecovered = { application.container.alarms.recover() },
                        )
                    }
                },
        )
    val exportPicker =
        rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument(Backup.MIME_TYPE)) {
            viewModel.onExportDestination(it?.let { uri -> FileLocation(uri.toString()) })
        }
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val database by application.localData.instance.collectAsStateWithLifecycle()
    // The same store RiffsApp takes its screens from: both ask the activity for it by type.
    val screens: ScreenStores = viewModel()
    LifecycleResumeEffect(viewModel) {
        viewModel.recheck()
        onPauseOrDispose {}
    }
    if (state == DataRecoveryUiState.Ready) {
        // Before the content composes, so no screen reads an instance that was closed.
        val container = remember(database) { screens.over(application.container) }
        // What was saved on screen before a deletion is dropped, as on first launch (D-027).
        key(application.localData.deletions) { content(container) }
    } else {
        DataRecoveryScreen(
            state = state,
            actions =
                DataRecoveryActions(
                    onRetry = viewModel::retry,
                    onDelete = viewModel::requestDelete,
                    onKeep = viewModel::keepData,
                    onConfirmDelete = viewModel::confirmDelete,
                    migration =
                        MigrationActions(
                            onExport = { exportPicker.launch(viewModel.suggestedFileName) },
                            onMigrate = viewModel::requestMigrate,
                            onConfirmMigrate = viewModel::confirmMigration,
                        ),
                ),
        )
    }
}
