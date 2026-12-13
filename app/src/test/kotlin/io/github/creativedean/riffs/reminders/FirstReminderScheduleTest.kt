// SPDX-License-Identifier: AGPL-3.0-or-later

package io.github.creativedean.riffs.reminders

import com.google.common.truth.Truth.assertThat
import org.junit.Test
import java.time.Clock
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId

class FirstReminderScheduleTest {
    // 2026-11-15 09:00 in Lisbon, which is UTC+0 in November.
    private val clock = Clock.fixed(Instant.parse("2026-11-15T09:00:00Z"), ZoneId.of("Europe/Lisbon"))
    private val schedule = FirstReminderSchedule(clock)

    @Test
    fun a_future_date_and_time_are_accepted_as_one_local_date_time() {
        val result = schedule.validate(LocalDate.parse("2026-11-16"), LocalTime.parse("10:30"))

        assertThat(result).isEqualTo(ScheduleResult.Valid(LocalDateTime.parse("2026-11-16T10:30")))
    }

    @Test
    fun a_missing_date_is_rejected_with_date_required() {
        val result = schedule.validate(null, LocalTime.parse("10:30"))

        assertThat(result).isEqualTo(ScheduleResult.Rejected(ScheduleError.DateRequired))
        assertThat(ScheduleError.DateRequired.code).isEqualTo("date_required")
    }

    @Test
    fun a_missing_time_is_rejected_with_time_invalid() {
        val result = schedule.validate(LocalDate.parse("2026-11-16"), null)

        assertThat(result).isEqualTo(ScheduleResult.Rejected(ScheduleError.TimeInvalid))
        assertThat(ScheduleError.TimeInvalid.code).isEqualTo("time_invalid")
    }

    @Test
    fun a_missing_date_is_reported_before_a_missing_time() {
        assertThat(schedule.validate(null, null)).isEqualTo(ScheduleResult.Rejected(ScheduleError.DateRequired))
    }

    @Test
    fun a_past_date_is_rejected_with_past_date() {
        val result = schedule.validate(LocalDate.parse("2026-11-14"), LocalTime.parse("23:59"))

        assertThat(result).isEqualTo(ScheduleResult.Rejected(ScheduleError.PastDate))
        assertThat(ScheduleError.PastDate.code).isEqualTo("past_date")
    }

    @Test
    fun today_is_accepted_only_while_the_time_has_not_passed() {
        val today = LocalDate.parse("2026-11-15")

        assertThat(schedule.validate(today, LocalTime.parse("08:59")))
            .isEqualTo(ScheduleResult.Rejected(ScheduleError.PastDate))
        assertThat(schedule.validate(today, LocalTime.parse("09:00")))
            .isEqualTo(ScheduleResult.Valid(LocalDateTime.parse("2026-11-15T09:00")))
        assertThat(schedule.validate(today, LocalTime.parse("09:01")))
            .isEqualTo(ScheduleResult.Valid(LocalDateTime.parse("2026-11-15T09:01")))
    }

    @Test
    fun the_initial_value_is_today_when_the_default_time_has_not_passed() {
        assertThat(schedule.initial(LocalTime.parse("09:00"))).isEqualTo(LocalDateTime.parse("2026-11-15T09:00"))
        assertThat(schedule.initial(LocalTime.parse("18:30"))).isEqualTo(LocalDateTime.parse("2026-11-15T18:30"))
    }

    @Test
    fun the_initial_value_is_tomorrow_when_the_default_time_has_passed() {
        assertThat(schedule.initial(LocalTime.parse("08:59"))).isEqualTo(LocalDateTime.parse("2026-11-16T08:59"))
    }
}
