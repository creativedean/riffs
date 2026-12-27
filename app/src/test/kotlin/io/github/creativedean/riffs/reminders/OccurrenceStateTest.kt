// SPDX-License-Identifier: AGPL-3.0-or-later

package io.github.creativedean.riffs.reminders

import com.google.common.truth.Truth.assertThat
import io.github.creativedean.riffs.items.ItemStatus
import org.junit.Test
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneId

class OccurrenceStateTest {
    private val zone = ZoneId.of("Europe/Lisbon")

    // 09:00 in Lisbon (UTC+0 in winter).
    private val now = Instant.parse("2026-11-15T09:00:00Z")

    private fun detail(
        local: String?,
        status: ItemStatus = ItemStatus.ACTIVE,
        postponed: Boolean = false,
    ) = ReminderDetail(
        itemId = "a",
        url = "https://example.com/a",
        status = status,
        effectiveLocal = local?.let(LocalDateTime::parse),
        zoneId = zone,
        isPostponed = postponed,
        lastCompletedAt = null,
        savedAt = now,
    )

    @Test
    fun a_future_occurrence_is_pending() {
        assertThat(detail("2026-11-15T09:01").occurrenceState(now)).isEqualTo(OccurrenceState.PENDING)
    }

    @Test
    fun an_occurrence_at_or_before_now_is_overdue() {
        assertThat(detail("2026-11-15T09:00").occurrenceState(now)).isEqualTo(OccurrenceState.OVERDUE)
        assertThat(detail("2026-11-14T09:00").occurrenceState(now)).isEqualTo(OccurrenceState.OVERDUE)
    }

    @Test
    fun a_postponed_future_occurrence_is_postponed() {
        assertThat(detail("2026-11-16T09:00", postponed = true).occurrenceState(now))
            .isEqualTo(OccurrenceState.POSTPONED)
    }

    @Test
    fun a_postponed_occurrence_that_has_passed_is_overdue() {
        assertThat(detail("2026-11-15T08:00", postponed = true).occurrenceState(now))
            .isEqualTo(OccurrenceState.OVERDUE)
    }

    @Test
    fun a_completed_item_is_completed_whatever_its_date() {
        assertThat(detail(null, status = ItemStatus.COMPLETED).occurrenceState(now))
            .isEqualTo(OccurrenceState.COMPLETED)
        assertThat(detail("2026-11-14T09:00", status = ItemStatus.COMPLETED).occurrenceState(now))
            .isEqualTo(OccurrenceState.COMPLETED)
    }

    @Test
    fun the_date_is_read_in_the_reminder_zone() {
        // 07:00 wall-clock is 07:00Z in Lisbon (already past at 09:00Z) but 10:00Z in Sao Paulo (UTC-3).
        val lisbon = detail("2026-11-15T07:00")
        val saoPaulo = lisbon.copy(zoneId = ZoneId.of("America/Sao_Paulo"))

        assertThat(lisbon.occurrenceState(now)).isEqualTo(OccurrenceState.OVERDUE)
        assertThat(saoPaulo.occurrenceState(now)).isEqualTo(OccurrenceState.PENDING)
    }
}
