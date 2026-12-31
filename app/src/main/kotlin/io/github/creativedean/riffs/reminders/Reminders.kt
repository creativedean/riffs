// SPDX-License-Identifier: AGPL-3.0-or-later

package io.github.creativedean.riffs.reminders

import androidx.room.withTransaction
import io.github.creativedean.riffs.IdGenerator
import io.github.creativedean.riffs.database.RiffsDatabase
import io.github.creativedean.riffs.database.storageGuarded
import io.github.creativedean.riffs.items.ItemDetails
import io.github.creativedean.riffs.items.ItemDraft
import io.github.creativedean.riffs.items.ItemLink
import io.github.creativedean.riffs.items.Items
import io.github.creativedean.riffs.recurrence.RecurrenceRule
import kotlinx.coroutines.flow.Flow
import java.time.Clock
import java.time.LocalDateTime
import java.time.ZoneId

/**
 * Persistence for the reminder, its recurrence rule and the item it brings back. Creation is the
 * only path that writes all three tables, in one transaction, so an item never exists without its
 * reminder and a reminder never points at a rule that was not written with it
 * (docs/ARCHITECTURE.md, `reminders`).
 */
internal class Reminders(
    private val database: RiffsDatabase,
    private val items: Items,
    private val clock: Clock,
    ids: IdGenerator,
) {
    internal val rules = RecurrenceRules(database, clock, ids)
    internal val completion = OccurrenceCompletion(database, items, rules, clock)

    suspend fun createWithItem(
        url: String,
        firstLocal: LocalDateTime,
        zoneId: ZoneId,
        rule: RecurrenceRule? = null,
        details: ItemDetails = ItemDetails(),
    ): String {
        rules.requireSupported(rule)
        return database.guardedTransaction {
            val now = clock.instant()
            val itemId = items.insert(url, details)
            val savedRule = rule?.let { rules.create(it, now) }
            database.reminderDao().insert(
                ReminderEntity(
                    itemId = itemId,
                    ruleId = savedRule?.id,
                    effectiveLocal = firstLocal,
                    zoneId = zoneId,
                    isPostponed = false,
                    lastCompletedAt = null,
                    createdAt = now,
                    updatedAt = now,
                ),
            )
            itemId
        }
    }

    /**
     * Replaces the content and the schedule of an existing item in one transaction, so a failure leaves
     * both as they were and an edit never adds a second reminder. False when the item has no reminder.
     *
     * [rule] is what the form asks for, anchored on [firstLocal]; null is "do not repeat". The stored
     * rule and the postponed flag stay while neither the date nor the frequency changes, so editing
     * only the content never moves the series.
     */
    suspend fun edit(
        itemId: String,
        draft: ItemDraft,
        firstLocal: LocalDateTime,
        zoneId: ZoneId,
        rule: RecurrenceRule?,
    ): Boolean {
        rules.requireSupported(rule)
        return database.guardedTransaction {
            val current = database.reminderDao().find(itemId)
            if (current == null || !items.updateContent(itemId, draft)) {
                false
            } else {
                val stored = rules.find(itemId)
                val rewrite = current.effectiveLocal != firstLocal || stored?.frequency != rule?.frequency
                database.reminderDao().update(
                    current.copy(
                        effectiveLocal = firstLocal,
                        zoneId = zoneId,
                        // A rewritten rule starts at this date, so it is a regular occurrence again.
                        isPostponed = current.isPostponed && !(rewrite && rule != null),
                        updatedAt = clock.instant(),
                    ),
                )
                if (rewrite) {
                    if (rule == null) rules.remove(itemId) else rules.save(itemId, rule)
                }
                true
            }
        }
    }

    /**
     * Moves only the effective occurrence of an active reminder and marks it postponed; the rule and
     * the last completion stay as they were. The moment was read in [zoneId], the device zone, so it
     * becomes the zone of the last interpretation (ADR 0007). False when the item has no reminder or
     * is completed, so there is nothing to postpone.
     */
    suspend fun postpone(
        itemId: String,
        untilLocal: LocalDateTime,
        zoneId: ZoneId,
    ): Boolean =
        database.guardedTransaction {
            val current = database.reminderDao().find(itemId)
            if (current?.effectiveLocal == null) {
                false
            } else {
                database.reminderDao().update(
                    current.copy(
                        effectiveLocal = untilLocal,
                        zoneId = zoneId,
                        isPostponed = true,
                        updatedAt = clock.instant(),
                    ),
                )
                true
            }
        }

    suspend fun find(itemId: String): ReminderEntity? = database.reminderDao().find(itemId)

    /** Every saved link, oldest first, for the duplicate comparison. */
    suspend fun savedLinks(): List<ItemLink> = storageGuarded { items.readLinks() }

    fun observeAll(): Flow<List<ReminderEntity>> = database.reminderDao().observeAll()

    /** Every item with its reminder, unordered; callers group it with [toAgendaSections]. */
    fun observeAgenda(): Flow<List<AgendaEntry>> = database.reminderDao().observeAgenda()

    /** The detail of one item; emits null when the item does not exist or is deleted. */
    fun observeDetail(itemId: String): Flow<ReminderDetail?> =
        database
            .reminderDao()
            .observeDetail(itemId)
            .storageGuarded()

    /** Deletes the item, its reminder and its rule in one transaction (docs/data-model.md §6). */
    suspend fun delete(itemId: String): Boolean =
        database.guardedTransaction {
            val ruleId = database.reminderDao().find(itemId)?.ruleId
            val deleted = items.delete(itemId)
            if (deleted && ruleId != null) rules.delete(ruleId)
            deleted
        }

    /**
     * Replaces the tables with the restored rows, preserving the identifiers, the effective local
     * date, the zone, the completion and every rule field; only the `backup` module calls it,
     * inside the import transaction (docs/ARCHITECTURE.md, `reminders`).
     */
    suspend fun restoreAll(
        reminders: List<ReminderEntity>,
        restoredRules: List<RecurrenceRuleEntity>,
    ) {
        database.reminderDao().deleteAll()
        rules.restoreAll(restoredRules)
        if (reminders.isNotEmpty()) database.reminderDao().insertAll(reminders)
    }

    /** Read-only snapshot for the backup export; only the `backup` module calls it. */
    suspend fun readAll(): List<ReminderEntity> = database.reminderDao().readAll()
}

/** One transaction whose platform failure leaves as a [io.github.creativedean.riffs.database.StorageFailure]. */
internal suspend fun <T> RiffsDatabase.guardedTransaction(block: suspend () -> T): T =
    storageGuarded { withTransaction(block) }
