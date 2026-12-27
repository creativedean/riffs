// SPDX-License-Identifier: AGPL-3.0-or-later

package io.github.creativedean.riffs.reminders

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.PrimaryKey
import io.github.creativedean.riffs.items.ItemEntity
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneId

/**
 * Row of the `reminders` table, owned by the `reminders` module (docs/data-model.md §2).
 *
 * The item is the key, so a second reminder for the same item cannot exist. The recurrence
 * reference stays nullable until the rule table arrives with the recurrence issue.
 */
@Entity(
    tableName = "reminders",
    foreignKeys = [
        ForeignKey(
            entity = ItemEntity::class,
            parentColumns = ["id"],
            childColumns = ["itemId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
)
internal data class ReminderEntity(
    @PrimaryKey val itemId: String,
    val ruleId: String?,
    val effectiveLocal: LocalDateTime?,
    val zoneId: ZoneId,
    val isPostponed: Boolean,
    val lastCompletedAt: Instant?,
    val createdAt: Instant,
    val updatedAt: Instant,
)
