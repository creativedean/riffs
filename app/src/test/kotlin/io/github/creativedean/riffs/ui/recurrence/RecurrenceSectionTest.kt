// SPDX-License-Identifier: AGPL-3.0-or-later

package io.github.creativedean.riffs.ui.recurrence

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ApplicationProvider
import com.google.common.truth.Truth.assertThat
import io.github.creativedean.riffs.R
import io.github.creativedean.riffs.recurrence.RecurrenceChoice
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [SECTION_TEST_SDK])
internal class RecurrenceSectionTest {
    @get:Rule
    val compose = createComposeRule()

    private fun text(id: Int): String =
        ApplicationProvider.getApplicationContext<android.content.Context>().getString(id)

    private var choice by mutableStateOf(RecurrenceChoice.None)

    private fun show(initial: RecurrenceChoice = RecurrenceChoice.None) {
        choice = initial
        compose.setContent { RecurrenceSection(choice = choice, onChoice = { choice = it }) }
    }

    @Test
    fun not_repeating_is_selected_by_default_and_summarised_as_not_repeating() {
        show()
        compose.onNodeWithText(text(R.string.recurrence_none)).assertIsSelected()
        compose.onNodeWithText(text(R.string.recurrence_none_summary)).assertExists()
    }

    @Test
    fun choosing_weekly_selects_it_and_writes_the_weekly_summary() {
        show()
        compose.onNodeWithText(text(R.string.recurrence_weekly)).performClick()

        assertThat(choice).isEqualTo(RecurrenceChoice.Weekly)
        compose.onNodeWithText(text(R.string.recurrence_weekly)).assertIsSelected()
        compose.onNodeWithText(text(R.string.recurrence_weekly_summary)).assertExists()
    }

    @Test
    fun choosing_daily_writes_the_daily_summary_and_going_back_to_none_clears_it() {
        show()
        compose.onNodeWithText(text(R.string.recurrence_daily)).performClick()
        compose.onNodeWithText(text(R.string.recurrence_daily_summary)).assertExists()

        compose.onNodeWithText(text(R.string.recurrence_none)).performClick()
        compose.onNodeWithText(text(R.string.recurrence_none_summary)).assertExists()
    }

    @Test
    fun monthly_and_custom_are_not_offered_in_the_mvp() {
        show()
        assertThat(RecurrenceChoice.entries.map { it.name }).containsExactly("None", "Daily", "Weekly")
    }
}

private const val SECTION_TEST_SDK = 35
