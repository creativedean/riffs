// SPDX-License-Identifier: AGPL-3.0-or-later

package io.github.creativedean.riffs.ui.create

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import io.github.creativedean.riffs.R
import io.github.creativedean.riffs.items.ContentType
import io.github.creativedean.riffs.items.ItemDetails
import io.github.creativedean.riffs.items.TextLimit
import io.github.creativedean.riffs.ui.label

private const val NOTES_MIN_LINES = 3

/** The optional name, which stays next to the link it names (SCR-002). */
@Composable
internal fun NameField(
    details: ItemDetails,
    onDetailsChange: (ItemDetails) -> Unit,
) {
    OutlinedTextField(
        value = details.title.orEmpty(),
        onValueChange = {
            val title = TextLimit.TITLE.limit(details.title.orEmpty(), it)
            onDetailsChange(details.copy(title = title.ifEmpty { null }))
        },
        modifier = Modifier.fillMaxWidth(),
        label = { Text(stringResource(R.string.field_name)) },
        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
        singleLine = true,
    )
}

/** The optional type and notes, after the schedule so they never push it off the screen. */
@Composable
internal fun TypeAndNotesFields(
    details: ItemDetails,
    onDetailsChange: (ItemDetails) -> Unit,
) {
    Column {
        Text(stringResource(R.string.field_type), style = MaterialTheme.typography.titleSmall)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            ContentType.entries.forEach { type ->
                val selected = details.contentType == type
                FilterChip(
                    selected = selected,
                    // Tapping the selected type again leaves the type unknown.
                    onClick = { onDetailsChange(details.copy(contentType = type.takeUnless { selected })) },
                    label = { Text(stringResource(type.label())) },
                )
            }
        }
    }
    OutlinedTextField(
        value = details.notes.orEmpty(),
        onValueChange = {
            val notes = TextLimit.NOTES.limit(details.notes.orEmpty(), it)
            onDetailsChange(details.copy(notes = notes.ifEmpty { null }))
        },
        modifier = Modifier.fillMaxWidth(),
        label = { Text(stringResource(R.string.field_notes)) },
        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
        minLines = NOTES_MIN_LINES,
    )
}
