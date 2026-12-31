// SPDX-License-Identifier: AGPL-3.0-or-later

package io.github.creativedean.riffs.reminders

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow
import java.time.ZoneId

/** Reads and writes the `reminders` table; only the `reminders` module calls it. */
@Dao
internal interface ReminderDao {
    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(reminder: ReminderEntity)

    @Update
    suspend fun update(reminder: ReminderEntity)

    @Query("SELECT * FROM reminders WHERE itemId = :itemId")
    suspend fun find(itemId: String): ReminderEntity?

    /** A change of zone is not an edit, so `updatedAt` stays. */
    @Query("UPDATE reminders SET zoneId = :zoneId WHERE zoneId != :zoneId")
    suspend fun updateZone(zoneId: ZoneId)

    /** Stable snapshot order for the backup document (docs/api.md §4). */
    @Query("SELECT * FROM reminders ORDER BY itemId")
    suspend fun readAll(): List<ReminderEntity>

    @Query("SELECT * FROM reminders ORDER BY effectiveLocal IS NULL, effectiveLocal, itemId")
    fun observeAll(): Flow<List<ReminderEntity>>

    /** Ordering is a domain rule applied in Kotlin ([toAgendaSections]); the query only joins. */
    @Query(
        "SELECT r.itemId, i.url, i.title, i.contentType, i.status, r.effectiveLocal, r.zoneId, " +
            "r.isPostponed, r.lastCompletedAt, " +
            "rr.frequency " +
            "FROM reminders r JOIN items i ON i.id = r.itemId " +
            "LEFT JOIN recurrence_rules rr ON rr.id = r.ruleId",
    )
    fun observeAgenda(): Flow<List<AgendaEntry>>

    /** The single entry an alarm can present; null when the item or its reminder is gone. */
    @Query(
        "SELECT r.itemId, i.url, i.title, i.contentType, i.status, r.effectiveLocal, r.zoneId, " +
            "r.isPostponed, r.lastCompletedAt, " +
            "rr.frequency " +
            "FROM reminders r JOIN items i ON i.id = r.itemId " +
            "LEFT JOIN recurrence_rules rr ON rr.id = r.ruleId WHERE r.itemId = :itemId",
    )
    suspend fun findEntry(itemId: String): AgendaEntry?

    /** One item with its reminder, re-emitted on every change of either row; null once either is gone. */
    @Query(
        "SELECT r.itemId, i.url, i.title, i.contentType, i.status, r.effectiveLocal, r.zoneId, " +
            "r.isPostponed, r.lastCompletedAt, " +
            "i.createdAt AS savedAt, i.notes, rr.frequency " +
            "FROM reminders r JOIN items i ON i.id = r.itemId " +
            "LEFT JOIN recurrence_rules rr ON rr.id = r.ruleId WHERE r.itemId = :itemId",
    )
    fun observeDetail(itemId: String): Flow<ReminderDetail?>

    /** Replaces the table during an import; only the `backup` module calls it through `Reminders`. */
    @Query("DELETE FROM reminders")
    suspend fun deleteAll(): Int

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertAll(reminders: List<ReminderEntity>)
}
