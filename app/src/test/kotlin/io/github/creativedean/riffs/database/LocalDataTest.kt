// SPDX-License-Identifier: AGPL-3.0-or-later

package io.github.creativedean.riffs.database

import android.content.Context
import android.content.ContextWrapper
import android.database.SQLException
import android.database.sqlite.SQLiteAccessPermException
import android.database.sqlite.SQLiteCantOpenDatabaseException
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteDatabaseLockedException
import android.database.sqlite.SQLiteDiskIOException
import android.database.sqlite.SQLiteFullException
import android.database.sqlite.SQLiteOutOfMemoryException
import android.database.sqlite.SQLiteReadOnlyDatabaseException
import android.database.sqlite.SQLiteTableLockedException
import androidx.test.core.app.ApplicationProvider
import com.google.common.truth.Truth.assertThat
import io.github.creativedean.riffs.items.ItemEntity
import io.github.creativedean.riffs.items.ItemStatus
import io.github.creativedean.riffs.preferences.Preferences
import io.github.creativedean.riffs.preferences.PreferencesEntity
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertThrows
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File
import java.time.Instant

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [LOCAL_DATA_TEST_SDK])
class LocalDataTest {
    private val context: Context = ApplicationProvider.getApplicationContext()
    private val file: File = context.getDatabasePath(RiffsDatabase.FILE_NAME)
    private val failures = OpenFailures()
    private val data = LocalData(context, openDatabase = failures::database)

    @After
    fun tearDown() {
        data.database.close()
    }

    @Test
    fun a_file_that_is_not_a_database_does_not_open_and_is_kept_byte_for_byte() {
        writeGarbage()

        val opened = runBlocking { data.open() }

        assertThat(opened).isEqualTo(OpenResult.DAMAGED)
        assertThat(file.readBytes()).isEqualTo(GARBAGE)
    }

    @Test
    fun a_file_that_cannot_be_migrated_does_not_open_and_retry_reads_the_same_file() {
        createFileWithOneItem()
        setVersion(UNKNOWN_VERSION)

        assertThat(runBlocking { data.open() }).isEqualTo(OpenResult.DAMAGED)
        assertThat(runBlocking { data.reopen() }).isEqualTo(OpenResult.DAMAGED)

        setVersion(RiffsDatabase.VERSION)
        assertThat(runBlocking { data.reopen() }).isEqualTo(OpenResult.READABLE)
        assertThat(savedUrls()).containsExactly(URL)
    }

    @Test
    fun retry_leaves_a_database_that_can_be_read_in_place() {
        createFileWithOneItem()
        val instance = data.database

        assertThat(runBlocking { data.reopen() }).isEqualTo(OpenResult.READABLE)

        assertThat(data.database).isSameInstanceAs(instance)
    }

    @Test
    fun a_query_that_finds_a_corrupt_page_reports_the_damage_and_keeps_the_file() {
        createFileWithOneItem()
        corruptTheItemsPage()

        assertThrows(SQLException::class.java) { savedUrls() }

        assertThat(data.database.damaged.value).isTrue()
        assertThat(file.exists()).isTrue()
    }

    @Test
    fun deleting_the_local_data_also_deletes_the_preferences() =
        runBlocking {
            Preferences(data.database).update {
                it.copy(notificationsRequested = true, lastBackupAt = Instant.parse("2026-11-15T12:00:00Z"))
            }
            data.database.close()
            setVersion(UNKNOWN_VERSION)

            assertThat(data.delete()).isTrue()

            assertThat(Preferences(data.database).observe().first()).isEqualTo(PreferencesEntity())
        }

    @Test
    fun an_ordinary_query_error_is_not_damage() {
        runBlocking { data.open() }

        assertThrows(
            SQLException::class.java,
        ) {
            data.database.openHelper.writableDatabase
                .execSQL("SELECT * FROM nothing")
        }

        assertThat(data.database.damaged.value).isFalse()
    }

    @Test
    fun delete_removes_the_unreadable_file_and_an_empty_database_opens_in_its_place() {
        writeGarbage()
        runBlocking { data.open() }

        val deleted = runBlocking { data.delete() }

        assertThat(deleted).isTrue()
        assertThat(data.database.damaged.value).isFalse()
        assertThat(runBlocking { data.open() }).isEqualTo(OpenResult.READABLE)
        assertThat(savedUrls()).isEmpty()
    }

