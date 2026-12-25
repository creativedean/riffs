// SPDX-License-Identifier: AGPL-3.0-or-later

package io.github.creativedean.riffs.recurrence

import com.google.common.truth.Truth.assertThat
import org.junit.Test
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId

class RecurrenceTest {
    private val lisbon = ZoneId.of("Europe/Lisbon")
    private val recurrence = Recurrence()

    private fun daily(
        date: String = "2026-11-15",
        time: String = "09:00",
    ) = RecurrenceRule(Frequency.DAILY, 1, LocalDate.parse(date), LocalTime.parse(time))

    private fun weekly(
        date: String = "2026-11-15",
        time: String = "09:00",
    ) = RecurrenceRule(Frequency.WEEKLY, 1, LocalDate.parse(date), LocalTime.parse(time))

    private fun next(
        rule: RecurrenceRule,
        after: String,
        zone: ZoneId = lisbon,
    ) = recurrence.next(rule, LocalDateTime.parse(after), zone).getOrThrow().toString()

    @Test
    fun daily_next_is_the_following_day_at_the_same_local_time() {
        assertThat(next(daily(), "2026-11-15T09:00")).isEqualTo("2026-11-16T09:00")
    }

    @Test
    fun daily_next_is_today_when_the_time_has_not_come_yet() {
        assertThat(next(daily(), "2026-11-16T08:59")).isEqualTo("2026-11-16T09:00")
    }

    @Test
    fun daily_next_crosses_month_and_year_boundaries() {
        assertThat(next(daily(), "2026-11-30T09:00")).isEqualTo("2026-12-01T09:00")
        assertThat(next(daily(), "2026-12-31T09:00")).isEqualTo("2027-01-01T09:00")
        assertThat(next(daily("2028-02-01"), "2028-02-28T09:00")).isEqualTo("2028-02-29T09:00")
    }

    @Test
    fun daily_next_before_the_anchor_is_the_anchor_itself() {
        assertThat(next(daily("2026-11-20"), "2026-11-01T00:00")).isEqualTo("2026-11-20T09:00")
    }

    @Test
    fun daily_next_skips_a_long_gap_without_losing_the_time() {
        assertThat(next(daily(), "2030-03-10T12:00")).isEqualTo("2030-03-11T09:00")
    }

    @Test
    fun weekly_next_is_the_same_weekday_at_the_same_local_time() {
        // 2026-11-15 is a Sunday.
        assertThat(next(weekly(), "2026-11-15T09:00")).isEqualTo("2026-11-22T09:00")
        assertThat(next(weekly(), "2026-11-18T10:00")).isEqualTo("2026-11-22T09:00")
    }

    @Test
    fun weekly_next_keeps_the_weekday_across_month_and_year_boundaries() {
        // 2026-12-27 is a Sunday; the next Sunday is in 2027.
        assertThat(next(weekly(), "2026-12-27T09:00")).isEqualTo("2027-01-03T09:00")
        assertThat(LocalDateTime.parse(next(weekly(), "2026-11-29T09:00")).dayOfWeek)
            .isEqualTo(LocalDate.parse("2026-11-15").dayOfWeek)
    }

    @Test
    fun weekly_next_is_the_anchor_when_asked_from_a_day_that_is_not_the_weekday() {
        assertThat(next(weekly(), "2026-11-01T00:00")).isEqualTo("2026-11-15T09:00")
    }

    @Test
    fun regular_at_is_the_last_occurrence_not_after_the_moment() {
        fun regularAt(at: String) = recurrence.regularAt(weekly(), LocalDateTime.parse(at), lisbon)?.toString()

        assertThat(regularAt("2026-11-15T08:59")).isNull()
        assertThat(regularAt("2026-11-15T09:00")).isEqualTo("2026-11-15T09:00")
        assertThat(regularAt("2026-11-22T08:59")).isEqualTo("2026-11-15T09:00")
        assertThat(regularAt("2026-12-01T00:00")).isEqualTo("2026-11-29T09:00")
    }

