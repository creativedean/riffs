// SPDX-License-Identifier: AGPL-3.0-or-later

package io.github.creativedean.riffs.database

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

/**
 * Adds the `reminders` table to version 1. The item stays untouched and the cascade keeps a
 * deleted item from leaving an orphan reminder behind (docs/data-model.md §2).
 */
internal object Schema1To2Migration : Migration(1, 2) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS `reminders` (
                `itemId` TEXT NOT NULL,
                `ruleId` TEXT,
                `effectiveLocal` TEXT,
                `zoneId` TEXT NOT NULL,
                `isPostponed` INTEGER NOT NULL,
                `lastCompletedAt` INTEGER,
                `createdAt` INTEGER NOT NULL,
                `updatedAt` INTEGER NOT NULL,
                PRIMARY KEY(`itemId`),
                FOREIGN KEY(`itemId`) REFERENCES `items`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE
            )
            """.trimIndent(),
        )
    }
}
