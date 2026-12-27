// SPDX-License-Identifier: AGPL-3.0-or-later

package io.github.creativedean.riffs.reminders

import com.google.common.truth.Truth.assertThat
import org.junit.Test
import java.time.LocalDateTime
import java.time.ZoneId

class ReminderTypeConvertersTest {
    private val converters = ReminderTypeConverters()

    @Test
    fun wall_clock_time_round_trips_as_iso_local_text() {
        val local = LocalDateTime.parse("2026-11-20T09:00")

        assertThat(converters.fromLocalDateTime(local)).isEqualTo("2026-11-20T09:00:00")
        assertThat(converters.toLocalDateTime(converters.fromLocalDateTime(local))).isEqualTo(local)
    }

    @Test
    fun a_missing_wall_clock_time_stays_null() {
        assertThat(converters.fromLocalDateTime(null)).isNull()
        assertThat(converters.toLocalDateTime(null)).isNull()
    }

    @Test
    fun zone_round_trips_as_its_iana_id() {
        val zone = ZoneId.of("Europe/Lisbon")

        assertThat(converters.fromZoneId(zone)).isEqualTo("Europe/Lisbon")
        assertThat(converters.toZoneId(converters.fromZoneId(zone))).isEqualTo(zone)
    }
}
