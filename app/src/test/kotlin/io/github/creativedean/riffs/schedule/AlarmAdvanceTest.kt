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
import io.github.creativedean.riffs.recurrence.Frequency
import io.github.creativedean.riffs.recurrence.RecurrenceRule
import io.github.creativedean.riffs.reminders.ReminderEvents
import io.github.creativedean.riffs.reminders.Reminders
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

/** A recurring reminder moves to the next regular date on its own (docs/data-model.md §4). */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [ADVANCE_TEST_SDK])
class AlarmAdvanceTest {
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
    private var nextId = 0
    private val ids = IdGenerator { "id-${++nextId}" }
    private val reminders = Reminders(database, Items(database, clock, ids), clock, ids)
    private val scheduler = InMemoryScheduler()
    private val notifier = RecordingNotifier()
    private val alarms = Alarms(ReminderEvents(database, clock), AlarmPorts(scheduler, notifier))

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun the_alarm_is_the_earlier_of_the_current_date_and_the_next_regular_one() =
        runBlocking<Unit> {
            val id = create(FIRST, Frequency.WEEKLY)

            postpone(id, "2026-11-25T10:00")
            alarms.sync(id)
            assertThat(scheduler.alarms).containsExactly(id, at(FIRST))

            postpone(id, "2026-11-18T10:00")
            alarms.sync(id)
            assertThat(scheduler.alarms).containsExactly(id, at("2026-11-18T10:00"))
        }

    @Test
    fun each_regular_alarm_moves_the_reminder_presents_it_once_and_places_the_following_one() =
        runBlocking<Unit> {
            val id = create(FIRST, Frequency.WEEKLY)
            now = instant("2026-11-20T18:30:05Z")

            alarms.fire(id, at(FIRST))
            assertThat(scheduler.alarms).containsExactly(id, at("2026-11-27T18:30"))
            now = instant("2026-11-27T18:30:05Z")
            alarms.fire(id, at("2026-11-27T18:30"))

            assertStored(id, "2026-11-27T18:30", postponed = false)
            assertThat(notifier.posted.map { it.effectiveLocal })
                .containsExactly(at(FIRST), at("2026-11-27T18:30"))
                .inOrder()
            assertThat(scheduler.alarms).containsExactly(id, at("2026-12-04T18:30"))
        }

    @Test
    fun a_later_postponement_is_replaced_when_the_regular_date_arrives() =
        runBlocking<Unit> {
            val id = create(FIRST, Frequency.WEEKLY)
            postpone(id, "2026-11-25T10:00")
            now = instant("2026-11-20T18:30:05Z")

            alarms.fire(id, at(FIRST))
            alarms.fire(id, at("2026-11-25T10:00"))

            assertStored(id, FIRST, postponed = false)
            assertThat(notifier.posted.map { it.effectiveLocal }).containsExactly(at(FIRST))
            assertThat(scheduler.alarms).containsExactly(id, at("2026-11-27T18:30"))
        }

    @Test
    fun an_earlier_postponement_is_presented_and_then_the_regular_date_replaces_it() =
        runBlocking<Unit> {
            val id = create(FIRST, Frequency.WEEKLY)
            postpone(id, "2026-11-18T10:00")
            now = instant("2026-11-18T10:00:05Z")

            alarms.fire(id, at("2026-11-18T10:00"))
            assertStored(id, "2026-11-18T10:00", postponed = true)
            assertThat(scheduler.alarms).containsExactly(id, at(FIRST))
            now = instant("2026-11-20T18:30:05Z")
            alarms.fire(id, at(FIRST))

            assertStored(id, FIRST, postponed = false)
            assertThat(notifier.posted.map { it.effectiveLocal })
                .containsExactly(at("2026-11-18T10:00"), at(FIRST))
                .inOrder()
        }

    @Test
    fun a_late_alarm_of_a_postponement_presents_the_regular_date_that_has_arrived() =
        runBlocking<Unit> {
            val id = create(FIRST, Frequency.WEEKLY)
            postpone(id, "2026-11-18T10:00")
            now = instant("2026-11-20T19:00:00Z")

            alarms.fire(id, at("2026-11-18T10:00"))

            assertThat(notifier.posted.map { it.effectiveLocal }).containsExactly(at(FIRST))
            assertThat(scheduler.alarms).containsExactly(id, at("2026-11-27T18:30"))
        }

