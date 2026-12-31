// SPDX-License-Identifier: AGPL-3.0-or-later

package io.github.creativedean.riffs.database

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteOpenHelper
import io.github.creativedean.riffs.items.ItemDao
import io.github.creativedean.riffs.items.ItemEntity
import io.github.creativedean.riffs.items.ItemTypeConverters
import io.github.creativedean.riffs.preferences.PreferencesDao
import io.github.creativedean.riffs.preferences.PreferencesEntity
import io.github.creativedean.riffs.reminders.RecurrenceRuleDao
import io.github.creativedean.riffs.reminders.RecurrenceRuleEntity
import io.github.creativedean.riffs.reminders.RecurrenceRuleTypeConverters
import io.github.creativedean.riffs.reminders.ReminderDao
import io.github.creativedean.riffs.reminders.ReminderEntity
import io.github.creativedean.riffs.reminders.ReminderTypeConverters
import kotlinx.coroutines.flow.MutableStateFlow

/**
 * The single Room database. The schema is exported to `app/schemas/` and reviewed like code.
 *
 * Every version bump ships a numbered `Schema<from>To<to>Migration` and a migration test.
 * `fallbackToDestructiveMigration` is forbidden (docs/data-model.md §5); detekt fails the build on it.
 */
@Database(
    entities = [
        ItemEntity::class,
        ReminderEntity::class,
        RecurrenceRuleEntity::class,
        PreferencesEntity::class,
    ],
    version = RiffsDatabase.VERSION,
    exportSchema = true,
)
@TypeConverters(ItemTypeConverters::class, ReminderTypeConverters::class, RecurrenceRuleTypeConverters::class)
internal abstract class RiffsDatabase : RoomDatabase() {
    /** Set when SQLite reports the file as corrupt or not a database; [LocalData] reads it. */
    val damaged = MutableStateFlow(false)

    /**
     * Set while a pending destructive migration waits for the backup and the user's confirmation.
     * Nothing may open or write the file meanwhile, so the alarm paths leave it alone too.
     */
    val awaitingMigration = MutableStateFlow(false)

    abstract fun itemDao(): ItemDao

    abstract fun reminderDao(): ReminderDao

    abstract fun recurrenceRuleDao(): RecurrenceRuleDao

    abstract fun preferencesDao(): PreferencesDao

    companion object {
        const val VERSION = 5

        /** The one database file of the application, in its private storage. */
        const val FILE_NAME = "riffs.db"

        val MIGRATIONS: Array<Migration> =
            arrayOf(Schema1To2Migration, Schema2To3Migration, Schema3To4Migration, Schema4To5Migration)

        /**
         * Migrations that do not preserve every stored row. They are registered only when the user
         * has exported a backup and confirmed the change (docs/data-model.md §5); until then the
         * startup gate keeps the file on its old schema.
         */
        val DESTRUCTIVE_MIGRATIONS: Array<Migration> = emptyArray()

        /** Whether opening the file would need one of [DESTRUCTIVE_MIGRATIONS] before it is usable. */
        fun hasPendingDestructiveMigration(context: Context): Boolean {
            val file = context.getDatabasePath(FILE_NAME)
            val version =
                if (DESTRUCTIVE_MIGRATIONS.isEmpty() || !file.exists()) {
                    0
                } else {
                    try {
                        SQLiteDatabase
                            .openDatabase(file.path, null, SQLiteDatabase.OPEN_READWRITE)
                            .use { it.version }
                    } catch (_: Exception) {
                        // Let Room classify an unreadable file as temporary or damaged when it opens it.
                        0
                    }
                }
            return pendingDestructiveMigration(version, VERSION, DESTRUCTIVE_MIGRATIONS)
        }

        /**
         * Opens the application database. Room opens the file on the first query, so a file that
         * cannot be read or migrated fails there, never silently as an empty list (docs/ARCHITECTURE.md,
         * Startup and recovery). Every version bump is covered by [MIGRATIONS]; destructive ones run
         * only when [allowDestructive] is true, after the backup and the confirmation.
         *
         * [helpers] is the seam for tests, which cannot fill a disk.
         */
        fun open(
            context: Context,
            allowDestructive: Boolean = false,
            helpers: (report: () -> Unit) -> SupportSQLiteOpenHelper.Factory = ::keepingCorruptFile,
        ): RiffsDatabase {
            var opened: RiffsDatabase? = null
            return Room
                .databaseBuilder(context.applicationContext, RiffsDatabase::class.java, FILE_NAME)
                .openHelperFactory(helpers { opened?.damaged?.value = true })
                .also { builder ->
                    MIGRATIONS.forEach { builder.addMigrations(it) }
                    if (allowDestructive) DESTRUCTIVE_MIGRATIONS.forEach { builder.addMigrations(it) }
                }.build()
                .also { opened = it }
        }
    }
}
