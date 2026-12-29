// SPDX-License-Identifier: AGPL-3.0-or-later

package io.github.creativedean.riffs.backup

import android.database.Cursor
import android.database.sqlite.SQLiteDatabase
import java.io.File
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime

/**
 * Reads a database that has not been migrated yet through plain SQLite, without opening it through
 * Room: Room would run the migration (or refuse the old schema) before the backup could be taken.
 * Only the tables and columns that exist at the file's version are read; a missing table is empty
 * and a missing optional column is null, so older files (version 2 and 3) export as well.
 */
internal class AndroidOldSchemaReader : OldSchemaReader {
    override fun read(
        path: String,
        now: Instant,
    ): BackupDocument? =
        when {
            !File(path).exists() -> {
                document(now, emptyList(), emptyList(), emptyList())
            }

            else -> {
                open(path)?.use { db ->
                    document(now, db.items(), db.reminders(), db.recurrenceRules())
                }
            }
        }

    private fun open(path: String): SQLiteDatabase? =
        try {
            SQLiteDatabase.openDatabase(path, null, SQLiteDatabase.OPEN_READONLY)
        } catch (_: Exception) {
            null
        }

    private fun document(
        now: Instant,
        items: List<BackupItem>,
        reminders: List<BackupReminder>,
        rules: List<BackupRecurrenceRule>,
    ): BackupDocument =
        BackupDocument(
            schemaVersion = BackupCodec.SCHEMA_VERSION,
            exportedAt = BackupCodec.instant(now),
            items = items,
            reminders = reminders,
            recurrenceRules = rules,
            preferences = defaultPreferences(now),
        )

    private fun SQLiteDatabase.items(): List<BackupItem> {
        val columns = table("items") ?: return emptyList()
        val sql =
            "SELECT ${columns.expr("id")} AS id, ${columns.expr("url")} AS url, " +
                "${columns.expr("title")} AS title, ${columns.expr("contentType")} AS contentType, " +
                "${columns.expr("notes")} AS notes, ${columns.expr("status")} AS status, " +
                "${columns.expr("createdAt")} AS createdAt, ${columns.expr("updatedAt")} AS updatedAt " +
                "FROM items ORDER BY id"
        return rawQuery(sql, null).use { cursor ->
            buildList {
                while (cursor.moveToNext()) {
                    val row = Row(cursor)
                    add(
                        BackupItem(
                            id = row.string("id"),
                            url = row.string("url"),
                            title = row.nullableString("title"),
                            contentType = row.nullableString("contentType"),
                            notes = row.nullableString("notes"),
                            status = row.string("status"),
                            createdAt = BackupCodec.instant(Instant.ofEpochMilli(row.long("createdAt"))),
                            updatedAt = BackupCodec.instant(Instant.ofEpochMilli(row.long("updatedAt"))),
                        ),
                    )
                }
            }
        }
    }

    private fun SQLiteDatabase.reminders(): List<BackupReminder> {
        val columns = table("reminders") ?: return emptyList()
        val sql =
            "SELECT ${columns.expr("itemId")} AS itemId, ${columns.expr("ruleId")} AS ruleId, " +
                "${columns.expr("effectiveLocal")} AS effectiveLocal, ${columns.expr("zoneId")} AS zoneId, " +
                "${columns.expr("isPostponed")} AS isPostponed, " +
                "${columns.expr("lastCompletedAt")} AS lastCompletedAt, " +
                "${columns.expr("createdAt")} AS createdAt, ${columns.expr("updatedAt")} AS updatedAt " +
                "FROM reminders ORDER BY itemId"
        return rawQuery(sql, null).use { cursor ->
            buildList {
                while (cursor.moveToNext()) {
                    val row = Row(cursor)
                    add(
                        BackupReminder(
                            itemId = row.string("itemId"),
                            ruleId = row.nullableString("ruleId"),
                            effectiveLocal =
                                row.nullableString("effectiveLocal")?.let {
                                    BackupCodec.localDateTime(LocalDateTime.parse(it))
                                },
                            zoneId = row.string("zoneId"),
                            isPostponed = row.int("isPostponed") != 0,
                            lastCompletedAt =
                                row.nullableLong("lastCompletedAt")?.let {
                                    BackupCodec.instant(Instant.ofEpochMilli(it))
                                },
                            createdAt = BackupCodec.instant(Instant.ofEpochMilli(row.long("createdAt"))),
                            updatedAt = BackupCodec.instant(Instant.ofEpochMilli(row.long("updatedAt"))),
                        ),
                    )
                }
            }
        }
    }

    private fun SQLiteDatabase.recurrenceRules(): List<BackupRecurrenceRule> {
        val columns = table("recurrence_rules") ?: return emptyList()
        val sql =
            "SELECT ${columns.expr("id")} AS id, ${columns.expr("frequency")} AS frequency, " +
                "${columns.expr("interval")} AS interval, " +
                "${columns.expr("anchorLocalDate")} AS anchorLocalDate, " +
                "${columns.expr("anchorLocalTime")} AS anchorLocalTime, " +
                "${columns.expr("anchorDayOfMonth")} AS anchorDayOfMonth, " +
                "${columns.expr("advancePolicy")} AS advancePolicy, " +
                "${columns.expr("createdAt")} AS createdAt, ${columns.expr("updatedAt")} AS updatedAt " +
                "FROM recurrence_rules ORDER BY id"
        return rawQuery(sql, null).use { cursor ->
            buildList {
                while (cursor.moveToNext()) {
                    val row = Row(cursor)
                    add(
                        BackupRecurrenceRule(
                            id = row.string("id"),
                            frequency = row.string("frequency"),
                            interval = row.int("interval"),
                            anchorLocalDate = BackupCodec.localDate(LocalDate.parse(row.string("anchorLocalDate"))),
                            anchorLocalTime = BackupCodec.localTime(LocalTime.parse(row.string("anchorLocalTime"))),
                            anchorDayOfMonth = row.nullableInt("anchorDayOfMonth"),
                            advancePolicy = row.string("advancePolicy"),
                            createdAt = BackupCodec.instant(Instant.ofEpochMilli(row.long("createdAt"))),
                            updatedAt = BackupCodec.instant(Instant.ofEpochMilli(row.long("updatedAt"))),
                        ),
                    )
                }
            }
        }
    }

    private fun SQLiteDatabase.table(name: String): Set<String>? {
        val exists =
            rawQuery(
                "SELECT 1 FROM sqlite_master WHERE type = 'table' AND name = ?",
                arrayOf(name),
            ).use { it.moveToFirst() }
        if (!exists) return null
        return rawQuery("PRAGMA table_info(`$name`)", null).use { cursor ->
            buildSet {
                while (cursor.moveToNext()) add(cursor.getString(1))
            }
        }
    }

    private fun Set<String>.expr(column: String): String = if (column in this) "`$column`" else "NULL"

    private class Row(
        private val cursor: Cursor,
    ) {
        fun string(name: String): String = cursor.getString(index(name))

        fun nullableString(name: String): String? = if (cursor.isNull(index(name))) null else string(name)

        fun int(name: String): Int = cursor.getInt(index(name))

        fun nullableInt(name: String): Int? = if (cursor.isNull(index(name))) null else int(name)

        fun long(name: String): Long = cursor.getLong(index(name))

        fun nullableLong(name: String): Long? = if (cursor.isNull(index(name))) null else long(name)

        private fun index(name: String): Int = cursor.getColumnIndexOrThrow(name)
    }
}
