// SPDX-License-Identifier: AGPL-3.0-or-later

package io.github.creativedean.riffs.reminders

import androidx.room.withTransaction
import io.github.creativedean.riffs.database.RiffsDatabase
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
        database.withTransaction {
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

    suspend fun find(itemId: String): ReminderEntity? = database.reminderDao().find(itemId)

    fun observeAll(): Flow<List<ReminderEntity>> = database.reminderDao().observeAll()

    /** Every item with its reminder, unordered; callers group it with [toAgendaSections]. */
    fun observeAgenda(): Flow<List<AgendaEntry>> = database.reminderDao().observeAgenda()

    suspend fun update(reminder: ReminderEntity) = database.reminderDao().update(reminder)

    suspend fun delete(itemId: String): Boolean = items.delete(itemId)

    /** Read-only snapshot for the backup export; only the `backup` module calls it. */
    suspend fun readAll(): List<ReminderEntity> = database.reminderDao().readAll()
}
