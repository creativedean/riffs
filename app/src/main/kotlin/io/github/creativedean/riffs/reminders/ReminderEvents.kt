// SPDX-License-Identifier: AGPL-3.0-or-later

package io.github.creativedean.riffs.reminders

import io.github.creativedean.riffs.database.RiffsDatabase
import io.github.creativedean.riffs.items.ItemStatus
import java.time.Clock
import java.time.LocalDateTime

/** What the alarm schedule asks of the stored reminders (docs/ARCHITECTURE.md, `reminders`). */
internal class ReminderEvents(
    private val database: RiffsDatabase,
    private val clock: Clock,
) {
    /**
     * The earliest future local date at which an alarm must fire for [itemId], or null when there is
     * none: a completed or unknown item, or a date that has already been reached. It never returns a
     * date in the past, so a caller cannot reschedule in a loop (docs/ARCHITECTURE.md, `reminders`).
     * The comparison is between instants, so a time skipped in spring is still ahead until the moment
     * it moves to, and one repeated in autumn counts only the first time (FR-NOT-007).
     */
    suspend fun nextEvent(itemId: String): LocalDateTime? =
        database
            .reminderDao()
            .findEntry(itemId)
            ?.takeIf { it.status == ItemStatus.ACTIVE }
            ?.effectiveLocal
            ?.takeIf { it.atZone(clock.zone).toInstant().isAfter(clock.instant()) }

    /**
     * Records the device zone as the zone of the last interpretation, keeping every local time
     * (ADR 0007), and returns the items whose alarms may need rebuilding.
     */
    suspend fun reinterpretInCurrentZone(): List<String> {
        database.reminderDao().updateZone(clock.zone)
        return database.reminderDao().readAll().map { it.itemId }
    }

    /**
     * What an alarm that fired for [occurrenceLocal] must present: the entry while that key is still
     * the effective one of an active item, null once the item was deleted, completed or moved, so a
     * stale alarm presents nothing (FR-NOT-008).
     */
    suspend fun onAlarm(
        itemId: String,
        occurrenceLocal: LocalDateTime,
    ): AgendaEntry? =
        database
            .reminderDao()
            .findEntry(itemId)
            ?.takeIf { it.status == ItemStatus.ACTIVE && it.effectiveLocal == occurrenceLocal }
}
