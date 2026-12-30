// SPDX-License-Identifier: AGPL-3.0-or-later

package io.github.creativedean.riffs.ui.recovery

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import io.github.creativedean.riffs.R

/** SCR-015, and the wait before it: what shows while the data cannot be used. */
@Composable
internal fun DataRecoveryScreen(
    state: DataRecoveryUiState,
    actions: DataRecoveryActions,
    modifier: Modifier = Modifier,
) {
    Surface(modifier = modifier.fillMaxSize().safeDrawingPadding()) {
        Column(
            modifier = Modifier.verticalScroll(rememberScrollState()).padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically),
        ) {
            when (state) {
                is DataRecoveryUiState.Damaged -> {
                    Damaged(actions)
                    if (state.confirmingDelete) DeleteDataConfirmation(actions)
                }

                DataRecoveryUiState.Unavailable -> {
                    CannotOpen(R.string.db_unavailable_body, actions.onRetry)
                }

                is DataRecoveryUiState.MigrationRequired -> {
                    MigrationRequired(state, actions)
                    if (state.confirming) MigrationConfirmation(actions)
                }

                DataRecoveryUiState.Opening, DataRecoveryUiState.Ready -> {
                    Text(stringResource(R.string.opening_data))
                }
            }
        }
    }
}

@Composable
private fun Damaged(actions: DataRecoveryActions) {
    CannotOpen(R.string.db_recover_body, actions.onRetry)
    OutlinedButton(onClick = actions.onDelete, modifier = Modifier.fillMaxWidth()) {
        Text(stringResource(R.string.db_delete_confirm))
    }
}

/** What both failures share. It removes nothing: only [Damaged] adds the way to delete. */
@Composable
private fun CannotOpen(
    @StringRes body: Int,
    onRetry: () -> Unit,
) {
    Text(
        text = stringResource(R.string.db_recover_title),
        style = MaterialTheme.typography.headlineSmall,
        modifier = Modifier.semantics { heading() },
    )
    Text(stringResource(body))
    Button(onClick = onRetry, modifier = Modifier.fillMaxWidth()) {
        Text(stringResource(R.string.db_retry))
    }
}

/** "Keep data" is filled and takes the first focus; back and a tap outside also keep the data. */
@Composable
private fun DeleteDataConfirmation(actions: DataRecoveryActions) {
    val keepFocus = remember { FocusRequester() }
    AlertDialog(
        onDismissRequest = actions.onKeep,
        title = { Text(stringResource(R.string.db_delete_title)) },
        text = { Text(stringResource(R.string.db_delete_body)) },
        confirmButton = {
            // Inside the dialog's own composition, where the button is attached to the focus tree.
            LaunchedEffect(Unit) { keepFocus.requestFocus() }
            Button(onClick = actions.onKeep, modifier = Modifier.focusRequester(keepFocus)) {
                Text(stringResource(R.string.db_delete_keep))
            }
        },
        dismissButton = {
            OutlinedButton(onClick = actions.onConfirmDelete) { Text(stringResource(R.string.db_delete_confirm)) }
        },
    )
}

/** The old schema is kept until a backup has been written and the update confirmed (data-model.md §5). */
@Composable
private fun MigrationRequired(
    state: DataRecoveryUiState.MigrationRequired,
    actions: DataRecoveryActions,
) {
    Text(
        text = stringResource(R.string.db_migrate_title),
        style = MaterialTheme.typography.headlineSmall,
        modifier = Modifier.semantics { heading() },
    )
    Text(stringResource(R.string.db_migrate_body))
    val status =
        if (state.exporting) {
            stringResource(R.string.export_preparing)
        } else {
            state.message?.let { stringResource(it.text) }
        }
    status?.let {
        Text(
            text = it,
            modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
        )
    }
    OutlinedButton(
        onClick = actions.migration.onExport,
        enabled = !state.exporting && !state.confirming,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Text(stringResource(R.string.db_migrate_export))
    }
    if (state.exported) {
        Button(
            onClick = actions.migration.onMigrate,
            enabled = !state.exporting,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(stringResource(R.string.db_migrate_confirm))
        }
    }
}

/** "Keep data" is filled and takes the first focus; back and a tap outside also keep the old schema. */
@Composable
private fun MigrationConfirmation(actions: DataRecoveryActions) {
    val keepFocus = remember { FocusRequester() }
    AlertDialog(
        onDismissRequest = actions.onKeep,
        title = { Text(stringResource(R.string.db_migrate_confirm_title)) },
        text = { Text(stringResource(R.string.db_migrate_confirm_body)) },
        confirmButton = {
            LaunchedEffect(Unit) { keepFocus.requestFocus() }
            Button(onClick = actions.onKeep, modifier = Modifier.focusRequester(keepFocus)) {
                Text(stringResource(R.string.db_delete_keep))
            }
        },
        dismissButton = {
            OutlinedButton(onClick = actions.migration.onConfirmMigrate) {
                Text(stringResource(R.string.db_migrate_confirm))
            }
        },
    )
}

private val PreviewActions = DataRecoveryActions({}, {}, {}, {})

@Preview
@Composable
private fun OpeningPreview() {
    MaterialTheme { DataRecoveryScreen(DataRecoveryUiState.Opening, PreviewActions) }
}

@Preview
@Composable
private fun DamagedPreview() {
    MaterialTheme { DataRecoveryScreen(DataRecoveryUiState.Damaged(), PreviewActions) }
}

@Preview
@Composable
private fun UnavailablePreview() {
    MaterialTheme { DataRecoveryScreen(DataRecoveryUiState.Unavailable, PreviewActions) }
}

@Preview
@Composable
private fun ConfirmingDeletePreview() {
    MaterialTheme { DataRecoveryScreen(DataRecoveryUiState.Damaged(confirmingDelete = true), PreviewActions) }
}

@Preview
@Composable
private fun MigrationRequiredPreview() {
    MaterialTheme {
        DataRecoveryScreen(DataRecoveryUiState.MigrationRequired(exported = true), PreviewActions)
    }
}
