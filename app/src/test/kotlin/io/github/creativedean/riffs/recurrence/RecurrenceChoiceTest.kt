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
        assertThat(RecurrenceChoice.None.toRule(date, time)).isNull()
        assertThat(RecurrenceChoice.of(null)).isEqualTo(RecurrenceChoice.None)
    }

    @Test
    fun daily_and_weekly_build_a_rule_anchored_on_the_first_occurrence() {
        assertThat(RecurrenceChoice.Daily.toRule(date, time))
            .isEqualTo(RecurrenceRule(Frequency.Daily, 1, date, time))
        assertThat(RecurrenceChoice.Weekly.toRule(date, time))
            .isEqualTo(RecurrenceRule(Frequency.Weekly, 1, date, time))
    }

    @Test
    fun a_rule_maps_back_to_its_choice() {
        assertThat(
            RecurrenceChoice.of(RecurrenceRule(Frequency.Daily, 1, date, time)),
        ).isEqualTo(RecurrenceChoice.Daily)
        assertThat(
            RecurrenceChoice.of(RecurrenceRule(Frequency.Weekly, 1, date, time)),
        ).isEqualTo(RecurrenceChoice.Weekly)
    }

    @Test
    fun every_built_rule_is_valid_for_the_mvp() {
        val recurrence = Recurrence()
        RecurrenceChoice.entries.mapNotNull { it.toRule(date, time) }.forEach {
            assertThat(recurrence.isValid(it)).isTrue()
        }
    }
}
