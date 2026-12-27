// SPDX-License-Identifier: AGPL-3.0-or-later

package io.github.creativedean.riffs.ui.settings

import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import io.github.creativedean.riffs.R

/** The replacement is never made without this confirmation (FR-BKP-004). */
@Composable
internal fun ImportConfirmation(
    onConfirm: () -> Unit,
    onCancel: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onCancel,
        title = { Text(stringResource(R.string.import_data)) },
        text = { Text(stringResource(R.string.import_summary)) },
        confirmButton = { Button(onClick = onCancel) { Text(stringResource(R.string.cancel)) } },
        dismissButton = { OutlinedButton(onClick = onConfirm) { Text(stringResource(R.string.import_confirm)) } },
    )
}
