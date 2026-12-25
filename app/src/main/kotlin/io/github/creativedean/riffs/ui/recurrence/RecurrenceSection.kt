// SPDX-License-Identifier: AGPL-3.0-or-later

package io.github.creativedean.riffs.ui.recurrence

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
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
        Column(Modifier.selectableGroup()) {
            RecurrenceChoice.entries.forEach { option ->
                RecurrenceOption(option, selected = option == choice, onSelect = { onChoice(option) })
            }
        }
        Text(stringResource(choice.summary()), style = MaterialTheme.typography.bodyMedium)
    }
}

/** One radio row (CMP-011): the whole row is the touch target and the label wraps instead of clipping. */
@Composable
private fun RecurrenceOption(
    option: RecurrenceChoice,
    selected: Boolean,
    onSelect: () -> Unit,
) {
    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .selectable(selected = selected, onClick = onSelect, role = Role.RadioButton),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        RadioButton(selected = selected, onClick = null)
        Text(
            stringResource(option.label()),
            modifier = Modifier.padding(start = 16.dp),
            style = MaterialTheme.typography.bodyLarge,
        )
    }
}

private fun RecurrenceChoice.label(): Int =
    when (this) {
        RecurrenceChoice.NONE -> R.string.recurrence_none
        RecurrenceChoice.DAILY -> R.string.recurrence_daily
        RecurrenceChoice.WEEKLY -> R.string.recurrence_weekly
    }

internal fun RecurrenceChoice.summary(): Int =
    when (this) {
        RecurrenceChoice.NONE -> R.string.recurrence_none_summary
        RecurrenceChoice.DAILY -> R.string.recurrence_daily_summary
        RecurrenceChoice.WEEKLY -> R.string.recurrence_weekly_summary
    }
