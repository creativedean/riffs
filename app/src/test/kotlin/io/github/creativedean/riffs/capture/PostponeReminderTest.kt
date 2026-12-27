// SPDX-License-Identifier: AGPL-3.0-or-later

package io.github.creativedean.riffs.capture

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.google.common.truth.Truth.assertThat
import io.github.creativedean.riffs.IdGenerator
import io.github.creativedean.riffs.database.RiffsDatabase
import io.github.creativedean.riffs.items.ItemEntity
import io.github.creativedean.riffs.items.ItemStatus
import io.github.creativedean.riffs.items.Items
import io.github.creativedean.riffs.notification.RecordingNotifier
import io.github.creativedean.riffs.reminders.FirstReminderSchedule
import io.github.creativedean.riffs.reminders.ReminderEntity
import io.github.creativedean.riffs.reminders.ReminderEvents
import io.github.creativedean.riffs.reminders.Reminders
import io.github.creativedean.riffs.reminders.ScheduleError
import io.github.creativedean.riffs.schedule.AlarmPorts
import io.github.creativedean.riffs.schedule.Alarms
import io.github.creativedean.riffs.schedule.InMemoryScheduler
import io.github.creativedean.riffs.schedule.RecordingSync
import io.github.creativedean.riffs.schedule.SyncResult
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.time.Clock
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [POSTPONE_TEST_SDK])
class PostponeReminderTest {
    private lateinit var database: RiffsDatabase
    private lateinit var reminders: Reminders
    private lateinit var postponeReminder: PostponeReminder
    private val sync = RecordingSync()
    private val zone = ZoneId.of("Europe/Lisbon")
    private val clock = Clock.fixed(Instant.parse("2026-11-15T09:00:00Z"), zone)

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
        postponeReminder = PostponeReminder(FirstReminderSchedule(clock), reminders, clock, sync)
    }

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun a_future_date_moves_the_effective_occurrence_and_the_alarm_follows(): Unit =
        runBlocking {
            reminders.createWithItem(LINK, LocalDateTime.parse("2026-11-20T09:00"), zone)

            val result = postponeReminder.postpone(ITEM_ID, LocalDate.parse("2026-11-25"), LocalTime.parse("18:30"))

            assertThat(result).isEqualTo(PostponeResult.Postponed(scheduleFailed = false))
            val stored = requireNotNull(reminders.find(ITEM_ID))
            assertThat(stored.effectiveLocal).isEqualTo(LocalDateTime.parse("2026-11-25T18:30"))
            assertThat(stored.isPostponed).isTrue()
            assertThat(stored.zoneId).isEqualTo(zone)
            assertThat(sync.synced).containsExactly(ITEM_ID).inOrder()
        }

    @Test
    fun a_date_in_the_past_is_rejected_and_stores_nothing(): Unit =
        runBlocking {
            reminders.createWithItem(LINK, LocalDateTime.parse("2026-11-20T09:00"), zone)

            val result = postponeReminder.postpone(ITEM_ID, LocalDate.parse("2026-11-14"), LocalTime.parse("18:30"))

            assertThat(result).isEqualTo(PostponeResult.Rejected(ScheduleError.PastDate))
            val stored = requireNotNull(reminders.find(ITEM_ID))
            assertThat(stored.effectiveLocal).isEqualTo(LocalDateTime.parse("2026-11-20T09:00"))
            assertThat(stored.isPostponed).isFalse()
            assertThat(sync.synced).isEmpty()
        }

    @Test
    fun a_missing_date_is_rejected_as_a_past_choice_would_be(): Unit =
        runBlocking {
            reminders.createWithItem(LINK, LocalDateTime.parse("2026-11-20T09:00"), zone)

            val result = postponeReminder.postpone(ITEM_ID, null, LocalTime.parse("18:30"))

            assertThat(result).isInstanceOf(PostponeResult.Rejected::class.java)
            assertThat(requireNotNull(reminders.find(ITEM_ID)).isPostponed).isFalse()
        }

    @Test
    fun an_item_that_does_not_exist_is_reported_and_nothing_is_synced(): Unit =
        runBlocking {
            val result = postponeReminder.postpone("missing", LocalDate.parse("2026-11-25"), LocalTime.parse("18:30"))

            assertThat(result).isEqualTo(PostponeResult.NotFound)
            assertThat(sync.synced).isEmpty()
        }

    @Test
    fun a_refused_alarm_keeps_the_postponement_and_says_so(): Unit =
        runBlocking {
            reminders.createWithItem(LINK, LocalDateTime.parse("2026-11-20T09:00"), zone)
            sync.result = SyncResult.Failed

            val result = postponeReminder.postpone(ITEM_ID, LocalDate.parse("2026-11-25"), LocalTime.parse("18:30"))

            assertThat(result).isEqualTo(PostponeResult.Postponed(scheduleFailed = true))
            assertThat(requireNotNull(reminders.find(ITEM_ID)).isPostponed).isTrue()
        }

    @Test
    fun a_completed_item_has_no_occurrence_to_move(): Unit =
        runBlocking {
            val now = clock.instant()
            database.itemDao().insert(ItemEntity(ITEM_ID, LINK, ItemStatus.COMPLETED, now, now))
            database.reminderDao().insert(ReminderEntity(ITEM_ID, null, null, zone, false, now, now, now))

            val result = postponeReminder.postpone(ITEM_ID, LocalDate.parse("2026-11-25"), LocalTime.parse("18:30"))

            assertThat(result).isEqualTo(PostponeResult.NotFound)
            assertThat(requireNotNull(reminders.find(ITEM_ID)).effectiveLocal).isNull()
            assertThat(sync.synced).isEmpty()
        }

    @Test
    fun the_moment_is_read_in_the_device_zone_and_stored_with_it(): Unit =
        runBlocking {
            reminders.createWithItem(LINK, LocalDateTime.parse("2026-11-20T09:00"), ZoneId.of("Asia/Tokyo"))

            postponeReminder.postpone(ITEM_ID, LocalDate.parse("2026-11-25"), LocalTime.parse("18:30"))

            assertThat(requireNotNull(reminders.find(ITEM_ID)).zoneId).isEqualTo(zone)
        }

    @Test
    fun the_alarm_moves_to_the_new_date_and_there_is_still_only_one(): Unit =
        runBlocking {
            val scheduler = InMemoryScheduler()
            val alarms = Alarms(ReminderEvents(database, clock), AlarmPorts(scheduler, RecordingNotifier()))
            val real = PostponeReminder(FirstReminderSchedule(clock), reminders, clock, alarms)
            reminders.createWithItem(LINK, LocalDateTime.parse("2026-11-20T09:00"), zone)
            alarms.sync(ITEM_ID)

            real.postpone(ITEM_ID, LocalDate.parse("2026-11-25"), LocalTime.parse("18:30"))

            assertThat(scheduler.alarms).containsExactly(ITEM_ID, LocalDateTime.parse("2026-11-25T18:30")).inOrder()
        }

    @Test
    fun the_agenda_shows_the_occurrence_on_the_new_date_and_not_on_the_old_one(): Unit =
        runBlocking {
            reminders.createWithItem(LINK, LocalDateTime.parse("2026-11-20T09:00"), zone)

            postponeReminder.postpone(ITEM_ID, LocalDate.parse("2026-11-25"), LocalTime.parse("18:30"))

            val agenda = reminders.observeAgenda().first()
            assertThat(agenda.map { it.itemId }).containsExactly(ITEM_ID)
            assertThat(agenda.single().effectiveLocal).isEqualTo(LocalDateTime.parse("2026-11-25T18:30"))
            assertThat(agenda.single().isPostponed).isTrue()
        }

    private companion object {
        const val ITEM_ID = "00000000-0000-4000-8000-000000000001"
        const val LINK = "https://open.spotify.com/track/1"
    }
}

private const val POSTPONE_TEST_SDK = 35
