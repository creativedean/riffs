// SPDX-License-Identifier: AGPL-3.0-or-later

package io.github.creativedean.riffs.recurrence

import com.google.common.truth.Truth.assertThat
import org.junit.Test
import java.time.LocalDate
import java.time.LocalTime

class RecurrenceChoiceTest {
    private val date = LocalDate.parse("2026-11-20")
    private val time = LocalTime.parse("09:00")

    @Test
    fun not_repeating_is_no_rule_at_all() {
        assertThat(RecurrenceChoice.NONE.toRule(date, time)).isNull()
        assertThat(RecurrenceChoice.of(null)).isEqualTo(RecurrenceChoice.NONE)
    }

    @Test
    fun daily_and_weekly_build_a_rule_anchored_on_the_first_occurrence() {
        assertThat(RecurrenceChoice.DAILY.toRule(date, time))
            .isEqualTo(RecurrenceRule(Frequency.DAILY, 1, date, time))
        assertThat(RecurrenceChoice.WEEKLY.toRule(date, time))
            .isEqualTo(RecurrenceRule(Frequency.WEEKLY, 1, date, time))
    }

    @Test
    fun a_rule_maps_back_to_its_choice() {
        assertThat(
            RecurrenceChoice.of(RecurrenceRule(Frequency.DAILY, 1, date, time)),
        ).isEqualTo(RecurrenceChoice.DAILY)
        assertThat(
            RecurrenceChoice.of(RecurrenceRule(Frequency.WEEKLY, 1, date, time)),
        ).isEqualTo(RecurrenceChoice.WEEKLY)
    }

    @Test
    fun every_built_rule_is_valid_for_the_mvp() {
        val recurrence = Recurrence()
        RecurrenceChoice.entries.mapNotNull { it.toRule(date, time) }.forEach {
            assertThat(recurrence.isValid(it)).isTrue()
        }
    }
}