    @Test
    fun delete_removes_a_file_whose_damage_only_a_query_found() {
        createFileWithOneItem()
        corruptTheItemsPage()
        assertThrows(SQLException::class.java) { savedUrls() }

        val deleted = runBlocking { data.delete() }

        assertThat(deleted).isTrue()
        assertThat(savedUrls()).isEmpty()
    }

    @Test
    fun delete_keeps_data_that_can_be_read() {
        createFileWithOneItem()

        val deleted = runBlocking { data.delete() }

        assertThat(deleted).isFalse()
        assertThat(savedUrls()).containsExactly(URL)
    }

    @Test
    fun a_temporary_failure_is_not_damage_and_the_data_cannot_be_deleted() {
        createFileWithOneItem()
        val temporary =
            listOf(
                SQLiteFullException(),
                SQLiteDiskIOException(),
                SQLiteCantOpenDatabaseException(),
                SQLiteDatabaseLockedException(),
                SQLiteTableLockedException(),
                SQLiteOutOfMemoryException(),
                SQLiteReadOnlyDatabaseException(),
                SQLiteAccessPermException(),
            )

        temporary.forEach { failure ->
            failures.current = failure

            assertThat(runBlocking { data.open() }).isEqualTo(OpenResult.UNAVAILABLE)
            assertThat(runBlocking { data.reopen() }).isEqualTo(OpenResult.UNAVAILABLE)
            assertThat(runBlocking { data.delete() }).isFalse()
        }

        failures.current = null
        assertThat(runBlocking { data.reopen() }).isEqualTo(OpenResult.READABLE)
        assertThat(savedUrls()).containsExactly(URL)
    }

    @Test
    fun a_storage_failure_during_a_migration_is_temporary() {
        createFileWithOneItem()
        setVersion(RiffsDatabase.VERSION - 1)
        failures.whileMigrating = SQLiteFullException()

        assertThat(runBlocking { data.open() }).isEqualTo(OpenResult.UNAVAILABLE)
        assertThat(runBlocking { data.delete() }).isFalse()
        assertThat(file.exists()).isTrue()
    }

    @Test
    fun a_temporary_failure_on_a_file_already_reported_corrupt_removes_nothing() {
        writeGarbage()
        runBlocking { data.open() }
        failures.current = SQLiteDiskIOException()

        assertThat(runBlocking { data.delete() }).isFalse()

        assertThat(file.readBytes()).isEqualTo(GARBAGE)
    }

    @Test
    fun a_path_that_cannot_be_opened_is_temporary_and_is_kept() {
        putADirectoryInTheDatabasePath()

        assertThat(runBlocking { data.open() }).isEqualTo(OpenResult.UNAVAILABLE)
        assertThat(runBlocking { data.delete() }).isFalse()
        assertThat(File(file, "kept").exists()).isTrue()
    }

    @Test
    fun a_file_that_cannot_be_removed_is_not_reported_as_deleted() {
        writeGarbage()
        val stuck =
            object : ContextWrapper(context) {
                override fun deleteDatabase(name: String?): Boolean = false
            }
        val stuckData = LocalData(stuck)

        assertThat(runBlocking { stuckData.delete() }).isFalse()
        assertThat(stuckData.deletions).isEqualTo(0)
        stuckData.database.close()
    }

    @Test
    fun a_pending_destructive_migration_blocks_the_open_and_keeps_the_old_schema() {
        createFileWithOneItem()
        val pending = true
        val migration =
            LocalData(
                context,
                openDatabase = { RiffsDatabase.open(it) },
                openMigrating = { RiffsDatabase.open(it) },
                destructivePending = { pending },
            )
        try {
            assertThat(runBlocking { migration.open() }).isEqualTo(OpenResult.MIGRATION_REQUIRED)
            assertThat(runBlocking { migration.reopen() }).isEqualTo(OpenResult.MIGRATION_REQUIRED)
            assertThat(runBlocking { migration.delete() }).isFalse()
            assertThat(fileVersion()).isEqualTo(RiffsDatabase.VERSION)
            assertThat(rawUrls()).containsExactly(URL)
            assertThat(migration.database.awaitingMigration.value).isTrue()
        } finally {
            migration.database.close()
        }
    }

