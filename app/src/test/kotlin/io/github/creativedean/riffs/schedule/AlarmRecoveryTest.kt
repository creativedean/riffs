// SPDX-License-Identifier: AGPL-3.0-or-later

package io.github.creativedean.riffs.schedule

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.google.common.truth.Truth.assertThat
import io.github.creativedean.riffs.DeviceClock
import io.github.creativedean.riffs.IdGenerator
import io.github.creativedean.riffs.database.RiffsDatabase
import io.github.creativedean.riffs.items.Items
import io.github.creativedean.riffs.notification.RecordingNotifier
import io.github.creativedean.riffs.reminders.ReminderEvents
import io.github.creativedean.riffs.reminders.Reminders
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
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
@Config(sdk = [RECOVERY_TEST_SDK])
class AlarmRecoveryTest {
    private var zone = ZoneId.of("Europe/Lisbon")
    private var now = Instant.parse("2026-11-15T09:00:00Z")
    private val clock =
        DeviceClock(
            zones = { zone },
            base =
                object : Clock() {
                    override fun getZone(): ZoneId = ZoneOffset.UTC

                    override fun withZone(zone: ZoneId): Clock = fixed(now, zone)

                    override fun instant(): Instant = now
                },
        )
    private val database =
        Room.inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext(), RiffsDatabase::class.java).build()
    private var created = 0
    private val reminders =
        Reminders(
            database,
            Items(database, clock, IdGenerator { "item-${++created}" }),
            clock,
            IdGenerator { "unused-rule" },
        )
    private val scheduler = InMemoryScheduler()
    private val notifier = RecordingNotifier()
    private val alarms = Alarms(ReminderEvents(database, clock), AlarmPorts(scheduler, notifier))
    private val future = LocalDateTime.parse("2026-11-20T18:30")

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun rebuilding_gives_every_future_reminder_its_alarm_back_without_duplicating_it() =
        runBlocking<Unit> {
            create(future)
            create(future.plusDays(1))

            alarms.rescheduleAll()
            alarms.rescheduleAll()

            assertThat(scheduler.alarms).containsExactly("item-1", future, "item-2", future.plusDays(1))
        }

    @Test
    fun rebuilding_leaves_a_pending_alarm_of_a_reached_date_to_be_delivered() =
        runBlocking<Unit> {
            create(future)
            alarms.rescheduleAll()
            now = Instant.parse("2026-11-20T18:35:00Z")

            alarms.rescheduleAll()

            assertThat(scheduler.alarms).containsExactly("item-1", future)
        }

    @Test
    fun a_reached_date_with_no_alarm_gets_none() =
        runBlocking<Unit> {
            create(LocalDateTime.parse("2026-11-15T08:59"))

            alarms.rescheduleAll()

            assertThat(scheduler.alarms).isEmpty()
        }

    @Test
    fun a_time_zone_change_keeps_the_local_time_and_records_the_new_zone() =
        runBlocking<Unit> {
            create(future)
            val before = reminders.find("item-1")
            zone = ZoneId.of("America/New_York")

            alarms.rescheduleAll()

            val after = reminders.find("item-1")
            assertThat(after?.zoneId).isEqualTo(zone)
            assertThat(after?.effectiveLocal).isEqualTo(future)
            assertThat(after?.updatedAt).isEqualTo(before?.updatedAt)
            assertThat(scheduler.alarms).containsExactly("item-1", future)
        }

    @Test
    fun a_refused_alarm_does_not_stop_the_others_and_is_reported() =
        runBlocking<Unit> {
            create(future)
            create(future)
            scheduler.refusedItems += "item-1"

            val outcome = runCatching { alarms.rescheduleAll() }

            assertThat(outcome.exceptionOrNull()).isInstanceOf(ScheduleFailure::class.java)
            assertThat(scheduler.alarms).containsExactly("item-2", future)
            assertThat(alarms.scheduleFailed("item-1").first()).isTrue()
            assertThat(alarms.scheduleFailed("item-2").first()).isFalse()
        }

    @Test
    fun the_skipped_spring_hour_is_still_ahead_until_the_moment_it_moves_to() =
        runBlocking<Unit> {
            // Lisbon jumps from 01:00 to 02:00 on 2027-03-28, so 01:30 rings at 02:30.
            now = Instant.parse("2027-03-28T01:10:00Z")
            create(LocalDateTime.parse("2027-03-28T01:30"))

            alarms.rescheduleAll()

            assertThat(scheduler.alarms).hasSize(1)
        }

    @Test
    fun the_repeated_autumn_hour_does_not_ring_twice() =
        runBlocking<Unit> {
            // Lisbon repeats 01:00-02:00 on 2026-10-25; this is 01:10 of the second pass.
            now = Instant.parse("2026-10-25T01:10:00Z")
            create(LocalDateTime.parse("2026-10-25T01:30"))

            alarms.rescheduleAll()

            assertThat(scheduler.alarms).isEmpty()
        }

    @Test
    fun the_foreground_rebuilds_once_and_again_only_when_the_permission_changes() =
        runBlocking<Unit> {
            create(future)
            alarms.onForeground()
            assertThat(scheduler.alarms).containsExactly("item-1", future)
            scheduler.alarms.clear()

            alarms.onForeground()
            assertThat(scheduler.alarms).isEmpty()

            notifier.enabled = false
            alarms.onForeground()
            assertThat(scheduler.alarms).containsExactly("item-1", future)
        }

    private suspend fun create(local: LocalDateTime) = reminders.createWithItem(LINK, local, zone)
}

private const val LINK = "https://open.spotify.com/track/1"
private const val RECOVERY_TEST_SDK = 35
