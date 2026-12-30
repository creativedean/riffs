// SPDX-License-Identifier: AGPL-3.0-or-later

package io.github.creativedean.riffs.ui.detail

import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onLast
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.core.app.ApplicationProvider
import com.google.common.truth.Truth.assertThat
import io.github.creativedean.riffs.R
import io.github.creativedean.riffs.items.ContentType
import io.github.creativedean.riffs.recurrence.RecurrenceChoice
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

    private fun show(
        state: ReminderDetailUiState,
        notice: Int? = null,
    ) {
        compose.setContent {
            ReminderDetailContent(
                state,
                ReminderDetailActions(
                    onOpenContent = { calls += "open" },
                    onRetry = { calls += "retry" },
                    onRetrySchedule = { calls += "retry_schedule" },
                    onEdit = { calls += "edit" },
                    occurrence =
                        OccurrenceActions(
                            onPostpone = { calls += "postpone" },
                            onComplete = { calls += "complete" },
                        ),
                    delete =
                        DeleteActions(
                            onRequest = { calls += "request_delete" },
                            onDismiss = { calls += "keep" },
                            onConfirm = { calls += "delete" },
                        ),
                ),
                notice = notice,
            )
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
            deletion = DeletionState.IDLE,
            schedule = ScheduleState.OK,
        )

    @Test
    fun a_refused_alarm_shows_the_schedule_error_and_a_retry_that_asks_to_schedule_again() {
        show(ReminderDetailUiState.Content(detail.copy(schedule = ScheduleState.FAILED)))

        compose.onNodeWithText(text(R.string.schedule_error)).assertExists()
        compose.onNodeWithText(text(R.string.retry)).performScrollTo().performClick()
        assertThat(calls).containsExactly("retry_schedule")
    }

    @Test
    fun a_restored_alarm_is_confirmed_and_no_error_remains() {
        show(ReminderDetailUiState.Content(detail.copy(schedule = ScheduleState.RESTORED)))

        compose.onNodeWithText(text(R.string.reschedule_success)).assertExists()
        compose.onAllNodesWithText(text(R.string.schedule_error)).assertCountEquals(0)
    }

    @Test
    fun a_reminder_with_its_alarm_shows_neither_message() {
        show(ReminderDetailUiState.Content(detail))

        compose.onAllNodesWithText(text(R.string.schedule_error)).assertCountEquals(0)
        compose.onAllNodesWithText(text(R.string.reschedule_success)).assertCountEquals(0)
    }

    @Test
    fun a_repeating_reminder_shows_its_rule_and_a_one_off_shows_none() {
        show(ReminderDetailUiState.Content(detail.copy(recurrence = RecurrenceChoice.WEEKLY)))

        compose.onNodeWithText(text(R.string.label_recurrence)).assertExists()
        compose.onNodeWithText(text(R.string.recurrence_weekly_summary)).assertExists()
    }

    @Test
    fun a_one_off_reminder_has_no_repetition_line() {
        show(ReminderDetailUiState.Content(detail))

        compose.onAllNodesWithText(text(R.string.label_recurrence)).assertCountEquals(0)
    }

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
    fun the_postpone_action_opens_the_postpone_screen() {
        show(ReminderDetailUiState.Content(detail))

        compose.onNodeWithText(text(R.string.postpone)).performClick()

        assertThat(calls).containsExactly("postpone")
    }

    @Test
    fun postpone_stays_on_screen_when_the_facts_do_not_fit() {
        show(ReminderDetailUiState.Content(detail.copy(title = "A very long title\n".repeat(80))))

        compose.onNodeWithText(text(R.string.postpone)).assertIsDisplayed()
    }

    @Test
    fun a_completed_reminder_offers_no_postpone_action() {
        show(ReminderDetailUiState.Content(detail.copy(state = OccurrenceState.COMPLETED, effectiveLocal = null)))

        compose.onAllNodesWithText(text(R.string.postpone)).assertCountEquals(0)
    }

    @Test
    fun the_complete_action_stays_on_screen_and_completes() {
        show(ReminderDetailUiState.Content(detail.copy(title = "A very long title\n".repeat(80))))

        compose.onNodeWithText(text(R.string.complete)).assertIsDisplayed().performClick()

        assertThat(calls).containsExactly("complete")
    }

    @Test
    fun a_completed_reminder_offers_no_complete_action() {
        show(ReminderDetailUiState.Content(detail.copy(state = OccurrenceState.COMPLETED, effectiveLocal = null)))

        compose.onAllNodesWithText(text(R.string.complete)).assertCountEquals(0)
    }

    @Test
    fun the_action_cannot_be_repeated_while_completing() {
        show(ReminderDetailUiState.Content(detail.copy(completion = CompletionState.COMPLETING)))

        compose.onNodeWithText(text(R.string.complete)).assertIsNotEnabled()
    }

    @Test
    fun a_completion_is_confirmed() {
        show(ReminderDetailUiState.Content(detail.copy(completion = CompletionState.DONE)))

        compose.onNodeWithText(text(R.string.complete_success)).assertExists()
        compose.onNodeWithText(text(R.string.complete_error)).assertDoesNotExist()
    }

    @Test
    fun a_failed_completion_shows_its_message_and_keeps_the_reminder() {
        show(ReminderDetailUiState.Content(detail.copy(completion = CompletionState.FAILED)))

        compose.onNodeWithText(text(R.string.complete_error)).assertExists()
        compose.onNodeWithText("20 Nov 2026, 18:30", substring = true).assertExists()
        compose.onNodeWithText(text(R.string.complete)).assertIsEnabled()
    }

    @Test
    fun the_success_message_shows_only_when_asked() {
        show(ReminderDetailUiState.Content(detail))
        compose.onAllNodesWithText(text(R.string.postpone_success)).assertCountEquals(0)
    }

    @Test
    fun after_a_postponement_the_detail_confirms_it() {
        show(
            ReminderDetailUiState.Content(detail.copy(state = OccurrenceState.POSTPONED)),
            notice = R.string.postpone_success,
        )

        compose.onNodeWithText(text(R.string.postpone_success)).assertExists()
    }

    @Test
    fun after_saving_the_detail_confirms_it() {
        show(ReminderDetailUiState.Content(detail), notice = R.string.save_success)

        compose.onNodeWithText(text(R.string.save_success)).assertExists()
    }

    @Test
    fun after_editing_the_detail_confirms_it() {
        show(ReminderDetailUiState.Content(detail), notice = R.string.updated_success)

        compose.onNodeWithText(text(R.string.updated_success)).assertExists()
    }

    @Test
    fun the_edit_action_opens_the_edit_form() {
        show(ReminderDetailUiState.Content(detail))

        compose.onNodeWithText(text(R.string.edit)).performScrollTo().performClick()

        assertThat(calls).containsExactly("edit")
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
    fun a_completed_item_offers_no_edit_action() {
        show(
            ReminderDetailUiState.Content(
                detail.copy(state = OccurrenceState.COMPLETED, effectiveLocal = null),
            ),
        )

        compose.onNodeWithText(text(R.string.edit)).assertDoesNotExist()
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
    fun the_type_and_the_notes_are_shown_only_when_given() {
        show(ReminderDetailUiState.Content(detail.copy(contentType = ContentType.ALBUM, notes = "Side B first")))

        compose.onNodeWithText(text(R.string.field_type)).assertExists()
        compose.onNodeWithText(text(R.string.content_type_album)).assertExists()
        compose.onNodeWithText(text(R.string.field_notes)).assertExists()
        compose.onNodeWithText("Side B first").assertExists()
    }

    @Test
    fun without_a_type_or_notes_their_labels_are_absent() {
        show(ReminderDetailUiState.Content(detail))

        compose.onNodeWithText(text(R.string.field_type)).assertDoesNotExist()
        compose.onNodeWithText(text(R.string.field_notes)).assertDoesNotExist()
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
    fun the_detail_offers_a_delete_action_that_asks_for_confirmation() {
        show(ReminderDetailUiState.Content(detail))

        // The action sits below the fold on a small screen once the edit button is above it.
        compose.onNodeWithText(text(R.string.delete)).performScrollTo().performClick()

        assertThat(calls).containsExactly("request_delete")
        compose.onNodeWithText(text(R.string.delete_title)).assertDoesNotExist()
    }

    @Test
    fun the_confirmation_names_the_reminder_and_the_consequence() {
        show(ReminderDetailUiState.Content(detail.copy(deletion = DeletionState.CONFIRMING)))

        compose.onNodeWithText(text(R.string.delete_title)).assertExists()
        compose.onNodeWithText(text(R.string.delete_body), substring = true).assertExists()
        compose.onAllNodesWithText("https://open.spotify.com/track/1").assertCountEquals(2)
    }

    @Test
    fun keeping_the_reminder_deletes_nothing() {
        // First focus on "Keep reminder" is checked on a device: Robolectric gives the dialog window no focus.
        show(ReminderDetailUiState.Content(detail.copy(deletion = DeletionState.CONFIRMING)))

        compose.onNodeWithText(text(R.string.delete_keep)).performClick()

        assertThat(calls).containsExactly("keep")
    }

    @Test
    fun confirming_the_delete_calls_it_once() {
        show(ReminderDetailUiState.Content(detail.copy(deletion = DeletionState.CONFIRMING)))

        compose.onAllNodesWithText(text(R.string.delete)).onLast().performClick()

        assertThat(calls).containsExactly("delete")
    }

    @Test
    fun while_deleting_the_confirmation_cannot_be_repeated() {
        show(ReminderDetailUiState.Content(detail.copy(deletion = DeletionState.DELETING)))

        compose.onNodeWithText(text(R.string.delete_title)).assertDoesNotExist()
        compose.onNodeWithText(text(R.string.delete)).assertIsNotEnabled()
    }

    @Test
    fun a_failed_delete_shows_its_message_and_keeps_the_reminder() {
        show(ReminderDetailUiState.Content(detail.copy(deletion = DeletionState.FAILED)))

        compose.onNodeWithText(text(R.string.delete_error)).assertExists()
        compose.onNodeWithText("20 Nov 2026, 18:30", substring = true).assertExists()
        compose.onNodeWithText(text(R.string.delete)).assertIsEnabled()
    }

    @Test
    fun no_delete_error_is_shown_before_a_delete_fails() {
        show(ReminderDetailUiState.Content(detail))

        compose.onNodeWithText(text(R.string.delete_error)).assertDoesNotExist()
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
