// SPDX-License-Identifier: AGPL-3.0-or-later

package io.github.creativedean.riffs.reminders

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update

/** Reads and writes the `recurrence_rules` table; only the `reminders` module calls it. */
@Dao
internal interface RecurrenceRuleDao {
    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(rule: RecurrenceRuleEntity)

    @Update
    suspend fun update(rule: RecurrenceRuleEntity)

    @Query("SELECT * FROM recurrence_rules WHERE id = :ruleId")
    suspend fun find(ruleId: String): RecurrenceRuleEntity?

    /** Stable snapshot order for the backup document (docs/api.md §4). */
    @Query("SELECT * FROM recurrence_rules ORDER BY id")
    suspend fun readAll(): List<RecurrenceRuleEntity>

    @Query("DELETE FROM recurrence_rules WHERE id = :ruleId")
    suspend fun delete(ruleId: String): Int

    @Query("DELETE FROM recurrence_rules")
    suspend fun deleteAll(): Int

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertAll(rules: List<RecurrenceRuleEntity>)
}
