// SPDX-License-Identifier: AGPL-3.0-or-later

package io.github.creativedean.riffs.database

import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.SupportSQLiteOpenHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory

/**
 * The framework's open helper with one change: corruption is reported to [report] and nothing is
 * removed. The default callback deletes the file, which only the user's confirmation may do (FR-BKP-007).
 */
internal fun keepingCorruptFile(report: () -> Unit): SupportSQLiteOpenHelper.Factory =
    SupportSQLiteOpenHelper.Factory { configuration ->
        FrameworkSQLiteOpenHelperFactory().create(
            SupportSQLiteOpenHelper.Configuration(
                configuration.context,
                configuration.name,
                KeepingCallback(configuration.callback, report),
            ),
        )
    }

private class KeepingCallback(
    private val room: SupportSQLiteOpenHelper.Callback,
    private val report: () -> Unit,
) : SupportSQLiteOpenHelper.Callback(room.version) {
    override fun onConfigure(db: SupportSQLiteDatabase) = room.onConfigure(db)

    override fun onCreate(db: SupportSQLiteDatabase) = room.onCreate(db)

    override fun onUpgrade(
        db: SupportSQLiteDatabase,
        oldVersion: Int,
        newVersion: Int,
    ) = room.onUpgrade(db, oldVersion, newVersion)

    override fun onDowngrade(
        db: SupportSQLiteDatabase,
        oldVersion: Int,
        newVersion: Int,
    ) = room.onDowngrade(db, oldVersion, newVersion)

    override fun onOpen(db: SupportSQLiteDatabase) = room.onOpen(db)

    override fun onCorruption(db: SupportSQLiteDatabase) = report()
}
