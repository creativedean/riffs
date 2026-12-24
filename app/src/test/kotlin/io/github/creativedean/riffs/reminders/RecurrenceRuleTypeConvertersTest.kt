// SPDX-License-Identifier: AGPL-3.0-or-later

package io.github.creativedean.riffs.reminders

import com.google.common.truth.Truth.assertThat
import io.github.creativedean.riffs.recurrence.AdvancePolicy
import io.github.creativedean.riffs.recurrence.Frequency
import org.junit.Assert.assertThrows
import org.junit.Test
import java.time.LocalDate
import java.time.LocalTime

class RecurrenceRuleTypeConvertersTest {
    private val converters = RecurrenceRuleTypeConverters()

    @Test
    fun frequency_is_stored_as_its_stable_string_value() {
        assertThat(converters.fromFrequency(Frequency.DAILY)).isEqualTo("daily")
        assertThat(converters.fromFrequency(Frequency.WEEKLY)).isEqualTo("weekly")
        Frequency.entries.forEach { frequency ->
            assertThat(converters.toFrequency(converters.fromFrequency(frequency))).isEqualTo(frequency)
        }
    }

    @Test
    fun an_unknown_stored_frequency_is_rejected() {
        assertThrows(IllegalArgumentException::class.java) { converters.toFrequency("monthly") }
    }

    @Test
    fun advance_policy_is_stored_as_its_stable_string_value() {
        assertThat(converters.fromAdvancePolicy(AdvancePolicy.FIXED)).isEqualTo("fixed")
        assertThat(converters.toAdvancePolicy(converters.fromAdvancePolicy(AdvancePolicy.FIXED)))
            .isEqualTo(AdvancePolicy.FIXED)
    }

    @Test
    fun an_unknown_stored_advance_policy_is_rejected() {
        assertThrows(IllegalArgumentException::class.java) { converters.toAdvancePolicy("after_completion") }
    }

    @Test
    fun anchor_date_and_time_round_trip_as_local_text() {
        val date = LocalDate.parse("2026-11-20")
        val time = LocalTime.parse("09:00")

        assertThat(converters.fromLocalDate(date)).isEqualTo("2026-11-20")
        assertThat(converters.toLocalDate(converters.fromLocalDate(date))).isEqualTo(date)
        assertThat(converters.fromLocalTime(time)).isEqualTo("09:00:00")
        assertThat(converters.toLocalTime(converters.fromLocalTime(time))).isEqualTo(time)
    }
}
