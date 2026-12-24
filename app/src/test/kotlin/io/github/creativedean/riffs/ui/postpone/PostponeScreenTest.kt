// SPDX-License-Identifier: AGPL-3.0-or-later

package io.github.creativedean.riffs.ui.postpone

import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ApplicationProvider
import com.google.common.truth.Truth.assertThat
import io.github.creativedean.riffs.R
import io.github.creativedean.riffs.reminders.PostponeOptions
import io.github.creativedean.riffs.reminders.ScheduleError
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [POSTPONE_SCREEN_TEST_SDK])
class PostponeScreenTest {
    @get:Rule
    val compose = createComposeRule()

    private val calls = mutableListOf<String>()
    private val options =
        PostponeOptions(
            laterToday = LocalDateTime.parse("2026-11-15T13:00"),
            tomorrow = LocalDateTime.parse("2026-11-16T09:00"),
            inSevenDays = LocalDateTime.parse("2026-11-22T09:00"),
        )
    private val initial = PostponeUiState(options = options, time = LocalTime.parse("09:00"))

    private fun text(id: Int): String =
        ApplicationProvider.getApplicationContext<android.content.Context>().getString(id)

    private fun show(state: PostponeUiState) {
        compose.setContent {
            PostponeScreen(
                state,
                PostponeCallbacks(
                    onChoose = { calls += "choose:$it" },
                    onPick = { calls += "pick" },
                    onDateChange = { calls += "date" },
                    onTimeChange = { calls += "time" },
                    onConfirm = { calls += "confirm" },
                    onCancel = { calls += "cancel" },
                ),
            )
        }
    }

    @Test
    fun the_screen_offers_the_quick_options_and_explains_that_only_this_occurrence_moves() {
        show(initial)

        compose.onNodeWithText(text(R.string.postpone_title)).assertExists()
        compose.onNodeWithText(text(R.string.postpone_keeps)).assertExists()
        compose.onNodeWithText(text(R.string.postpone_later_today)).assertExists()
        compose.onNodeWithText(text(R.string.postpone_tomorrow)).assertExists()
        compose.onNodeWithText(text(R.string.postpone_week)).assertExists()
        compose.onNodeWithText(text(R.string.postpone_pick)).assertExists()
    }

    @Test
    fun a_quick_option_reports_its_moment_at_once() {
        show(initial)

        compose.onNodeWithText(text(R.string.postpone_tomorrow)).performClick()

        assertThat(calls).containsExactly("choose:2026-11-16T09:00")
    }

    @Test
    fun later_today_is_hidden_when_it_would_fall_on_another_day() {
        show(initial.copy(options = options.copy(laterToday = null)))

        assertThat(compose.onAllNodesWithText(text(R.string.postpone_later_today)).fetchSemanticsNodes()).isEmpty()
    }

    @Test
    fun the_postpone_button_only_appears_after_a_date_is_chosen() {
        show(initial.copy(picking = true))

        assertThat(compose.onAllNodesWithText(text(R.string.postpone)).fetchSemanticsNodes()).isEmpty()
    }

    @Test
    fun a_chosen_date_can_be_confirmed() {
        show(initial.copy(picking = true, date = LocalDate.parse("2026-11-25")))

        compose.onNodeWithText(text(R.string.postpone)).performClick()

        assertThat(calls).containsExactly("confirm")
    }

    @Test
    fun a_past_date_shows_the_past_date_message() {
        show(initial.copy(picking = true, date = LocalDate.parse("2026-11-10"), scheduleError = ScheduleError.PastDate))

        compose.onNodeWithText(text(R.string.past_date)).assertExists()
    }

    @Test
    fun a_refused_quick_option_says_why() {
        show(initial.copy(scheduleError = ScheduleError.PastDate))

        compose.onNodeWithText(text(R.string.past_date)).assertExists()
    }

    @Test
    fun a_storage_failure_shows_the_postpone_error() {
        show(initial.copy(storageFailed = true))

        compose.onNodeWithText(text(R.string.postpone_error)).assertExists()
    }

    @Test
    fun pick_and_cancel_are_reported() {
        show(initial)

        compose.onNodeWithText(text(R.string.postpone_pick)).performClick()
        compose.onNodeWithText(text(R.string.cancel)).performClick()

        assertThat(calls).containsExactly("pick", "cancel").inOrder()
    }
}

private const val POSTPONE_SCREEN_TEST_SDK = 35
