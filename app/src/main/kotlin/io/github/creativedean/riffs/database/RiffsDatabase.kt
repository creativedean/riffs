// SPDX-License-Identifier: AGPL-3.0-or-later

package io.github.creativedean.riffs.database

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import androidx.room.migration.Migration
import io.github.creativedean.riffs.items.ItemDao
import io.github.creativedean.riffs.items.ItemEntity
import io.github.creativedean.riffs.items.ItemTypeConverters
import io.github.creativedean.riffs.reminders.ReminderDao
import io.github.creativedean.riffs.reminders.ReminderEntity
import io.github.creativedean.riffs.reminders.ReminderTypeConverters

/**
 * The single Room database. The schema is exported to `app/schemas/` and reviewed like code.
 *
 * Every version bump ships a numbered `Schema<from>To<to>Migration` and a migration test.
 * `fallbackToDestructiveMigration` is forbidden (docs/data-model.md §5); detekt fails the build on it.
 */
@Database(
    entities = [ItemEntity::class, ReminderEntity::class],
    version = RiffsDatabase.VERSION,
    exportSchema = true,
)
@TypeConverters(ItemTypeConverters::class, ReminderTypeConverters::class)
internal abstract class RiffsDatabase : RoomDatabase() {
    abstract fun itemDao(): ItemDao

    abstract fun reminderDao(): ReminderDao

    companion object {
        const val VERSION = 2

        val MIGRATIONS: Array<Migration> = arrayOf(Schema1To2Migration)
    }
}
