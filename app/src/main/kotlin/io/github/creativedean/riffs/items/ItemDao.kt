// SPDX-License-Identifier: AGPL-3.0-or-later

package io.github.creativedean.riffs.items

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import java.time.Instant

/** Writes the `items` table; only the `items` module calls it (docs/ARCHITECTURE.md). */
@Dao
internal interface ItemDao {
    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(item: ItemEntity)

    @Query("SELECT * FROM items WHERE id = :itemId")
    suspend fun find(itemId: String): ItemEntity?

    /** Oldest first, so the duplicate warning always names the same item. */
    @Query("SELECT id, url FROM items ORDER BY createdAt, id")
    suspend fun readLinks(): List<ItemLink>

    /** Stable snapshot order for the backup document (docs/api.md §4). */
    @Query("SELECT * FROM items ORDER BY id")
    suspend fun readAll(): List<ItemEntity>

    @Query("UPDATE items SET url = :url, updatedAt = :updatedAt WHERE id = :itemId")
    suspend fun updateUrl(
        itemId: String,
        url: String,
        updatedAt: Instant,
    ): Int

    @Query("UPDATE items SET status = :status, updatedAt = :updatedAt WHERE id = :itemId")
    suspend fun updateStatus(
        itemId: String,
        status: ItemStatus,
        updatedAt: Instant,
    ): Int

    @Query("DELETE FROM items WHERE id = :itemId")
    suspend fun delete(itemId: String): Int

    /** Replaces the table during an import; only the `backup` module calls it through `Items`. */
    @Query("DELETE FROM items")
    suspend fun deleteAll(): Int

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertAll(items: List<ItemEntity>)
}
