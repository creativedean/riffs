// SPDX-License-Identifier: AGPL-3.0-or-later

package io.github.creativedean.riffs.ui

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import io.github.creativedean.riffs.R

private enum class TopLevel(
    val destination: Destination,
    @StringRes val label: Int,
    @DrawableRes val icon: Int,
) {
    REMINDERS(Destination.Reminders, R.string.nav_reminders, R.drawable.ic_notification),
    SETTINGS(Destination.Settings, R.string.nav_settings, R.drawable.ic_settings),
}

/** Puts the bottom navigation under the two top-level screens; every other screen is shown alone. */
@Composable
internal fun TopLevelFrame(
    current: Destination,
    onSelect: (BackStack) -> Unit,
    content: @Composable () -> Unit,
) {
    if (TopLevel.entries.none { it.destination == current }) {
        content()
        return
    }
    Column {
        Box(modifier = Modifier.weight(1f)) { content() }
        NavigationBar {
            TopLevel.entries.forEach { item ->
                NavigationBarItem(
                    selected = item.destination == current,
                    onClick = {
                        val list = BackStack()
                        onSelect(if (item == TopLevel.REMINDERS) list else list.push(item.destination))
                    },
                    icon = { Icon(painterResource(item.icon), contentDescription = null) },
                    label = { Text(stringResource(item.label)) },
                )
            }
        }
    }
}
