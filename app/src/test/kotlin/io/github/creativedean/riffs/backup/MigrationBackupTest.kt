// SPDX-License-Identifier: AGPL-3.0-or-later

package io.github.creativedean.riffs.backup

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.google.common.truth.Truth.assertThat
import io.github.creativedean.riffs.IdGenerator
import io.github.creativedean.riffs.database.RiffsDatabase
import io.github.creativedean.riffs.items.Items
import io.github.creativedean.riffs.reminders.Reminders
import io.github.creativedean.riffs.reminders.readRules
import io.github.creativedean.riffs.schedule.ScheduleRebuilder
import kotlinx.coroutines.runBlocking
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File
import java.time.Clock
import java.time.Instant
import java.time.ZoneId

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [MIGRATION_BACKUP_TEST_SDK])
class MigrationBackupTest {
    @get:Rule
    val temporaryFolder = TemporaryFolder()

    private val context: Context = ApplicationProvider.getApplicationContext()
    private val zone = ZoneId.of("Europe/Lisbon")
    private val clock = Clock.fixed(Instant.parse("2026-11-15T10:00:00Z"), zone)
    private val gateway = MemoryGateway()

    @Test
    fun an_old_schema_file_is_exported_and_can_be_restored_with_the_json_import() =
        runBlocking {
            val file = oldDatabase(version = 4)

            val result = backup(file).export(DESTINATION)

            assertThat(result).isEqualTo(ExportResult.Success)
            val document = BackupCodec.decode(String(requireNotNull(gateway.written), Charsets.UTF_8))
            assertThat(document.schemaVersion).isEqualTo(1)
            assertThat(document.exportedAt).isEqualTo("2026-11-15T10:00:00Z")
            assertThat(document.items.single().url).isEqualTo(URL)
            assertThat(document.items.single().title).isNull()
            assertThat(document.reminders.single().effectiveLocal).isEqualTo("2026-11-20T09:00:00")
            assertThat(document.reminders.single().zoneId).isEqualTo("Europe/Lisbon")
            assertThat(document.recurrenceRules.single().frequency).isEqualTo("daily")

            val database = Room.inMemoryDatabaseBuilder(context, RiffsDatabase::class.java).build()
            try {
                val items = Items(database, clock, IdGenerator { ITEM_ID })
                val reminders = Reminders(database, items, clock, IdGenerator { RULE_ID })
                val restore =
                    BackupImport(
                        database,
                        items,
                        reminders,
                        clock,
                        gateway,
                        ScheduleRebuilder {},
                    )
                assertThat(restore.import(DESTINATION)).isEqualTo(ImportResult.Success)
                assertThat(items.readAll().map { it.url }).containsExactly(URL)
                assertThat(
                    reminders
                        .readAll()
                        .single()
                        .effectiveLocal
                        .toString(),
                ).isEqualTo("2026-11-20T09:00")
                assertThat(
                    reminders
                        .readRules()
                        .single()
                        .frequency.stored,
                ).isEqualTo("daily")
            } finally {
                database.close()
            }
        }

    @Test
    fun a_version_2_file_exports_its_item_and_reminder() =
        runBlocking {
            val file = oldDatabase(version = 2)

            val result = backup(file).export(DESTINATION)

            assertThat(result).isEqualTo(ExportResult.Success)
            val document = BackupCodec.decode(String(requireNotNull(gateway.written), Charsets.UTF_8))
            assertThat(document.items.map { it.url }).containsExactly(URL)
            assertThat(document.reminders.single().itemId).isEqualTo(ITEM_ID)
            assertThat(document.reminders.single().ruleId).isNull()
            assertThat(document.recurrenceRules).isEmpty()
        }

    @Test
    fun a_file_that_cannot_be_read_writes_nothing_and_reports_a_failure() =
        runBlocking {
            val file = temporaryFolder.newFile("not-a-database").apply { writeText("not a database") }

            val result = backup(file).export(DESTINATION)

            assertThat(result).isEqualTo(ExportResult.Failure(partialFileMayRemain = false))
            assertThat(gateway.written).isNull()
        }

