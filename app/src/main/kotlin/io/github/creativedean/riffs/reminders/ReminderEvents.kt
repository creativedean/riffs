// SPDX-License-Identifier: AGPL-3.0-or-later

package io.github.creativedean.riffs.reminders

import io.github.creativedean.riffs.database.RiffsDatabase
import io.github.creativedean.riffs.items.ItemStatus
import io.github.creativedean.riffs.recurrence.Recurrence
import java.time.Clock
import java.time.LocalDateTime

/** What the alarm schedule asks of the stored reminders (docs/ARCHITECTURE.md, `reminders`). */
internal class ReminderEvents(
    private val database: RiffsDatabase,
    private val clock: Clock,
) {
    private val recurrence = Recurrence()

    /**
     * The earliest future local date at which an alarm must fire for [itemId]: the effective date or
     * the next regular one. Null when there is none: a completed or unknown item, or a one-off date
     * already reached. It never returns a date in the past, so a caller cannot reschedule in a loop.
     * The comparison is between instants, so a time skipped in spring is still ahead until the moment
     * it moves to, and one repeated in autumn counts only the first time (FR-NOT-007).
     */
    suspend fun nextEvent(itemId: String): LocalDateTime? {
        val entry =
            if (database.awaitingMigration.value) {
                null
            } else {
                database.reminderDao().findEntry(itemId)?.takeIf { it.status == ItemStatus.ACTIVE }
            }
        val effective = entry?.effectiveLocal ?: return null
        val now = clock.instant()
        val regular = findRule(itemId)?.let { recurrence.firstAhead(it, now, clock.zone) }
        return listOfNotNull(effective, regular)
            .filter { it.atZone(clock.zone).toInstant().isAfter(now) }
            .minByOrNull { it.atZone(clock.zone).toInstant() }
    }

    /**
     * Records the device zone as the zone of the last interpretation, keeping every local time
     * (ADR 0007), brings the recurring reminders up to date and returns the items whose alarms may
     * need rebuilding.
     */
    suspend fun reinterpretInCurrentZone(): List<String> {
        // These two writes run without a screen: a file reported as damaged, or waiting for a
        // destructive migration, is left to the user (FR-BKP-007, data-model.md §5).
        if (database.damaged.value || database.awaitingMigration.value) return emptyList()
        database.reminderDao().updateZone(clock.zone)
        val itemIds = database.reminderDao().readAll().map { it.itemId }
        itemIds.forEach { advance(it) }
        return itemIds
    }

    /**
     * What an alarm that fired for [occurrenceLocal] must present: the entry when that key is the
     * effective one of an active item, before or after the reminder is brought up to date. So a
     * regular date that has arrived is presented in place of a late postponement, and an alarm for
     * a deleted, completed or moved item presents nothing (FR-NOT-008).
     */
    suspend fun onAlarm(
        itemId: String,
        occurrenceLocal: LocalDateTime,
    ): AgendaEntry? {
        if (database.damaged.value || database.awaitingMigration.value) return null
        return database.guardedTransaction {
            val before = database.reminderDao().find(itemId)?.effectiveLocal
            advance(itemId)
            database
                .reminderDao()
                .findEntry(itemId)
                ?.takeIf { it.status == ItemStatus.ACTIVE }
                ?.takeIf { occurrenceLocal == before || occurrenceLocal == it.effectiveLocal }
        }
    }

    /**
     * Moves a recurring reminder to the latest regular date reached without user action
     * (docs/data-model.md §4). A postponement made after that date arrived is kept.
     */
    private suspend fun advance(itemId: String) =
        database.guardedTransaction {
            val current = database.reminderDao().find(itemId)
            val effective = current?.effectiveLocal
            val rule = findRule(itemId)
            if (effective != null && rule != null) {
                val now = clock.instant()
                val reached = recurrence.lastReached(rule, now, clock.zone)
                if (reached != null && current.isReplacedBy(reached)) {
                    database.reminderDao().update(
                        current.copy(
                            effectiveLocal = reached,
                            zoneId = clock.zone,
                            isPostponed = false,
                            updatedAt = now,
                        ),
                    )
                }
            }
        }

    private fun ReminderEntity.isReplacedBy(reached: LocalDateTime): Boolean {
        val effective = effectiveLocal ?: return false
        val arrivedAfterPostponing = isPostponed && reached.atZone(clock.zone).toInstant() > updatedAt
        return effective < reached || arrivedAfterPostponing
    }

    private suspend fun findRule(itemId: String): RecurrenceRuleEntity? =
        database
            .reminderDao()
            .find(itemId)
            ?.ruleId
            ?.let { database.recurrenceRuleDao().find(it) }
}
