// SPDX-License-Identifier: AGPL-3.0-or-later

package io.github.creativedean.riffs.database

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

/** Adds the empty `preferences` table to version 3; no existing row changes (docs/data-model.md §5). */
private const val FROM_VERSION = 3
private const val TO_VERSION = 4

internal object Schema3To4Migration : Migration(FROM_VERSION, TO_VERSION) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS `preferences` (
                `id` INTEGER NOT NULL,
                `notificationsRequested` INTEGER NOT NULL,
                `lastBackupAt` INTEGER,
                PRIMARY KEY(`id`)
            )
            """.trimIndent(),
        )
    }
}
