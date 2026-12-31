// SPDX-License-Identifier: AGPL-3.0-or-later

package io.github.creativedean.riffs.ui.create

import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onLast
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.test.core.app.ApplicationProvider
import com.google.common.truth.Truth.assertThat
import io.github.creativedean.riffs.R
import io.github.creativedean.riffs.capture.UrlError
import io.github.creativedean.riffs.items.ContentType
import io.github.creativedean.riffs.items.ItemDetails
import io.github.creativedean.riffs.recurrence.RecurrenceChoice
import io.github.creativedean.riffs.reminders.ScheduleError
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.time.LocalDate
import java.time.LocalTime

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [SCREEN_TEST_SDK])
class CreateReminderScreenTest {
    @get:Rule
    val compose = createComposeRule()

    private val calls = mutableListOf<String>()
    private val typed = mutableListOf<String>()
    private val written = mutableListOf<ItemDetails>()

    private fun text(id: Int): String =
        ApplicationProvider.getApplicationContext<android.content.Context>().getString(id)

    private fun show(state: CreateReminderUiState) {
        compose.setContent {
            CreateReminderScreen(
                uiState = state,
                form =
                    FormCallbacks(
                        { typed += it },
                        { calls += "date" },
                        { calls += "time" },
                        { calls += "repeat:$it" },
                        { written += it },
                    ),
                submit =
                    SubmitCallbacks(
                        onSave = { calls += "save" },
                        onConfirmUnknownHost = { calls += "confirm" },
                        onDismissUnknownHost = { calls += "dismiss" },
                        onCancel = { calls += "cancel" },
                        onSaveAnyway = { calls += "saveAnyway" },
                        onOpenExisting = { calls += "open:$it" },
                    ),
            )
        }
    }

    private val filled =
        CreateReminderUiState(
            link = "https://open.spotify.com/track/1",
            date = LocalDate.parse("2026-11-20"),
            time = LocalTime.parse("09:00"),
        )

    @Test
    fun the_form_shows_the_link_date_and_time_and_saves_from_the_action_bar() {
        show(filled)

        compose.onNodeWithText(text(R.string.field_link)).assertExists()
        compose.onNodeWithText("09:00").assertExists()
        compose.onNodeWithText(text(R.string.save)).performClick()

        assertThat(calls).containsExactly("save")
    }

    @Test
    fun the_form_offers_the_repeat_choice_and_reports_the_pick() {
        show(filled)

        compose.onNodeWithText(text(R.string.field_repeat)).assertExists()
        compose.onNodeWithText(text(R.string.recurrence_none)).assertIsSelected()
        compose.onNodeWithText(text(R.string.recurrence_weekly)).performScrollTo().performClick()

        assertThat(calls).containsExactly("repeat:WEEKLY")
    }

    @Test
    fun the_stored_repeat_choice_is_the_selected_one() {
        show(filled.copy(recurrence = RecurrenceChoice.DAILY))

        compose.onNodeWithText(text(R.string.recurrence_daily)).assertIsSelected()
    }

    @Test
    fun typing_in_the_link_field_reports_the_text() {
        show(CreateReminderUiState(date = LocalDate.parse("2026-11-20")))

        compose.onNodeWithText(text(R.string.field_link)).performTextInput("https://youtu.be/x")

        assertThat(typed.last()).isEqualTo("https://youtu.be/x")
    }

    @Test
    fun the_name_type_and_notes_are_optional_fields_that_report_what_was_given() {
        show(filled)

        compose.onNodeWithText(text(R.string.field_name)).performScrollTo().performTextInput("Kind of Blue")
        compose.onNodeWithText(text(R.string.content_type_album)).performScrollTo().performClick()
        compose.onNodeWithText(text(R.string.field_notes)).performScrollTo().performTextInput("Side B")

        // The state is fixed here, so a text field also reports when it is reset to it.
        assertThat(written)
            .containsAtLeast(
                ItemDetails(title = "Kind of Blue"),
                ItemDetails(contentType = ContentType.ALBUM),
                ItemDetails(notes = "Side B"),
            ).inOrder()
    }

    @Test
    fun the_name_field_takes_two_hundred_characters_and_no_more() {
        show(filled)
        val name = compose.onNodeWithText(text(R.string.field_name)).performScrollTo()

        name.performTextInput("a".repeat(200))
        assertThat(written.first().title).isEqualTo("a".repeat(200))
        written.clear()
        name.performTextInput("b".repeat(201))

        assertThat(written.first().title).isEqualTo("b".repeat(200))
    }