    @Test
    fun a_zone_change_keeps_the_local_time() {
        val tokyo = ZoneId.of("Asia/Tokyo")
        assertThat(next(daily(), "2026-11-15T09:00", tokyo)).isEqualTo("2026-11-16T09:00")
        assertThat(next(weekly(), "2026-11-15T09:00", tokyo)).isEqualTo("2026-11-22T09:00")
    }

    @Test
    fun spring_a_non_existent_hour_moves_to_the_first_valid_hour_after_it() {
        // Lisbon skips 01:00-02:00 on 2027-03-28 (clocks go from 01:00 to 02:00); 02:00 is the first valid hour.
        val rule = daily("2027-03-01", "01:30")
        assertThat(next(rule, "2027-03-27T01:30")).isEqualTo("2027-03-28T02:00")
    }

    @Test
    fun spring_the_moved_occurrence_does_not_repeat_nor_shift_the_following_day() {
        val rule = daily("2027-03-01", "01:30")
        assertThat(next(rule, "2027-03-28T02:00")).isEqualTo("2027-03-29T01:30")
    }

    @Test
    fun spring_a_weekly_rule_on_the_skipped_hour_still_returns_one_occurrence() {
        // 2027-03-28 is a Sunday.
        val rule = weekly("2027-03-21", "01:30")
        assertThat(next(rule, "2027-03-21T01:30")).isEqualTo("2027-03-28T02:00")
        assertThat(next(rule, "2027-03-28T02:00")).isEqualTo("2027-04-04T01:30")
    }

    @Test
    fun autumn_an_ambiguous_hour_yields_one_occurrence_per_day() {
        // Lisbon repeats 01:00-02:00 on 2026-10-25.
        val rule = daily("2026-10-01", "01:30")
        assertThat(next(rule, "2026-10-24T01:30")).isEqualTo("2026-10-25T01:30")
        assertThat(next(rule, "2026-10-25T01:30")).isEqualTo("2026-10-26T01:30")
    }

    @Test
    fun the_result_is_always_strictly_after_the_reference() {
        val rule = daily()
        var at = LocalDateTime.parse("2026-11-15T09:00")
        repeat(400) {
            val following = recurrence.next(rule, at, lisbon).getOrThrow()
            assertThat(following).isGreaterThan(at)
            assertThat(following).isLessThan(at.plusDays(2))
            at = following
        }
    }

    @Test
    fun a_rule_with_the_mvp_shape_is_valid() {
        assertThat(recurrence.isValid(daily())).isTrue()
        assertThat(recurrence.isValid(weekly())).isTrue()
    }

    @Test
    fun an_interval_other_than_one_is_invalid_in_the_mvp() {
        assertThat(recurrence.isValid(daily().copy(interval = 2))).isFalse()
        assertThat(recurrence.isValid(weekly().copy(interval = 0))).isFalse()
    }

    @Test
    fun spring_a_gap_hour_in_another_zone_moves_to_the_end_of_that_gap() {
        // New York skips 02:00-03:00 on 2027-03-14; 02:30 does not exist and 03:00 is the first valid time.
        val newYork = ZoneId.of("America/New_York")
        val rule = daily("2027-03-01", "02:30")
        assertThat(next(rule, "2027-03-13T02:30", newYork)).isEqualTo("2027-03-14T03:00")
    }

    @Test
    fun a_zero_interval_is_rejected_without_throwing() {
        val result = recurrence.next(daily().copy(interval = 0), LocalDateTime.parse("2026-11-15T09:00"), lisbon)
        assertThat(result.isFailure).isTrue()
        assertThat(result.exceptionOrNull()).isInstanceOf(InvalidRecurrenceRule::class.java)
    }

    @Test
    fun a_negative_interval_is_rejected_instead_of_looping() {
        val result = recurrence.next(weekly().copy(interval = -1), LocalDateTime.parse("2026-11-15T09:00"), lisbon)
        assertThat(result.isFailure).isTrue()
        assertThat(result.exceptionOrNull()).isInstanceOf(InvalidRecurrenceRule::class.java)
    }

    @Test
    fun an_interval_above_one_is_rejected_by_next_too() {
        val result = recurrence.next(daily().copy(interval = 2), LocalDateTime.parse("2026-11-15T09:00"), lisbon)
        assertThat(result.isFailure).isTrue()
    }
}
