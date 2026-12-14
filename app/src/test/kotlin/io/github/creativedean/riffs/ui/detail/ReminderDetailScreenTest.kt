// SPDX-License-Identifier: AGPL-3.0-or-later

package io.github.creativedean.riffs.ui.detail

import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ApplicationProvider
import com.google.common.truth.Truth.assertThat
import io.github.creativedean.riffs.R
import io.github.creativedean.riffs.reminders.OccurrenceState
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.time.LocalDateTime

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [DETAIL_SCREEN_TEST_SDK])
class ReminderDetailScreenTest {
    @get:Rule
    val compose = createComposeRule()

    private val calls = mutableListOf<String>()

    private fun text(id: Int): String =
        ApplicationProvider.getApplicationContext<android.content.Context>().getString(id)

    private fun show(state: ReminderDetailUiState) {
        compose.setContent {
            ReminderDetailContent(state, onOpenContent = { calls += "open" }, onRetry = { calls += "retry" })
        }
    }

    private val detail =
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

    @Test
    fun the_detail_shows_the_link_dates_and_state() {
        show(ReminderDetailUiState.Content(detail))

        compose.onNodeWithText("https://open.spotify.com/track/1").assertExists()
        compose.onNodeWithText(text(R.string.label_saved)).assertExists()
        compose.onNodeWithText("10 Nov 2026, 09:15", substring = true).assertExists()
        compose.onNodeWithText(text(R.string.label_next_occurrence)).assertExists()
        compose.onNodeWithText("20 Nov 2026, 18:30", substring = true).assertExists()
        compose.onNodeWithText(text(R.string.label_state)).assertExists()
        compose.onNodeWithText(text(R.string.state_pending)).assertExists()
    }

    @Test
    fun the_link_row_opens_the_content() {
        show(ReminderDetailUiState.Content(detail))

        compose.onNodeWithText(text(R.string.open_content)).performClick()

        assertThat(calls).containsExactly("open")
    }

    @Test
    fun no_error_is_shown_before_an_open_fails() {
        show(ReminderDetailUiState.Content(detail))

        compose.onNodeWithText(text(R.string.open_content_error)).assertDoesNotExist()
    }

    @Test
    fun a_failed_open_shows_its_message_and_keeps_the_reminder_visible() {
        show(ReminderDetailUiState.Content(detail.copy(openFailed = true)))

        compose.onNodeWithText(text(R.string.open_content_error)).assertExists()
        compose.onNodeWithText("20 Nov 2026, 18:30", substring = true).assertExists()
        compose.onNodeWithText(text(R.string.open_content)).assertExists()
    }

    @Test
    fun an_overdue_state_is_named() {
        show(ReminderDetailUiState.Content(detail.copy(state = OccurrenceState.OVERDUE)))
        compose.onNodeWithText(text(R.string.state_overdue)).assertExists()
    }

    @Test
    fun a_postponed_state_is_named() {
        show(ReminderDetailUiState.Content(detail.copy(state = OccurrenceState.POSTPONED)))
        compose.onNodeWithText(text(R.string.state_postponed)).assertExists()
    }

    @Test
    fun the_link_shows_under_the_open_row_when_the_title_is_something_else() {
        show(ReminderDetailUiState.Content(detail.copy(title = "A song")))

        compose.onNodeWithText("A song").assertExists()
        compose.onNodeWithText("https://open.spotify.com/track/1").assertExists()
    }

    @Test
    fun a_completed_item_shows_completed_without_a_next_date_and_can_still_open_the_content() {
        show(
            ReminderDetailUiState.Content(
                detail.copy(
                    state = OccurrenceState.COMPLETED,
                    effectiveLocal = null,
                    lastCompleted = LocalDateTime.parse("2026-11-14T20:00"),
                ),
            ),
        )

        compose.onNodeWithText(text(R.string.item_completed)).assertExists()
        compose.onNodeWithText(text(R.string.label_next_occurrence)).assertDoesNotExist()
        compose.onNodeWithText(text(R.string.last_completed)).assertExists()
        compose.onNodeWithText("14 Nov 2026, 20:00", substring = true).assertExists()
        compose.onNodeWithText(text(R.string.open_content)).assertExists()
    }

    @Test
    fun loading_shows_the_opening_message() {
        show(ReminderDetailUiState.Loading)

        compose.onNodeWithText(text(R.string.opening_data)).assertExists()
    }

    @Test
    fun a_storage_failure_offers_a_retry() {
        show(ReminderDetailUiState.Error)

        compose.onNodeWithText(text(R.string.list_error)).assertExists()
        compose.onNodeWithText(text(R.string.retry)).performClick()

        assertThat(calls).containsExactly("retry")
    }
}

private const val DETAIL_SCREEN_TEST_SDK = 35
