// SPDX-License-Identifier: AGPL-3.0-or-later

package io.github.creativedean.riffs.ui.postpone

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import io.github.creativedean.riffs.reminders.PostponeOptions
import io.github.creativedean.riffs.reminders.ScheduleError
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime

private val PREVIEW_STATE =
    PostponeUiState(
        options =
            PostponeOptions(
                laterToday = LocalDateTime.parse("2026-11-15T13:00"),
                tomorrow = LocalDateTime.parse("2026-11-16T09:00"),
                inSevenDays = LocalDateTime.parse("2026-11-22T09:00"),
            ),
        time = LocalTime.parse("09:00"),
    )

@Preview(showBackground = true)
@Composable
private fun PostponeScreenPreview() {
    MaterialTheme { PreviewContent(PREVIEW_STATE) }
}

@Preview(showBackground = true)
@Composable
private fun PostponePickingPreview() {
    MaterialTheme { PreviewContent(PREVIEW_STATE.copy(picking = true, date = LocalDate.parse("2026-11-25"))) }
}

@Preview(showBackground = true)
@Composable
private fun PostponePastDatePreview() {
    MaterialTheme {
        PreviewContent(
            PREVIEW_STATE.copy(
                picking = true,
                date = LocalDate.parse("2026-11-10"),
                scheduleError = ScheduleError.PastDate,
            ),
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun PostponeStorageErrorPreview() {
    MaterialTheme { PreviewContent(PREVIEW_STATE.copy(storageFailed = true)) }
}

@Composable
private fun PreviewContent(state: PostponeUiState) {
    PostponeScreen(state, PostponeCallbacks({}, {}, {}, {}, {}, {}))
}
