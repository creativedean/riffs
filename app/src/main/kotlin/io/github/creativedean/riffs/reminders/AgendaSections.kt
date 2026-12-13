// SPDX-License-Identifier: AGPL-3.0-or-later

package io.github.creativedean.riffs.reminders

import io.github.creativedean.riffs.items.ItemStatus
import java.time.Instant
import java.time.LocalDateTime

/** Time groups of the reminders list, declared in display order (docs/ux-specification.md, SCR-001). */
internal enum class AgendaGroup {
    OVERDUE,
    TODAY,
    TOMORROW,
    NEXT_7_DAYS,
    LATER,
    COMPLETED,
}

internal data class AgendaSection(
    val group: AgendaGroup,
    val entries: List<AgendaEntry>,
)

/**
 * Groups and orders the agenda for [now] (FR-MGT-001, FR-MGT-002).
 *
 * Active entries are ordered by the instant their effective local date denotes, nearest first, with
 * the id as a stable tie-break. The calendar day of each entry is read in its own zone, so a zone
 * change never moves the local date. Completed entries come last, latest completion first. Groups
 * without entries are omitted.
 */
internal fun List<AgendaEntry>.toAgendaSections(now: Instant): List<AgendaSection> {
    val (done, open) = partition { it.status == ItemStatus.COMPLETED }
    val byGroup =
        open
            .sortedWith(compareBy<AgendaEntry> { it.sortInstant() }.thenBy { it.itemId })
            .groupBy { it.groupAt(now) }
    val completed =
        done.sortedWith(
            compareByDescending<AgendaEntry> { it.lastCompletedAt ?: Instant.MIN }.thenBy { it.itemId },
        )
    return AgendaGroup.entries.mapNotNull { group ->
        val entries = if (group == AgendaGroup.COMPLETED) completed else byGroup[group].orEmpty()
        entries.takeIf { it.isNotEmpty() }?.let { AgendaSection(group, it) }
    }
}

// An active entry always has a date (docs/data-model.md §3); a row that breaks that sorts last
// instead of failing the whole list.
private fun AgendaEntry.sortInstant(): Instant = effectiveLocal?.atZone(zoneId)?.toInstant() ?: Instant.MAX

private fun AgendaEntry.groupAt(now: Instant): AgendaGroup {
    val local = effectiveLocal ?: return AgendaGroup.LATER
    val nowLocal = LocalDateTime.ofInstant(now, zoneId)
    val today = nowLocal.toLocalDate()
    return when {
        !local.isAfter(nowLocal) -> AgendaGroup.OVERDUE
        local.toLocalDate() == today -> AgendaGroup.TODAY
        local.toLocalDate() == today.plusDays(1) -> AgendaGroup.TOMORROW
        local.toLocalDate() <= today.plusDays(NEXT_DAYS) -> AgendaGroup.NEXT_7_DAYS
        else -> AgendaGroup.LATER
    }
}

private const val NEXT_DAYS = 7L
