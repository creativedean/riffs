// SPDX-License-Identifier: AGPL-3.0-or-later

package io.github.creativedean.riffs.database

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

/** Adds the optional item columns to version 4; existing rows keep them null (docs/data-model.md §5). */
private const val FROM_VERSION = 4
private const val TO_VERSION = 5

internal object Schema4To5Migration : Migration(FROM_VERSION, TO_VERSION) {
    override fun migrate(db: SupportSQLiteDatabase) {
        listOf("title", "contentType", "notes").forEach {
            db.execSQL("ALTER TABLE `items` ADD COLUMN `$it` TEXT")
        }
    }
}
