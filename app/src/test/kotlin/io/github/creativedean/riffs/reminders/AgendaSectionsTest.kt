// SPDX-License-Identifier: AGPL-3.0-or-later

package io.github.creativedean.riffs.reminders

import com.google.common.truth.Truth.assertThat
import io.github.creativedean.riffs.items.ItemStatus
import org.junit.Test
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneId

class AgendaSectionsTest {
    private val zone = ZoneId.of("Europe/Lisbon")
    private val now: Instant = Instant.parse("2026-11-15T12:00:00Z")

    private fun active(
        id: String,
        local: String,
        zoneId: ZoneId = zone,
    ) = AgendaEntry(id, "https://example.com/$id", ItemStatus.ACTIVE, LocalDateTime.parse(local), zoneId, false, null)

    private fun completed(
        id: String,
        at: String,
    ) = AgendaEntry(id, "https://example.com/$id", ItemStatus.COMPLETED, null, zone, false, Instant.parse(at))

    private fun groupsOf(vararg entries: AgendaEntry) = entries.toList().toAgendaSections(now).map { it.group }

    @Test
    fun an_empty_agenda_has_no_sections() {
        assertThat(emptyList<AgendaEntry>().toAgendaSections(now)).isEmpty()
    }

    @Test
    fun entries_fall_in_the_expected_group_and_groups_stay_in_display_order() {
        val sections =
            listOf(
                completed("done", "2026-11-14T10:00:00Z"),
                active("later", "2026-11-30T09:00"),
                active("week", "2026-11-22T09:00"),
                active("tomorrow", "2026-11-16T09:00"),
                active("today", "2026-11-15T18:00"),
                active("overdue", "2026-11-15T11:00"),
            ).toAgendaSections(now)

        assertThat(sections.map { it.group })
            .containsExactly(
                AgendaGroup.OVERDUE,
                AgendaGroup.TODAY,
                AgendaGroup.TOMORROW,
                AgendaGroup.NEXT_7_DAYS,
                AgendaGroup.LATER,
                AgendaGroup.COMPLETED,
            ).inOrder()
        assertThat(sections.map { it.entries.single().itemId })
            .containsExactly("overdue", "today", "tomorrow", "week", "later", "done")
            .inOrder()
    }

    @Test
    fun groups_without_entries_are_omitted() {
        assertThat(groupsOf(active("a", "2026-11-16T09:00"))).containsExactly(AgendaGroup.TOMORROW)
    }

    @Test
    fun the_boundary_between_overdue_and_today_is_the_current_instant() {
        assertThat(groupsOf(active("exact", "2026-11-15T12:00"))).containsExactly(AgendaGroup.OVERDUE)
        assertThat(groupsOf(active("next", "2026-11-15T12:01"))).containsExactly(AgendaGroup.TODAY)
    }

    @Test
    fun the_seventh_day_is_the_last_of_the_next_seven_days() {
        assertThat(groupsOf(active("a", "2026-11-22T09:00"))).containsExactly(AgendaGroup.NEXT_7_DAYS)
        assertThat(groupsOf(active("b", "2026-11-23T09:00"))).containsExactly(AgendaGroup.LATER)
    }

    @Test
    fun active_entries_are_ordered_by_effective_date_nearest_first() {
        val section =
            listOf(
                active("c", "2026-11-20T09:00"),
                active("a", "2026-11-17T09:00"),
                active("b", "2026-11-17T18:00"),
            ).toAgendaSections(now).single()

        assertThat(section.entries.map { it.itemId }).containsExactly("a", "b", "c").inOrder()
    }

    @Test
    fun entries_with_the_same_effective_date_keep_a_stable_order_by_id() {
        val section =
            listOf(active("b", "2026-11-17T09:00"), active("a", "2026-11-17T09:00"))
                .toAgendaSections(now)
                .single()

        assertThat(section.entries.map { it.itemId }).containsExactly("a", "b").inOrder()
    }

    @Test
    fun entries_in_different_zones_are_compared_by_the_instant_they_denote() {
        val newYork = ZoneId.of("America/New_York")
        // 09:00 in New York is 14:00Z, after 10:30 in Lisbon (10:30Z) on the same calendar day.
        val section =
            listOf(active("ny", "2026-11-17T09:00", newYork), active("lisbon", "2026-11-17T10:30"))
                .toAgendaSections(now)
                .single()

        assertThat(section.entries.map { it.itemId }).containsExactly("lisbon", "ny").inOrder()
    }

    @Test
    fun the_day_of_an_entry_is_taken_in_its_own_zone() {
        val tokyo = ZoneId.of("Asia/Tokyo")
        // 12:00Z is 21:00 on 15 Nov in Tokyo; 09:00 on 16 Nov there is tomorrow, though 00:00Z.
        assertThat(groupsOf(active("jp", "2026-11-16T09:00", tokyo))).containsExactly(AgendaGroup.TOMORROW)
    }

    @Test
    fun completed_entries_come_last_with_the_latest_completion_first() {
        val sections =
            listOf(
                completed("old", "2026-11-01T10:00:00Z"),
                active("open", "2026-11-16T09:00"),
                completed("new", "2026-11-14T10:00:00Z"),
            ).toAgendaSections(now)

        assertThat(sections.last().group).isEqualTo(AgendaGroup.COMPLETED)
        assertThat(sections.last().entries.map { it.itemId }).containsExactly("new", "old").inOrder()
    }
}
