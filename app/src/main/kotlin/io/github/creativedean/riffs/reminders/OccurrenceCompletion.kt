// SPDX-License-Identifier: AGPL-3.0-or-later

package io.github.creativedean.riffs.reminders

import io.github.creativedean.riffs.database.RiffsDatabase
import io.github.creativedean.riffs.items.Items
import io.github.creativedean.riffs.recurrence.Recurrence
import java.time.Clock

/** Completes occurrences for [Reminders]; the reminder and the item change in one transaction. */
internal class OccurrenceCompletion(
    private val database: RiffsDatabase,
    private val items: Items,
    private val rules: RecurrenceRules,
    private val clock: Clock,
) {
    private val recurrence = Recurrence()

    suspend fun complete(itemId: String): Boolean =
        database.guardedTransaction {
            val current = database.reminderDao().find(itemId)
            if (current?.effectiveLocal == null) {
                false
            } else {
                val now = clock.instant()
                val next = rules.find(itemId)?.let { recurrence.firstAhead(it, now, clock.zone) }
                database.reminderDao().update(
                    current.copy(
                        effectiveLocal = next,
                        zoneId = clock.zone,
                        isPostponed = false,
                        lastCompletedAt = now,
                        updatedAt = now,
                    ),
                )
                if (next == null) check(items.complete(itemId)) { "A reminder without its item" }
                true
            }
        }
}

/**
 * Marks the current occurrence as lived (FR-OCC-002). A repeating reminder moves to the first
 * regular occurrence after now; a one-off reminder loses its date and its item is completed.
 * False when the item has no reminder or is already completed.
 */
internal suspend fun Reminders.complete(itemId: String): Boolean = completion.complete(itemId)