    @Test
    fun rebuilding_brings_missed_occurrences_up_to_date_without_notifying() =
        runBlocking<Unit> {
            val id = create(FIRST, Frequency.DAILY)
            now = instant("2026-11-23T19:00:00Z")

            alarms.rescheduleAll()
            alarms.rescheduleAll()

            assertStored(id, "2026-11-23T18:30", postponed = false)
            assertThat(reminders.find(id)?.lastCompletedAt).isNull()
            assertThat(notifier.posted).isEmpty()
            assertThat(scheduler.alarms).containsExactly(id, at("2026-11-24T18:30"))
        }

    @Test
    fun rebuilding_replaces_a_postponement_made_before_the_regular_date_arrived() =
        runBlocking<Unit> {
            val id = create(FIRST, Frequency.WEEKLY)
            postpone(id, "2026-11-25T10:00")
            now = instant("2026-11-21T09:00:00Z")

            alarms.rescheduleAll()

            assertStored(id, FIRST, postponed = false)
            assertThat(scheduler.alarms).containsExactly(id, at("2026-11-27T18:30"))
        }

    @Test
    fun rebuilding_keeps_a_postponement_made_after_the_regular_date_arrived() =
        runBlocking<Unit> {
            val id = create(FIRST, Frequency.WEEKLY)
            now = instant("2026-11-21T09:00:00Z")
            postpone(id, "2026-11-25T10:00")

            alarms.rescheduleAll()

            assertStored(id, "2026-11-25T10:00", postponed = true)
            assertThat(scheduler.alarms).containsExactly(id, at("2026-11-25T10:00"))
        }

    @Test
    fun an_occurrence_skipped_in_spring_is_reached_at_the_moment_it_moves_to() =
        runBlocking<Unit> {
            // Lisbon jumps from 01:00 to 02:00 on 2027-03-28.
            now = instant("2027-03-26T12:00:00Z")
            val id = create("2027-03-27T01:30", Frequency.DAILY)
            now = instant("2027-03-28T01:05:00Z")

            alarms.rescheduleAll()

            assertStored(id, "2027-03-28T02:00", postponed = false)
            assertThat(scheduler.alarms).containsExactly(id, at("2027-03-29T01:30"))
        }

    @Test
    fun an_occurrence_repeated_in_autumn_is_reached_only_once() =
        runBlocking<Unit> {
            // Lisbon repeats 01:00-02:00 on 2026-10-25; this is 01:10 of the second pass.
            now = instant("2026-10-23T12:00:00Z")
            val id = create("2026-10-24T01:30", Frequency.DAILY)
            now = instant("2026-10-25T01:10:00Z")

            alarms.rescheduleAll()

            assertStored(id, "2026-10-25T01:30", postponed = false)
            assertThat(scheduler.alarms).containsExactly(id, at("2026-10-26T01:30"))
        }

    @Test
    fun a_time_zone_change_brings_the_date_up_to_date_in_the_new_zone() =
        runBlocking<Unit> {
            val id = create(FIRST, Frequency.DAILY)
            now = instant("2026-11-21T10:00:00Z")
            alarms.rescheduleAll()
            assertStored(id, FIRST, postponed = false)
            zone = ZoneId.of("Pacific/Auckland")

            alarms.rescheduleAll()

            assertStored(id, "2026-11-21T18:30", postponed = false)
            assertThat(scheduler.alarms).containsExactly(id, at("2026-11-22T18:30"))
        }

    private suspend fun create(
        first: String,
        frequency: Frequency,
    ): String {
        val local = at(first)
        val rule = RecurrenceRule(frequency, 1, local.toLocalDate(), local.toLocalTime())
        return reminders.createWithItem(LINK, local, zone, rule)
    }

    private suspend fun postpone(
        id: String,
        until: String,
    ) {
        assertThat(reminders.postpone(id, at(until), zone)).isTrue()
    }

    private suspend fun assertStored(
        id: String,
        local: String,
        postponed: Boolean,
    ) {
        val stored = requireNotNull(reminders.find(id))
        assertThat(stored.effectiveLocal).isEqualTo(at(local))
        assertThat(stored.isPostponed).isEqualTo(postponed)
    }

    private fun at(local: String): LocalDateTime = LocalDateTime.parse(local)

    private fun instant(value: String): Instant = Instant.parse(value)
}

private const val FIRST = "2026-11-20T18:30"
private const val LINK = "https://open.spotify.com/track/1"
private const val ADVANCE_TEST_SDK = 35
