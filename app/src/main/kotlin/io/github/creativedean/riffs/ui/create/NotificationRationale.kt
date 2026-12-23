// SPDX-License-Identifier: AGPL-3.0-or-later

package io.github.creativedean.riffs.ui.create

import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import io.github.creativedean.riffs.R

/**
 * Why the application needs notifications, shown when the first reminder is created and before the
 * system prompt (FR-NOT-006, D-020). Declining is fine: the reminder is saved either way, and the
 * list explains what is lost.
 */
@Composable
internal fun NotificationRationale(
    onContinue: () -> Unit,
    onNotNow: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onNotNow,
        title = { Text(stringResource(R.string.notification_rationale_title)) },
        text = { Text(stringResource(R.string.notification_rationale)) },
        confirmButton = { Button(onClick = onContinue) { Text(stringResource(R.string.continue_action)) } },
        dismissButton = { TextButton(onClick = onNotNow) { Text(stringResource(R.string.not_now)) } },
    )
}
