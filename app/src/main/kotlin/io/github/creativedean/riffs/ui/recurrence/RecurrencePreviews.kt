// SPDX-License-Identifier: AGPL-3.0-or-later

package io.github.creativedean.riffs.ui.recurrence

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import io.github.creativedean.riffs.recurrence.RecurrenceChoice

@Preview(showBackground = true)
@Composable
private fun RecurrenceSectionNonePreview() = Preview(RecurrenceChoice.NONE)

@Preview(showBackground = true)
@Composable
private fun RecurrenceSectionDailyPreview() = Preview(RecurrenceChoice.DAILY)

@Preview(showBackground = true, fontScale = 2f)
@Composable
private fun RecurrenceSectionWeeklyLargeTextPreview() = Preview(RecurrenceChoice.WEEKLY)

@Composable
private fun Preview(choice: RecurrenceChoice) {
    MaterialTheme { RecurrenceSection(choice = choice, onChoice = {}) }
}
