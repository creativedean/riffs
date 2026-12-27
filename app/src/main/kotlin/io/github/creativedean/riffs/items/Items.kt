// SPDX-License-Identifier: AGPL-3.0-or-later

package io.github.creativedean.riffs.items

import io.github.creativedean.riffs.IdGenerator
import io.github.creativedean.riffs.database.RiffsDatabase
import java.time.Clock

/** Persistence owned by the `items` module; the UI reaches it through `reminders`. */
internal class Items(
    private val database: RiffsDatabase,
    private val clock: Clock,
    private val ids: IdGenerator,
) {
    suspend fun insert(url: String): String {
        val now = clock.instant()
        val id = ids.newId()
        database.itemDao().insert(
            ItemEntity(
                id = id,
                url = url,
                status = ItemStatus.ACTIVE,
                createdAt = now,
                updatedAt = now,
            ),
        )
        return id
    }

    /** Replaces the link of an existing item; its id, status and save date stay. False when it does not exist. */
    suspend fun updateUrl(
        itemId: String,
        url: String,
    ): Boolean = database.itemDao().updateUrl(itemId, url, clock.instant()) > 0

    /** Closes a one-off item, the only domain path that writes the completed status. */
    suspend fun complete(itemId: String): Boolean =
        database.itemDao().updateStatus(itemId, ItemStatus.COMPLETED, clock.instant()) > 0

    suspend fun readLinks(): List<ItemLink> = database.itemDao().readLinks()

    suspend fun delete(itemId: String): Boolean = database.itemDao().delete(itemId) > 0

    /**
     * Replaces the table with the restored rows, preserving every exported field; only the `backup`
     * module calls it, inside the import transaction (docs/ARCHITECTURE.md, `items`).
     */
    suspend fun restoreAll(items: List<ItemEntity>) {
        database.itemDao().deleteAll()
        if (items.isNotEmpty()) database.itemDao().insertAll(items)
    }

    /** Read-only snapshot for the backup export; only the `backup` module calls it. */
    suspend fun readAll(): List<ItemEntity> = database.itemDao().readAll()
}
