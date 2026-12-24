// SPDX-License-Identifier: AGPL-3.0-or-later

package io.github.creativedean.riffs.database

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

/**
 * Adds the `recurrence_rules` table to version 2. Existing items and reminders stay untouched,
 * with their `ruleId` still null until a rule is saved (docs/data-model.md §5).
 */
private const val FROM_VERSION = 2
private const val TO_VERSION = 3

internal object Schema2To3Migration : Migration(FROM_VERSION, TO_VERSION) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS `recurrence_rules` (
                `id` TEXT NOT NULL,
                `frequency` TEXT NOT NULL,
                `interval` INTEGER NOT NULL,
                `anchorLocalDate` TEXT NOT NULL,
                `anchorLocalTime` TEXT NOT NULL,
                `anchorDayOfMonth` INTEGER,
                `advancePolicy` TEXT NOT NULL,
                `createdAt` INTEGER NOT NULL,
                `updatedAt` INTEGER NOT NULL,
                PRIMARY KEY(`id`)
            )
            """.trimIndent(),
        )
    }
}
