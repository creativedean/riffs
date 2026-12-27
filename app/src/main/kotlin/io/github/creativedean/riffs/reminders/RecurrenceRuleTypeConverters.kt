// SPDX-License-Identifier: AGPL-3.0-or-later

package io.github.creativedean.riffs.reminders

import androidx.room.TypeConverter
import io.github.creativedean.riffs.recurrence.AdvancePolicy
import io.github.creativedean.riffs.recurrence.Frequency
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter

/**
 * Explicit Room mappings for [RecurrenceRuleEntity]: enums as their stable strings and wall-clock
 * values as local ISO text, never an instant (docs/data-model.md §2 and §5).
 */
internal class RecurrenceRuleTypeConverters {
    @TypeConverter
    fun fromFrequency(value: Frequency): String = value.stored

    @TypeConverter
    fun toFrequency(value: String): Frequency = Frequency.fromStored(value)

    @TypeConverter
    fun fromAdvancePolicy(value: AdvancePolicy): String = value.stored

    @TypeConverter
    fun toAdvancePolicy(value: String): AdvancePolicy = AdvancePolicy.fromStored(value)

    @TypeConverter
    fun fromLocalDate(value: LocalDate): String = DateTimeFormatter.ISO_LOCAL_DATE.format(value)

    @TypeConverter
    fun toLocalDate(value: String): LocalDate = LocalDate.parse(value)

    @TypeConverter
    fun fromLocalTime(value: LocalTime): String = LOCAL_TIME.format(value)

    @TypeConverter
    fun toLocalTime(value: String): LocalTime = LocalTime.parse(value)

    private companion object {
        val LOCAL_TIME: DateTimeFormatter = DateTimeFormatter.ofPattern("HH:mm:ss")
    }
}
