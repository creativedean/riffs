// SPDX-License-Identifier: AGPL-3.0-or-later

package io.github.creativedean.riffs.reminders

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.google.common.truth.Truth.assertThat
import io.github.creativedean.riffs.IdGenerator
import io.github.creativedean.riffs.database.RiffsDatabase
import io.github.creativedean.riffs.items.ItemDraft
import io.github.creativedean.riffs.items.Items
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
@Config(sdk = [ALARM_TEST_SDK])
class ReminderEventsTest {
    private lateinit var database: RiffsDatabase
    private lateinit var reminders: Reminders
    private lateinit var events: ReminderEvents
    private val zone = ZoneId.of("Europe/Lisbon")
    private val clock = Clock.fixed(Instant.parse("2026-11-15T09:00:00Z"), zone)
    private val future = LocalDateTime.parse("2026-11-20T18:30")

    @Before
    fun setUp() {
        database =
            Room
                .inMemoryDatabaseBuilder(
                    ApplicationProvider.getApplicationContext(),
                    RiffsDatabase::class.java,
                ).build()
        reminders =
            Reminders(database, Items(database, clock, IdGenerator { ITEM_ID }), clock, IdGenerator { "unused-rule" })
        events = ReminderEvents(database, clock)
    }

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun the_next_event_of_a_future_reminder_is_its_effective_local_date() =
        runBlocking {
            reminders.createWithItem(LINK, future, zone)

            assertThat(events.nextEvent(ITEM_ID)).isEqualTo(future)
        }

    @Test
    fun a_date_that_has_already_passed_is_never_the_next_event() =
        runBlocking {
            reminders.createWithItem(LINK, LocalDateTime.parse("2026-11-15T09:00"), zone)

            assertThat(events.nextEvent(ITEM_ID)).isNull()
        }

    @Test
    fun a_completed_item_has_no_next_event_even_if_a_date_is_still_stored() =
        runBlocking {
            reminders.createWithItem(LINK, future, zone)
            database.openHelper.writableDatabase.execSQL("UPDATE items SET status = 'completed' WHERE id = '$ITEM_ID'")

            assertThat(events.nextEvent(ITEM_ID)).isNull()
        }

    @Test
    fun nothing_is_written_to_a_database_reported_as_damaged() =
        runBlocking {
            reminders.createWithItem(LINK, LocalDateTime.parse("2026-11-14T09:00"), ZoneId.of("Asia/Tokyo"))
            val stored = database.reminderDao().find(ITEM_ID)
            database.damaged.value = true

            assertThat(events.reinterpretInCurrentZone()).isEmpty()
            assertThat(events.onAlarm(ITEM_ID, LocalDateTime.parse("2026-11-14T09:00"))).isNull()

            assertThat(database.reminderDao().find(ITEM_ID)).isEqualTo(stored)
        }

    @Test
    fun an_unknown_item_has_no_next_event() =
        runBlocking {
            assertThat(events.nextEvent("missing")).isNull()
        }

    @Test
    fun an_alarm_for_the_current_effective_date_returns_the_entry_to_present() =
        runBlocking {
            reminders.createWithItem(LINK, future, zone)

            val entry = events.onAlarm(ITEM_ID, future)

            assertThat(entry?.itemId).isEqualTo(ITEM_ID)
            assertThat(entry?.url).isEqualTo(LINK)
            assertThat(entry?.effectiveLocal).isEqualTo(future)
        }

    @Test
    fun an_alarm_for_an_old_date_presents_nothing() =
        runBlocking {
            reminders.createWithItem(LINK, future, zone)
            reminders.edit(ITEM_ID, ItemDraft(LINK), future.plusDays(1), zone, rule = null)

            assertThat(events.onAlarm(ITEM_ID, future)).isNull()
        }

    @Test
    fun an_alarm_for_a_deleted_item_presents_nothing() =
        runBlocking {
            reminders.createWithItem(LINK, future, zone)
            reminders.delete(ITEM_ID)

            assertThat(events.onAlarm(ITEM_ID, future)).isNull()
        }
}

private const val ITEM_ID = "item-1"
private const val LINK = "https://open.spotify.com/track/1"
private const val ALARM_TEST_SDK = 35
