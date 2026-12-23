// SPDX-License-Identifier: AGPL-3.0-or-later

package io.github.creativedean.riffs.reminders

import com.google.common.truth.Truth.assertThat
import org.junit.Test
import java.time.LocalDateTime
import java.time.LocalTime

class PostponeOptionsTest {
    private val nine = LocalTime.of(9, 0)

    @Test
    fun later_today_is_three_hours_ahead_rounded_up_to_the_next_full_hour() {
        val options = postponeOptions(LocalDateTime.parse("2026-11-15T10:20"), nine)

        assertThat(options.laterToday).isEqualTo(LocalDateTime.parse("2026-11-15T14:00"))
    }

    @Test
    fun later_today_on_the_hour_keeps_that_hour() {
        val options = postponeOptions(LocalDateTime.parse("2026-11-15T10:00"), nine)

        assertThat(options.laterToday).isEqualTo(LocalDateTime.parse("2026-11-15T13:00"))
    }

    @Test
    fun later_today_is_missing_when_it_falls_on_another_day() {
        val options = postponeOptions(LocalDateTime.parse("2026-11-15T21:30"), nine)

        assertThat(options.laterToday).isNull()
    }

    @Test
    fun tomorrow_and_next_week_use_the_default_time() {
        val options = postponeOptions(LocalDateTime.parse("2026-11-15T10:20"), nine)

        assertThat(options.tomorrow).isEqualTo(LocalDateTime.parse("2026-11-16T09:00"))
        assertThat(options.inSevenDays).isEqualTo(LocalDateTime.parse("2026-11-22T09:00"))
    }
}
