// SPDX-License-Identifier: AGPL-3.0-or-later

package io.github.creativedean.riffs.reminders

import io.github.creativedean.riffs.items.ContentType
import io.github.creativedean.riffs.items.ItemStatus
import io.github.creativedean.riffs.recurrence.Frequency
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneId

/**
 * One line of the agenda: the item joined with its single reminder (docs/ARCHITECTURE.md,
 * `observeAgenda`). It is a read model, not a table; the field names match the columns of the
 * join in [ReminderDao.observeAgenda].
 */
internal data class AgendaEntry(
    val itemId: String,
    val url: String,
    val status: ItemStatus,
    val effectiveLocal: LocalDateTime?,
    val zoneId: ZoneId,
    val isPostponed: Boolean,
    val lastCompletedAt: Instant?,
    /** Null on a one-off reminder. */
    val frequency: Frequency? = null,
    val title: String? = null,
    val contentType: ContentType? = null,
)
