// SPDX-License-Identifier: AGPL-3.0-or-later

package io.github.creativedean.riffs.items

import androidx.room.TypeConverter
import java.time.Instant

/** Explicit Room mappings for [ItemEntity]: stable status strings and UTC instants as epoch milliseconds. */
internal class ItemTypeConverters {
    @TypeConverter
    fun fromStatus(status: ItemStatus): String = status.stored

    @TypeConverter
    fun toStatus(value: String): ItemStatus = ItemStatus.fromStored(value)

    @TypeConverter
    fun fromContentType(contentType: ContentType?): String? = contentType?.stored

    @TypeConverter
    fun toContentType(value: String?): ContentType? = value?.let(ContentType::fromStored)

    @TypeConverter
    fun fromInstant(instant: Instant): Long = instant.toEpochMilli()

    @TypeConverter
    fun toInstant(epochMilli: Long): Instant = Instant.ofEpochMilli(epochMilli)
}