    @Test
    fun the_suggested_name_uses_the_local_time_of_the_export() {
        val backup = MigrationBackup("/nonexistent", clock, gateway)

        assertThat(backup.suggestedFileName()).isEqualTo("riffs-2026-11-15-1000.json")
    }

    private fun backup(file: File): MigrationBackup =
        MigrationBackup(file.path, clock, gateway, maxDocumentBytes = Backup.MAX_DOCUMENT_BYTES)

    private fun oldDatabase(version: Int): File {
        val file = temporaryFolder.newFile("riffs-old-$version.db")
        SQLiteDatabase.openOrCreateDatabase(file, null).use { db ->
            db.execSQL(
                "CREATE TABLE items (id TEXT NOT NULL PRIMARY KEY, url TEXT NOT NULL, " +
                    "status TEXT NOT NULL, createdAt INTEGER NOT NULL, updatedAt INTEGER NOT NULL)",
            )
            db.execSQL(
                "INSERT INTO items (id, url, status, createdAt, updatedAt) VALUES " +
                    "('$ITEM_ID', '$URL', 'active', 1000, 2000)",
            )
            if (version >= 2) {
                db.execSQL(
                    "CREATE TABLE reminders (itemId TEXT NOT NULL PRIMARY KEY, ruleId TEXT, " +
                        "effectiveLocal TEXT, zoneId TEXT NOT NULL, isPostponed INTEGER NOT NULL, " +
                        "lastCompletedAt INTEGER, createdAt INTEGER NOT NULL, updatedAt INTEGER NOT NULL)",
                )
                db.execSQL(
                    "INSERT INTO reminders (itemId, ruleId, effectiveLocal, zoneId, isPostponed, " +
                        "lastCompletedAt, createdAt, updatedAt) VALUES " +
                        "('$ITEM_ID', ${if (version >= 3) "'$RULE_ID'" else "NULL"}, " +
                        "'2026-11-20T09:00', 'Europe/Lisbon', 0, NULL, 1, 1)",
                )
            }
            if (version >= 3) {
                db.execSQL(
                    "CREATE TABLE recurrence_rules (id TEXT NOT NULL PRIMARY KEY, frequency TEXT NOT NULL, " +
                        "interval INTEGER NOT NULL, anchorLocalDate TEXT NOT NULL, " +
                        "anchorLocalTime TEXT NOT NULL, anchorDayOfMonth INTEGER, " +
                        "advancePolicy TEXT NOT NULL, createdAt INTEGER NOT NULL, updatedAt INTEGER NOT NULL)",
                )
                db.execSQL(
                    "INSERT INTO recurrence_rules (id, frequency, interval, anchorLocalDate, " +
                        "anchorLocalTime, anchorDayOfMonth, advancePolicy, createdAt, updatedAt) VALUES " +
                        "('$RULE_ID', 'daily', 1, '2026-11-20', '09:00:00', NULL, 'fixed', 1, 1)",
                )
            }
            db.version = version
        }
        return file
    }

    private companion object {
        const val URL = "https://example.com/a"
        const val ITEM_ID = "00000000-0000-4000-8000-000000000001"
        const val RULE_ID = "00000000-0000-4000-8000-000000000002"
        val DESTINATION = FileLocation("memory://backup.json")
    }
}

private class MemoryGateway : FileGateway {
    var written: ByteArray? = null
        private set

    override fun read(
        source: FileLocation,
        limit: Int,
    ): ReadOutcome = written?.let { ReadOutcome.Content(it) } ?: ReadOutcome.Failed

    override fun write(
        destination: FileLocation,
        bytes: ByteArray,
    ): WriteOutcome {
        written = bytes
        return WriteOutcome.Written
    }

    override fun delete(destination: FileLocation): Boolean = true
}

private const val MIGRATION_BACKUP_TEST_SDK = 35
