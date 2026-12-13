// SPDX-License-Identifier: AGPL-3.0-or-later

package io.github.creativedean.riffs.reminders

import androidx.room.TypeConverter
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter

/**
 * Wall-clock values are stored as local ISO text and their zone separately, never as an instant
 * (docs/data-model.md §2). An instant alone would lose the local date across a zone change.
 */
internal class ReminderTypeConverters {
    @TypeConverter
    fun fromLocalDateTime(value: LocalDateTime?): String? = value?.format(DateTimeFormatter.ISO_LOCAL_DATE_TIME)

    @TypeConverter
    fun toLocalDateTime(value: String?): LocalDateTime? = value?.let(LocalDateTime::parse)

    @TypeConverter
    fun fromZoneId(value: ZoneId): String = value.id

    @TypeConverter
    fun toZoneId(value: String): ZoneId = ZoneId.of(value)
}
