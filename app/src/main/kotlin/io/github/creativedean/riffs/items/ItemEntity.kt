// SPDX-License-Identifier: AGPL-3.0-or-later

package io.github.creativedean.riffs.items

import androidx.room.Entity
import androidx.room.PrimaryKey
import java.time.Instant

/** Row of the `items` table, owned by the `items` module (docs/data-model.md §2). */
@Entity(tableName = "items")
internal data class ItemEntity(
    @PrimaryKey val id: String,
    val url: String,
    val status: ItemStatus,
    val createdAt: Instant,
    val updatedAt: Instant,
    val title: String? = null,
    val contentType: ContentType? = null,
    val notes: String? = null,
)