    @Test
    fun the_notes_field_takes_ten_thousand_characters_and_no_more() {
        show(filled)
        val notes = compose.onNodeWithText(text(R.string.field_notes)).performScrollTo()

        notes.performTextInput("a".repeat(10_000))
        assertThat(written.first().notes).isEqualTo("a".repeat(10_000))
        written.clear()
        notes.performTextInput("b".repeat(10_001))

        assertThat(written.first().notes).isEqualTo("b".repeat(10_000))
    }

    @Test
    fun tapping_the_selected_type_again_leaves_the_type_unknown() {
        show(filled.copy(details = ItemDetails(contentType = ContentType.PLAYLIST)))

        compose
            .onNodeWithText(text(R.string.content_type_playlist))
            .performScrollTo()
            .assertIsSelected()
            .performClick()

        assertThat(written).containsExactly(ItemDetails())
    }

    @Test
    fun cancel_leaves_without_saving() {
        show(filled)

        compose.onNodeWithText(text(R.string.cancel)).performClick()

        assertThat(calls).containsExactly("cancel")
    }

    @Test
    fun an_invalid_link_shows_its_message_and_keeps_the_typed_text() {
        show(filled.copy(link = "not a link", linkError = UrlError.InvalidUrl))

        compose.onNodeWithText("not a link").assertExists()
        // The message is the field error and the one-line summary above the Save button.
        assertThat(compose.onAllNodesWithTextCount(text(R.string.invalid_url))).isEqualTo(2)
    }

    @Test
    fun every_validation_error_has_its_own_message() {
        show(CreateReminderUiState(linkError = UrlError.LinkRequired, scheduleError = ScheduleError.DateRequired))

        assertThat(compose.onAllNodesWithTextCount(text(R.string.link_required))).isAtLeast(1)
        assertThat(compose.onAllNodesWithTextCount(text(R.string.date_required))).isAtLeast(1)
    }

    @Test
    fun the_past_date_message_is_shown() {
        show(filled.copy(scheduleError = ScheduleError.PastDate))

        assertThat(compose.onAllNodesWithTextCount(text(R.string.past_date))).isAtLeast(1)
    }

    @Test
    fun a_navigation_path_shows_a_warning_that_does_not_disable_saving() {
        show(filled.copy(navigationWarning = true))

        compose.onNodeWithText(text(R.string.navigation_warning)).assertExists()
        compose.onNodeWithText(text(R.string.save)).performClick()

        assertThat(calls).containsExactly("save")
    }

    @Test
    fun an_unknown_host_is_named_in_a_confirmation_that_can_be_confirmed_or_dismissed() {
        show(filled.copy(unknownHost = "example.com"))

        compose.onNodeWithText("example.com", substring = true).assertExists()
        compose.onNodeWithText(text(R.string.domain_unknown_confirm)).performClick()
        // The form also has a Cancel; the dialog is the last one in the tree.
        compose.onAllNodesWithText(text(R.string.cancel)).onLast().performClick()

        assertThat(calls).containsExactly("confirm", "dismiss").inOrder()
    }

    @Test
    fun a_storage_failure_shows_its_message() {
        show(filled.copy(storageFailed = true))

        assertThat(compose.onAllNodesWithTextCount(text(R.string.save_error))).isAtLeast(1)
    }

    @Test
    fun saving_blocks_a_second_tap() {
        show(filled.copy(saving = true))

        compose.onNodeWithText(text(R.string.save)).performClick()

        assertThat(calls).isEmpty()
    }

    @Test
    fun a_duplicate_shows_a_non_blocking_warning_with_open_existing_and_save_anyway() {
        show(filled.copy(duplicateOf = "existing-id"))

        compose.onNodeWithText(text(R.string.duplicate_title)).assertExists()
        compose.onNodeWithText(text(R.string.duplicate_body)).assertExists()
        compose.onNodeWithText(text(R.string.duplicate_open_existing)).performClick()
        compose.onNodeWithText(text(R.string.duplicate_save_anyway)).performClick()
        compose.onNodeWithText(text(R.string.save)).performClick()

        assertThat(calls).containsExactly("open:existing-id", "saveAnyway", "save").inOrder()
    }

    @Test
    fun without_a_duplicate_the_warning_is_not_shown() {
        show(filled)

        compose.onNodeWithText(text(R.string.duplicate_title)).assertDoesNotExist()
    }

    private fun androidx.compose.ui.test.junit4.ComposeContentTestRule.onAllNodesWithTextCount(text: String): Int =
        onAllNodesWithText(text, substring = true).fetchSemanticsNodes().size
}

private const val SCREEN_TEST_SDK = 35
