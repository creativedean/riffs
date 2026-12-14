// SPDX-License-Identifier: AGPL-3.0-or-later

package io.github.creativedean.riffs.ui.detail

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import io.github.creativedean.riffs.reminders.OccurrenceState
import java.time.LocalDateTime

private val PREVIEW_DETAIL =
    ReminderDetailUi(
        itemId = "a",
        title = "https://open.spotify.com/track/1",
        url = "https://open.spotify.com/track/1",
        savedAt = LocalDateTime.parse("2026-11-10T09:15"),
        effectiveLocal = LocalDateTime.parse("2026-11-20T18:30"),
        state = OccurrenceState.PENDING,
        lastCompleted = null,
        openFailed = false,
    )

@Preview(showBackground = true)
@Composable
private fun ReminderDetailPreview() {
    MaterialTheme { ReminderDetailContent(ReminderDetailUiState.Content(PREVIEW_DETAIL), {}, {}) }
}

@Preview(showBackground = true)
@Composable
private fun ReminderDetailOpenFailedPreview() {
    MaterialTheme {
        ReminderDetailContent(
            ReminderDetailUiState.Content(PREVIEW_DETAIL.copy(openFailed = true)),
            {},
            {},
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun ReminderDetailCompletedPreview() {
    MaterialTheme {
        ReminderDetailContent(
            ReminderDetailUiState.Content(
                PREVIEW_DETAIL.copy(
                    state = OccurrenceState.COMPLETED,
                    effectiveLocal = null,
                    lastCompleted = LocalDateTime.parse("2026-11-14T20:00"),
                ),
            ),
            {},
            {},
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun ReminderDetailErrorPreview() {
    MaterialTheme { ReminderDetailContent(ReminderDetailUiState.Error, {}, {}) }
}
