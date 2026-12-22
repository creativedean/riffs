// SPDX-License-Identifier: AGPL-3.0-or-later

package io.github.creativedean.riffs.ui.recurrence

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import io.github.creativedean.riffs.R
import io.github.creativedean.riffs.recurrence.RecurrenceChoice

/**
 * SCR-004: the repeat choice and its summary in natural language. It holds no state and no rule: the form
 * that embeds it keeps [choice] and builds the rule from it once the first occurrence is known.
 */
@Composable
internal fun RecurrenceSection(
    choice: RecurrenceChoice,
    onChoice: (RecurrenceChoice) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(stringResource(R.string.field_repeat), style = MaterialTheme.typography.labelLarge)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            RecurrenceChoice.entries.forEach { option ->
                FilterChip(
                    selected = option == choice,
                    onClick = { onChoice(option) },
                    label = { Text(stringResource(option.label())) },
                )
            }
        }
        Text(stringResource(choice.summary()), style = MaterialTheme.typography.bodyMedium)
    }
}

private fun RecurrenceChoice.label(): Int =
    when (this) {
        RecurrenceChoice.None -> R.string.recurrence_none
        RecurrenceChoice.Daily -> R.string.recurrence_daily
        RecurrenceChoice.Weekly -> R.string.recurrence_weekly
    }

private fun RecurrenceChoice.summary(): Int =
    when (this) {
        RecurrenceChoice.None -> R.string.recurrence_none_summary
        RecurrenceChoice.Daily -> R.string.recurrence_daily_summary
        RecurrenceChoice.Weekly -> R.string.recurrence_weekly_summary
    }
