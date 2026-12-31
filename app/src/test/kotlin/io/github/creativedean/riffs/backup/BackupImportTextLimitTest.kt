// SPDX-License-Identifier: AGPL-3.0-or-later

package io.github.creativedean.riffs.backup

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.google.common.truth.Truth.assertThat
import io.github.creativedean.riffs.IdGenerator
import io.github.creativedean.riffs.database.RiffsDatabase
import io.github.creativedean.riffs.items.ItemDetails
import io.github.creativedean.riffs.items.Items
import io.github.creativedean.riffs.reminders.Reminders
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.time.Clock
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneId

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [BACKUP_TEST_SDK])
class BackupImportTextLimitTest {
    private lateinit var database: RiffsDatabase
    private lateinit var items: Items
    private lateinit var reminders: Reminders

    @Before
    fun setUp() {
        database =
            Room
                .inMemoryDatabaseBuilder(
                    ApplicationProvider.getApplicationContext(),
                    RiffsDatabase::class.java,
                ).build()
        items = Items(database, CLOCK, IdGenerator { "00000000-0000-4000-8000-000000000001" })
        reminders = Reminders(database, items, CLOCK, IdGenerator { "00000000-0000-4000-8000-000000000002" })
        runBlocking {
            reminders.createWithItem(
                "https://example.com/album",
                LocalDateTime.parse("2026-11-22T09:00"),
                CLOCK.zone,
                details = ItemDetails(title = STORED),
            )
        }
    }

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun a_title_and_notes_at_their_limits_in_code_points_are_accepted() =
        runBlocking {
            val title = NOTE.repeat(200)
            val notes = NOTE.repeat(10_000)

            val result = importWithText(title, notes)

            assertThat(result).isEqualTo(ImportResult.Success)
            assertThat(items.readAll().single().title).isEqualTo(title)
            assertThat(items.readAll().single().notes).isEqualTo(notes)
        }

    @Test
    fun a_title_above_two_hundred_characters_is_rejected_and_leaves_the_data_intact() =
        runBlocking {
            val result = importWithText(title = "a".repeat(201))

            assertThat(result).isEqualTo(ImportResult.Rejected(ImportError.INVALID_DOCUMENT))
            assertThat(items.readAll().single().title).isEqualTo(STORED)
        }

    @Test
    fun notes_above_ten_thousand_characters_are_rejected_and_leave_the_data_intact() =
        runBlocking {
            val result = importWithText(notes = "a".repeat(10_001))

            assertThat(result).isEqualTo(ImportResult.Rejected(ImportError.INVALID_DOCUMENT))
            assertThat(items.readAll().single().title).isEqualTo(STORED)
            assertThat(items.readAll().single().notes).isNull()
        }

    /** Imports the stored data as exported, with the item's name and notes rewritten by hand. */
    private suspend fun importWithText(
        title: String? = null,
        notes: String? = null,
    ): ImportResult {
        val exported = RecordingFileGateway()
        Backup(database, items, reminders, CLOCK, exported).export(LOCATION)
        val document = BackupCodec.decode(requireNotNull(exported.written).decodeToString())
        val edited = document.copy(items = document.items.map { it.copy(title = title, notes = notes) })
        val source = SourceFileGateway(BackupCodec.encode(edited).toByteArray())
        return BackupImport(database, items, reminders, CLOCK, source, RecordingSchedule()).import(LOCATION)
    }

    private companion object {
        const val STORED = "Stored"

        // Outside the basic plane: one code point, two UTF-16 units.
        const val NOTE = "🎵"
        val LOCATION = FileLocation("content://test/backup.json")
        val CLOCK: Clock = Clock.fixed(Instant.parse("2026-11-15T10:00:00Z"), ZoneId.of("Europe/Lisbon"))
    }
}

private const val BACKUP_TEST_SDK = 35
