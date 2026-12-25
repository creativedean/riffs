// SPDX-License-Identifier: AGPL-3.0-or-later

package io.github.creativedean.riffs.ui

import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ApplicationProvider
import com.google.common.truth.Truth.assertThat
import io.github.creativedean.riffs.R
import io.github.creativedean.riffs.recurrence.RecurrenceChoice
import io.github.creativedean.riffs.reminders.AgendaGroup
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.time.LocalDateTime

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [NOTICE_TEST_SDK])
class RemindersNoticeTest {
    @get:Rule
    val compose = createComposeRule()

    private val calls = mutableListOf<String>()

    private fun text(id: Int): String =
        ApplicationProvider.getApplicationContext<android.content.Context>().getString(id)

    private val content =
        RemindersUiState.Content(
            listOf(
                ReminderSectionUi(
                    AgendaGroup.NEXT_7_DAYS,
                    listOf(
                        ReminderCardUi(
                            "a",
                            "https://example.com/a",
                            LocalDateTime.parse("2026-11-20T18:30"),
                            false,
                            false,
                        ),
                    ),
                ),
            ),
        )

    private fun show(
        state: RemindersUiState,
        notificationsOff: Boolean,
    ) {
        compose.setContent {
            RemindersContent(
                state,
                RemindersActions(
                    onOpen = {},
                    onCreate = {},
                    onRetry = {},
                    notice = NotificationsNotice(off = notificationsOff, onOpenSettings = { calls += "open_settings" }),
                ),
            )
        }
    }

    @Test
    fun disabled_notifications_are_explained_above_the_list_with_a_way_to_the_settings() {
        show(content, notificationsOff = true)

        compose.onNodeWithText(text(R.string.notifications_off)).assertExists()
        compose.onNodeWithText(text(R.string.open_settings)).performClick()
        assertThat(calls).containsExactly("open_settings")
    }

    @Test
    fun only_a_repeating_reminder_carries_the_recurrence_tag() {
        val section = content.sections.single()
        val daily = section.cards.single().copy(itemId = "b", recurrence = RecurrenceChoice.DAILY)
        show(RemindersUiState.Content(listOf(section.copy(cards = section.cards + daily))), notificationsOff = false)

        compose
            .onAllNodesWithText(text(R.string.recurrence_chip_daily).uppercase(), useUnmergedTree = true)
            .assertCountEquals(1)
        compose
            .onAllNodesWithText(text(R.string.recurrence_chip_weekly).uppercase(), useUnmergedTree = true)
            .assertCountEquals(0)
    }

    @Test
    fun enabled_notifications_show_no_notice() {
        show(content, notificationsOff = false)

        compose.onAllNodesWithText(text(R.string.notifications_off)).assertCountEquals(0)
    }

    @Test
    fun the_empty_list_does_not_nag_before_the_first_reminder_asks() {
        show(RemindersUiState.Empty, notificationsOff = true)

        compose.onAllNodesWithText(text(R.string.notifications_off)).assertCountEquals(0)
    }
}

private const val NOTICE_TEST_SDK = 35
