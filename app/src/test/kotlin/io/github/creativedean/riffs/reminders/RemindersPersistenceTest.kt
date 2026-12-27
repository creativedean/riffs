// SPDX-License-Identifier: AGPL-3.0-or-later

package io.github.creativedean.riffs.reminders

import android.database.sqlite.SQLiteException
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.google.common.truth.Truth.assertThat
import io.github.creativedean.riffs.IdGenerator
import io.github.creativedean.riffs.database.RiffsDatabase
import io.github.creativedean.riffs.database.StorageFailure
import io.github.creativedean.riffs.items.ItemStatus
import io.github.creativedean.riffs.items.Items
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertThrows
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.time.Clock
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.ZoneOffset

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [PERSISTENCE_TEST_SDK])
class RemindersPersistenceTest {
    private lateinit var database: RiffsDatabase
    private lateinit var reminders: Reminders
    private val clock = Clock.fixed(Instant.parse("2026-11-15T09:00:00Z"), ZoneOffset.UTC)

    @Before
    fun setUp() {
        database =
            Room
                .inMemoryDatabaseBuilder(
                    ApplicationProvider.getApplicationContext(),
                    RiffsDatabase::class.java,
                ).build()
        val ids = IdGenerator { ITEM_ID }
        reminders = Reminders(database, Items(database, clock, ids), clock, IdGenerator { "unused-rule" })
    }

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun create_with_item_writes_the_item_and_the_reminder_together() =
        runBlocking {
            val itemId = reminders.createWithItem(URL, FIRST_LOCAL, ZONE_ID)

            val item = requireNotNull(database.itemDao().find(itemId))
            val reminder = requireNotNull(reminders.find(itemId))
            assertThat(item.url).isEqualTo(URL)
            assertThat(item.status).isEqualTo(ItemStatus.ACTIVE)
            assertThat(reminder.itemId).isEqualTo(itemId)
            assertThat(reminder.ruleId).isNull()
            assertThat(reminder.effectiveLocal).isEqualTo(FIRST_LOCAL)
            assertThat(reminder.zoneId).isEqualTo(ZONE_ID)
            assertThat(reminder.isPostponed).isFalse()
            assertThat(reminder.lastCompletedAt).isNull()
            assertThat(reminder.createdAt).isEqualTo(clock.instant())
            assertThat(reminder.updatedAt).isEqualTo(clock.instant())
        }

    @Test
    fun a_reminder_that_cannot_be_written_rolls_the_item_back() =
        runBlocking {
            database.openHelper.writableDatabase.execSQL(
                "CREATE TRIGGER reject_reminder BEFORE INSERT ON reminders " +
                    "BEGIN SELECT RAISE(ABORT, 'rejected'); END",
            )

            assertThrows(StorageFailure::class.java) {
                runBlocking { reminders.createWithItem(URL, FIRST_LOCAL, ZONE_ID) }
            }
            assertThat(database.itemDao().find(ITEM_ID)).isNull()
        }

    @Test
    fun a_second_reminder_for_the_same_item_is_rejected() =
        runBlocking {
            val itemId = reminders.createWithItem(URL, FIRST_LOCAL, ZONE_ID)
            val reminder = requireNotNull(reminders.find(itemId))

            assertThrows(SQLiteException::class.java) {
                runBlocking { database.reminderDao().insert(reminder) }
            }
            Unit
        }

    @Test
    fun deleting_an_item_cascades_to_its_reminder() =
        runBlocking {
            val itemId = reminders.createWithItem(URL, FIRST_LOCAL, ZONE_ID)

            assertThat(reminders.delete(itemId)).isTrue()
            assertThat(database.itemDao().find(itemId)).isNull()
            assertThat(reminders.find(itemId)).isNull()
        }

    @Test
    fun completed_reminders_are_observed_after_scheduled_ones() =
        runBlocking {
            val generated =
                ArrayDeque(
                    listOf(
                        "00000000-0000-4000-8000-000000000001",
                        "00000000-0000-4000-8000-000000000002",
                    ),
                )
            val sequentialIds = IdGenerator { generated.removeFirst() }
            val sequential =
                Reminders(database, Items(database, clock, sequentialIds), clock, IdGenerator { "unused-rule" })
            val later = sequential.createWithItem(URL, LocalDateTime.parse("2026-11-20T09:00"), ZONE_ID)
            val completed = sequential.createWithItem(URL, LocalDateTime.parse("2026-11-18T09:00"), ZONE_ID)
            val entry = requireNotNull(sequential.find(completed))
            database.reminderDao().update(
                entry.copy(effectiveLocal = null, lastCompletedAt = clock.instant(), updatedAt = clock.instant()),
            )

            assertThat(sequential.observeAll().first().map { it.itemId }).containsExactly(later, completed).inOrder()
        }

    private companion object {
        const val ITEM_ID = "00000000-0000-4000-8000-000000000001"
        const val URL = "https://example.com/a"
        val FIRST_LOCAL: LocalDateTime = LocalDateTime.parse("2026-11-20T09:00")
        val ZONE_ID: ZoneId = ZoneId.of("Europe/Lisbon")
    }
}

private const val PERSISTENCE_TEST_SDK = 35
