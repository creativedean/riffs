// SPDX-License-Identifier: AGPL-3.0-or-later

package io.github.creativedean.riffs.ui.create

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import io.github.creativedean.riffs.capture.UrlError
import java.time.LocalDate
import java.time.LocalTime

private val PREVIEW_DATE: LocalDate = LocalDate.of(2026, 11, 20)
private val PREVIEW_TIME: LocalTime = LocalTime.of(9, 0)
private val NO_FORM = FormCallbacks({}, {}, {}, {}, {})
private val NO_SUBMIT = SubmitCallbacks({}, {}, {}, {}, {}, {})

@Preview(showBackground = true)
@Composable
private fun CreateReminderEmptyPreview() {
    MaterialTheme {
        CreateReminderScreen(
            CreateReminderUiState(date = PREVIEW_DATE, time = PREVIEW_TIME),
            NO_FORM,
            NO_SUBMIT,
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun CreateReminderInvalidLinkPreview() {
    MaterialTheme {
        CreateReminderScreen(
            CreateReminderUiState(
                link = "not a link",
                date = PREVIEW_DATE,
                time = PREVIEW_TIME,
                linkError = UrlError.InvalidUrl,
            ),
            NO_FORM,
            NO_SUBMIT,
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun CreateReminderUnknownHostPreview() {
    MaterialTheme {
        CreateReminderScreen(
            CreateReminderUiState(
                link = "https://example.com/song",
                date = PREVIEW_DATE,
                time = PREVIEW_TIME,
                unknownHost = "example.com",
            ),
            NO_FORM,
            NO_SUBMIT,
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun CreateReminderDuplicatePreview() {
    MaterialTheme {
        CreateReminderScreen(
            CreateReminderUiState(
                link = "https://open.spotify.com/track/1",
                date = PREVIEW_DATE,
                time = PREVIEW_TIME,
                duplicateOf = "existing",
            ),
            NO_FORM,
            NO_SUBMIT,
        )
    }
}
