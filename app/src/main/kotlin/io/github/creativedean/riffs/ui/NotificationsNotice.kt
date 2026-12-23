// SPDX-License-Identifier: AGPL-3.0-or-later

package io.github.creativedean.riffs.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import io.github.creativedean.riffs.R

/** The permission warning of the list (FR-NOT-006): shown while notifications are off. */
@Immutable
internal data class NotificationsNotice(
    val off: Boolean = false,
    val onOpenSettings: () -> Unit = {},
)

/** What the list can ask of its host: the user's intents, plus the permission warning it shows. */
@Immutable
internal class RemindersActions(
    val onOpen: (itemId: String) -> Unit,
    val onCreate: () -> Unit,
    val onRetry: () -> Unit,
    val notice: NotificationsNotice,
)

/** Delivery may be affected, so the list says so and offers the way to the system settings. */
@Composable
internal fun NotificationsOffCard(onOpenSettings: () -> Unit) {
    Card(modifier = Modifier.fillMaxWidth().padding(16.dp)) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(stringResource(R.string.notifications_off), style = MaterialTheme.typography.bodyMedium)
            OutlinedButton(onClick = onOpenSettings, modifier = Modifier.heightIn(min = 48.dp)) {
                Text(stringResource(R.string.open_settings))
            }
        }
    }
}
