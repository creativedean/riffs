// SPDX-License-Identifier: AGPL-3.0-or-later

package io.github.creativedean.riffs.ui.recurrence

import androidx.compose.foundation.border
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import io.github.creativedean.riffs.R
import io.github.creativedean.riffs.recurrence.RecurrenceChoice

/** CMP-003: the short form of the rule, outlined; a one-off reminder has none. */
@Composable
internal fun RecurrenceTag(recurrence: RecurrenceChoice) {
    val label =
        when (recurrence) {
            RecurrenceChoice.NONE -> return
            RecurrenceChoice.DAILY -> R.string.recurrence_chip_daily
            RecurrenceChoice.WEEKLY -> R.string.recurrence_chip_weekly
        }
    Text(
        text = stringResource(label).uppercase(),
        style = MaterialTheme.typography.labelSmall,
        modifier =
            Modifier
                .border(1.dp, LocalContentColor.current, MaterialTheme.shapes.extraSmall)
                .padding(horizontal = 8.dp, vertical = 4.dp),
    )
}
