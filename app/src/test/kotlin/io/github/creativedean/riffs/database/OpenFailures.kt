// SPDX-License-Identifier: AGPL-3.0-or-later

package io.github.creativedean.riffs.database

import android.content.Context
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.SupportSQLiteOpenHelper

/** Makes the real database throw, as a full or failing disk does: on every opening or while migrating. */
internal class OpenFailures {
    var current: RuntimeException? = null
    var whileMigrating: RuntimeException? = null

    fun database(context: Context): RiffsDatabase =
        RiffsDatabase.open(context) { report ->
            SupportSQLiteOpenHelper.Factory { configuration ->
                val real =
                    keepingCorruptFile(report).create(
                        SupportSQLiteOpenHelper.Configuration(
                            configuration.context,
                            configuration.name,
                            MigrationFailure(configuration.callback),
                        ),
                    )
                object : SupportSQLiteOpenHelper by real {
                    override val writableDatabase: SupportSQLiteDatabase
                        get() {
                            current?.let { throw it }
                            return real.writableDatabase
                        }
                }
            }
        }

    private inner class MigrationFailure(
        private val room: SupportSQLiteOpenHelper.Callback,
    ) : SupportSQLiteOpenHelper.Callback(room.version) {
        override fun onConfigure(db: SupportSQLiteDatabase) = room.onConfigure(db)

        override fun onCreate(db: SupportSQLiteDatabase) = room.onCreate(db)

        override fun onUpgrade(
            db: SupportSQLiteDatabase,
            oldVersion: Int,
            newVersion: Int,
        ) {
            whileMigrating?.let { throw it }
            room.onUpgrade(db, oldVersion, newVersion)
        }

        override fun onDowngrade(
            db: SupportSQLiteDatabase,
            oldVersion: Int,
            newVersion: Int,
        ) = room.onDowngrade(db, oldVersion, newVersion)

        override fun onOpen(db: SupportSQLiteDatabase) = room.onOpen(db)
    }
}
