// SPDX-License-Identifier: AGPL-3.0-or-later

package io.github.creativedean.riffs.ui.edit

import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.core.app.ApplicationProvider
import com.google.common.truth.Truth.assertThat
import io.github.creativedean.riffs.R
import io.github.creativedean.riffs.recurrence.RecurrenceChoice
import io.github.creativedean.riffs.ui.create.CreateReminderUiState
import io.github.creativedean.riffs.ui.create.FormCallbacks
import io.github.creativedean.riffs.ui.create.SubmitCallbacks
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.time.LocalDate
import java.time.LocalTime

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [EDIT_SCREEN_TEST_SDK])
class EditReminderScreenTest {
    @get:Rule
    val compose = createComposeRule()

    private val calls = mutableListOf<String>()

    private fun text(id: Int): String =
        ApplicationProvider.getApplicationContext<android.content.Context>().getString(id)

    private fun show(state: EditReminderUiState) {
        compose.setContent {
            EditReminderScreen(
                uiState = state,
                onRetry = { calls += "retry" },
                form =
                    FormCallbacks(
                        { calls += "link" },
                        { calls += "date" },
                        { calls += "time" },
                        { calls += "repeat" },
                        {},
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

    private val ready =
        EditReminderUiState(
            status = EditStatus.READY,
            form =
                CreateReminderUiState(
                    link = "https://open.spotify.com/track/1",
                    date = LocalDate.parse("2026-11-20"),
                    time = LocalTime.parse("18:30"),
                ),
        )

    @Test
    fun the_form_is_titled_for_editing_and_shows_the_stored_values() {
        show(ready)

        compose.onNodeWithText(text(R.string.edit_title)).assertExists()
        compose.onNodeWithText("https://open.spotify.com/track/1").assertExists()
        compose.onNodeWithText("18:30").assertExists()
    }

    @Test
    fun the_edit_form_offers_the_repeat_choice_too() {
        show(ready)

        compose.onNodeWithText(text(R.string.field_repeat)).assertExists()
        compose.onNodeWithText(text(R.string.recurrence_daily)).performScrollTo().performClick()

        assertThat(calls).containsExactly("repeat")
    }

    @Test
    fun a_change_of_repetition_is_explained_before_saving() {
        show(ready.copy(form = ready.form.copy(recurrence = RecurrenceChoice.DAILY)))

        compose.onNodeWithText(text(R.string.edit_rule_notice)).performScrollTo().assertIsDisplayed()
    }

    @Test
    fun an_untouched_form_shows_no_rule_notice() {
        show(ready)

        compose.onAllNodesWithText(text(R.string.edit_rule_notice)).assertCountEquals(0)
    }

    @Test
    fun save_and_cancel_are_reported() {
        show(ready)

        compose.onNodeWithText(text(R.string.save_changes)).performClick()
        compose.onNodeWithText(text(R.string.cancel)).performClick()

        assertThat(calls).containsExactly("save", "cancel").inOrder()
    }

    @Test
    fun a_storage_failure_shows_the_edit_message_not_the_creation_one() {
        show(ready.copy(form = ready.form.copy(storageFailed = true)))

        assertThat(compose.onAllNodesWithText(text(R.string.edit_error)).fetchSemanticsNodes()).isNotEmpty()
        assertThat(compose.onAllNodesWithText(text(R.string.save_error)).fetchSemanticsNodes()).isEmpty()
    }

    @Test
    fun the_edit_form_does_not_offer_the_creation_button_text() {
        show(ready)

        assertThat(compose.onAllNodesWithText(text(R.string.save)).fetchSemanticsNodes()).isEmpty()
    }

    @Test
    fun a_postponed_reminder_shows_the_postponed_notice() {
        show(ready.copy(postponed = true))

        compose.onNodeWithText(text(R.string.edit_postponed_notice)).assertExists()
    }

    @Test
    fun a_reminder_that_is_not_postponed_shows_no_notice() {
        show(ready)

        compose.onNodeWithText(text(R.string.edit_postponed_notice)).assertDoesNotExist()
    }

    @Test
    fun a_failed_load_shows_the_error_and_offers_a_retry() {
        show(EditReminderUiState(status = EditStatus.ERROR))

        compose.onNodeWithText(text(R.string.list_error)).assertExists()
        compose.onNodeWithText(text(R.string.retry)).performClick()
        assertThat(calls).containsExactly("retry")
    }

    @Test
    fun a_completed_item_shows_that_it_cannot_be_edited() {
        show(EditReminderUiState(status = EditStatus.COMPLETED))

        compose.onNodeWithText(text(R.string.edit_completed_notice)).assertExists()
        assertThat(compose.onAllNodesWithText(text(R.string.save_changes)).fetchSemanticsNodes()).isEmpty()
    }

    @Test
    fun the_form_is_not_shown_while_the_reminder_is_loading() {
        show(EditReminderUiState())

        compose.onNodeWithText(text(R.string.opening_data)).assertExists()
        assertThat(compose.onAllNodesWithText(text(R.string.save_changes)).fetchSemanticsNodes()).isEmpty()
    }
}

private const val EDIT_SCREEN_TEST_SDK = 35
