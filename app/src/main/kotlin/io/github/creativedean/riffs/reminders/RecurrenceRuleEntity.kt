// SPDX-License-Identifier: AGPL-3.0-or-later

package io.github.creativedean.riffs.reminders

import androidx.room.Entity
import androidx.room.PrimaryKey
import io.github.creativedean.riffs.recurrence.AdvancePolicy
import io.github.creativedean.riffs.recurrence.Frequency
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime

/**
 * Row of the `recurrence_rules` table, owned by the `reminders` module (docs/data-model.md §2).
 * A reminder references it through `ReminderEntity.ruleId`; the rule is removed with that reminder.
 */
@Entity(tableName = "recurrence_rules")
internal data class RecurrenceRuleEntity(
    @PrimaryKey val id: String,
    val frequency: Frequency,
    val interval: Int,
    val anchorLocalDate: LocalDate,
    val anchorLocalTime: LocalTime,
    val anchorDayOfMonth: Int?,
    val advancePolicy: AdvancePolicy,
    val createdAt: Instant,
    val updatedAt: Instant,
)
