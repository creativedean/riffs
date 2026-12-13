// SPDX-License-Identifier: AGPL-3.0-or-later

package io.github.creativedean.riffs.items

import com.google.common.truth.Truth.assertThat
import org.junit.Assert.assertThrows
import org.junit.Test
import java.time.Instant

class ItemTypeConvertersTest {
    private val converters = ItemTypeConverters()

    @Test
    fun status_is_stored_as_its_stable_string_value() {
        assertThat(converters.fromStatus(ItemStatus.ACTIVE)).isEqualTo("active")
        assertThat(converters.fromStatus(ItemStatus.COMPLETED)).isEqualTo("completed")
    }

    @Test
    fun status_round_trips_through_its_stored_value() {
        ItemStatus.entries.forEach { status ->
            assertThat(converters.toStatus(converters.fromStatus(status))).isEqualTo(status)
        }
    }

    @Test
    fun an_unknown_stored_status_is_rejected() {
        assertThrows(IllegalArgumentException::class.java) { converters.toStatus("archived") }
    }

    @Test
    fun an_instant_round_trips_as_epoch_milliseconds() {
        val instant = Instant.parse("2026-12-13T01:02:03.456Z")

        assertThat(converters.fromInstant(instant)).isEqualTo(instant.toEpochMilli())
        assertThat(converters.toInstant(converters.fromInstant(instant))).isEqualTo(instant)
    }
}
