// SPDX-License-Identifier: AGPL-3.0-or-later

package io.github.creativedean.riffs.reminders

import io.github.creativedean.riffs.items.ContentType
import io.github.creativedean.riffs.items.ItemStatus
import io.github.creativedean.riffs.recurrence.Frequency
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneId

/**
 * Everything the detail screen reads about one item: the item joined with its single reminder
 * (docs/ARCHITECTURE.md, `observeDetail`). It is a read model, not a table; the field names match
 * the columns of the join in [ReminderDao.observeDetail].
 */
internal data class ReminderDetail(
    val itemId: String,
    val url: String,
    val status: ItemStatus,
    val effectiveLocal: LocalDateTime?,
    val zoneId: ZoneId,
    val isPostponed: Boolean,
    val lastCompletedAt: Instant?,
    /** When the item was saved. */
    val savedAt: Instant,
    /** Null on a one-off reminder. */
    val frequency: Frequency? = null,
    val title: String? = null,
    val contentType: ContentType? = null,
    val notes: String? = null,
)

/** State of the current occurrence, shown on the detail (docs/ux-specification.md, SCR-005). */
internal enum class OccurrenceState {
    PENDING,
    OVERDUE,
    POSTPONED,
    COMPLETED,
}

/**
 * The state of the occurrence at [now]. A completed item stays completed; otherwise an occurrence
 * whose effective local date has been reached, read in its own zone, is overdue even when it was
 * postponed, and a postponed one that still lies ahead is postponed.
 */
internal fun ReminderDetail.occurrenceState(now: Instant): OccurrenceState {
    if (status == ItemStatus.COMPLETED) return OccurrenceState.COMPLETED
    val reached = effectiveLocal?.let { !it.isAfter(LocalDateTime.ofInstant(now, zoneId)) } == true
    return when {
        reached -> OccurrenceState.OVERDUE
        isPostponed -> OccurrenceState.POSTPONED
        else -> OccurrenceState.PENDING
    }
}