    @Test
    fun a_confirmed_destructive_migration_replaces_the_instance_and_keeps_the_data() {
        createFileWithOneItem()
        var pending = true
        val migration =
            LocalData(
                context,
                openDatabase = { RiffsDatabase.open(it) },
                openMigrating = {
                    pending = false
                    RiffsDatabase.open(it)
                },
                destructivePending = { pending },
            )
        val before = migration.database
        try {
            assertThat(runBlocking { migration.open() }).isEqualTo(OpenResult.MIGRATION_REQUIRED)

            assertThat(runBlocking { migration.migrate() }).isEqualTo(OpenResult.READABLE)

            assertThat(migration.database).isNotSameInstanceAs(before)
            assertThat(migration.database.awaitingMigration.value).isFalse()
            assertThat(
                runBlocking {
                    migration.database
                        .itemDao()
                        .readLinks()
                        .map { it.url }
                },
            ).containsExactly(URL)
        } finally {
            migration.database.close()
        }
    }

    @Test
    fun confirming_a_migration_when_none_is_pending_opens_normally() {
        createFileWithOneItem()
        val migration =
            LocalData(
                context,
                openDatabase = { RiffsDatabase.open(it) },
                destructivePending = { false },
            )
        val before = migration.database
        try {
            assertThat(runBlocking { migration.migrate() }).isEqualTo(OpenResult.READABLE)

            assertThat(migration.database).isSameInstanceAs(before)
            assertThat(
                runBlocking {
                    migration.database
                        .itemDao()
                        .readLinks()
                        .map { it.url }
                },
            ).containsExactly(URL)
        } finally {
            migration.database.close()
        }
    }

    private fun fileVersion(): Int =
        SQLiteDatabase
            .openDatabase(file.path, null, SQLiteDatabase.OPEN_READONLY)
            .use { it.version }

    private fun rawUrls(): List<String> =
        SQLiteDatabase
            .openDatabase(file.path, null, SQLiteDatabase.OPEN_READONLY)
            .use { db ->
                db.rawQuery("SELECT url FROM items ORDER BY id", null).use { cursor ->
                    buildList {
                        while (cursor.moveToNext()) add(cursor.getString(0))
                    }
                }
            }

    private fun putADirectoryInTheDatabasePath() {
        File(file, "kept").apply { requireNotNull(parentFile).mkdirs() }.writeText("kept")
    }

    private fun writeGarbage() {
        requireNotNull(file.parentFile).mkdirs()
        file.writeBytes(GARBAGE)
    }

    private fun createFileWithOneItem() {
        val database = RiffsDatabase.open(context)
        runBlocking {
            database.itemDao().insert(
                ItemEntity(
                    "00000000-0000-4000-8000-000000000001",
                    URL,
                    ItemStatus.ACTIVE,
                    Instant.EPOCH,
                    Instant.EPOCH,
                ),
            )
        }
        database.close()
    }

    private fun setVersion(version: Int) {
        SQLiteDatabase
            .openDatabase(file.path, null, SQLiteDatabase.OPEN_READWRITE)
            .use { it.version = version }
    }

    /** Overwrites the first page of the `items` table and leaves the header and the schema readable. */
    private fun corruptTheItemsPage() {
        val raw =
            SQLiteDatabase
                .openDatabase(file.path, null, SQLiteDatabase.OPEN_READWRITE)
        val (page, size) =
            raw.use {
                it.rawQuery("PRAGMA wal_checkpoint(TRUNCATE)", null).use { cursor -> cursor.moveToFirst() }
                val root = it.rawQuery("SELECT rootpage FROM sqlite_master WHERE name = 'items'", null)
                val pageSize = it.pageSize.toInt()
                root.use { cursor -> cursor.moveToFirst().let { cursor.getInt(0) } to pageSize }
            }
        val bytes = file.readBytes()
        bytes.fill(0x5A, (page - 1) * size, page * size)
        file.writeBytes(bytes)
    }

    private fun savedUrls(): List<String> =
        runBlocking {
            data.database
                .itemDao()
                .readLinks()
                .map { it.url }
        }

    private companion object {
        const val URL = "https://example.com/a"
        const val UNKNOWN_VERSION = 99
        val GARBAGE = ByteArray(8_192) { 0x5A }
    }
}

private const val LOCAL_DATA_TEST_SDK = 35
