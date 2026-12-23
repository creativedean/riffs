// SPDX-License-Identifier: AGPL-3.0-or-later

package io.github.creativedean.riffs.reminders

import androidx.room.withTransaction
import io.github.creativedean.riffs.database.RiffsDatabase
import io.github.creativedean.riffs.database.storageGuarded
import io.github.creativedean.riffs.items.ItemLink
import io.github.creativedean.riffs.items.Items
import kotlinx.coroutines.flow.Flow
import java.time.Clock
import java.time.LocalDateTime
import java.time.ZoneId

/**
 * Persistence for the reminder and the item it brings back. Creation is the only path that writes
 * both tables, in one transaction, so an item never exists without its reminder
 * (docs/ARCHITECTURE.md, `reminders`).
 */
internal class Reminders(
    private val database: RiffsDatabase,
    private val items: Items,
    private val clock: Clock,
) {
    suspend fun createWithItem(
        url: String,
        firstLocal: LocalDateTime,
        zoneId: ZoneId,
    ): String =
        database.guardedTransaction {
            val now = clock.instant()
            val itemId =
                items.insert(url).also { id ->
                    database.reminderDao().insert(
                        ReminderEntity(
                            itemId = id,
                            ruleId = null,
                            effectiveLocal = firstLocal,
                            zoneId = zoneId,
                            isPostponed = false,
                            lastCompletedAt = null,
                            createdAt = now,
                            updatedAt = now,
                        ),
                    )
                }
            itemId
        }

    /**
     * Replaces the link and the schedule of an existing item in one transaction, so a failure leaves
     * both as they were and an edit never adds a second reminder. False when the item has no reminder.
     */
    suspend fun edit(
        itemId: String,
        url: String,
        firstLocal: LocalDateTime,
        zoneId: ZoneId,
    ): Boolean =
        database.guardedTransaction {
            val current = database.reminderDao().find(itemId)
            if (current == null || !items.updateUrl(itemId, url)) {
                false
            } else {
                database.reminderDao().update(
                    current.copy(effectiveLocal = firstLocal, zoneId = zoneId, updatedAt = clock.instant()),
                )
                true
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

    suspend fun delete(itemId: String): Boolean = storageGuarded { items.delete(itemId) }

    /**
     * Replaces the table with the restored rows, preserving the identifiers, the effective local
     * date, the zone and the completion; only the `backup` module calls it, inside the import
     * transaction (docs/ARCHITECTURE.md, `reminders`).
     */
    suspend fun restoreAll(reminders: List<ReminderEntity>) {
        database.reminderDao().deleteAll()
        if (reminders.isNotEmpty()) database.reminderDao().insertAll(reminders)
    }

    /** Read-only snapshot for the backup export; only the `backup` module calls it. */
    suspend fun readAll(): List<ReminderEntity> = database.reminderDao().readAll()
}

/** One transaction whose platform failure leaves as a [io.github.creativedean.riffs.database.StorageFailure]. */
private suspend fun <T> RiffsDatabase.guardedTransaction(block: suspend () -> T): T =
    storageGuarded { withTransaction(block) }
