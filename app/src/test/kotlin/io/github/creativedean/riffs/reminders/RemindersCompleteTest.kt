// SPDX-License-Identifier: AGPL-3.0-or-later

package io.github.creativedean.riffs.reminders

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.google.common.truth.Truth.assertThat
import io.github.creativedean.riffs.IdGenerator
import io.github.creativedean.riffs.database.RiffsDatabase
import io.github.creativedean.riffs.database.StorageFailure
import io.github.creativedean.riffs.items.ItemStatus
import io.github.creativedean.riffs.items.Items
import io.github.creativedean.riffs.recurrence.Frequency
import io.github.creativedean.riffs.recurrence.RecurrenceRule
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
@Config(sdk = [COMPLETE_TEST_SDK])
class RemindersCompleteTest {
    private lateinit var database: RiffsDatabase
    private lateinit var reminders: Reminders
    private var now = Instant.parse("2026-11-15T12:00:00Z")
    private var zone: ZoneId = ZoneId.of("Europe/Lisbon")
    private val clock =
        object : Clock() {
            override fun getZone(): ZoneId = this@RemindersCompleteTest.zone

            override fun withZone(zone: ZoneId): Clock = this

            override fun instant(): Instant = now
        }
    private var nextId = 0

    @Before
    fun setUp() {
        database =
            Room
                .inMemoryDatabaseBuilder(
                    ApplicationProvider.getApplicationContext(),
                    RiffsDatabase::class.java,
                ).build()
        val ids = IdGenerator { "id-${++nextId}" }
        reminders = Reminders(database, Items(database, clock, ids), clock, ids)
    }

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun completing_a_one_off_reminder_closes_the_item_and_leaves_no_next_date(): Unit =
        runBlocking {
            val id = create("2026-11-10T09:00")

            assertThat(reminders.complete(id)).isTrue()

            val stored = stored(id)
            assertThat(stored.effectiveLocal).isNull()
            assertThat(stored.lastCompletedAt).isEqualTo(now)
            assertThat(stored.updatedAt).isEqualTo(now)
            assertThat(stored.isPostponed).isFalse()
            val item = requireNotNull(database.itemDao().find(id))
            assertThat(item.status).isEqualTo(ItemStatus.COMPLETED)
            assertThat(item.updatedAt).isEqualTo(now)
        }

    @Test
    fun a_completed_one_off_item_moves_to_the_end_of_the_list(): Unit =
        runBlocking {
            val first = create("2026-11-16T09:00")
            val second = create("2026-12-20T09:00")

            reminders.complete(first)

            val sections = reminders.observeAgenda().first().toAgendaSections(now)
            assertThat(sections.last().group).isEqualTo(AgendaGroup.COMPLETED)
            assertThat(sections.flatMap { it.entries }.map { it.itemId }).containsExactly(second, first).inOrder()
        }

    @Test
    fun an_overdue_daily_reminder_moves_to_the_first_regular_occurrence_after_now(): Unit =
        runBlocking {
            val id = create("2026-11-10T09:00", daily("2026-11-10T09:00"))
            val before = stored(id)

            assertThat(reminders.complete(id)).isTrue()

            val after = stored(id)
            assertThat(after.effectiveLocal).isEqualTo(LocalDateTime.parse("2026-11-16T09:00"))
            assertThat(after.lastCompletedAt).isEqualTo(now)
            assertThat(after.ruleId).isEqualTo(before.ruleId)
            assertThat(requireNotNull(database.itemDao().find(id)).status).isEqualTo(ItemStatus.ACTIVE)
        }

    @Test
    fun a_postponed_weekly_reminder_returns_to_the_date_of_its_rule(): Unit =
        runBlocking {
            val id = create("2026-11-13T18:00", weekly("2026-11-13T18:00"))
            reminders.postpone(id, LocalDateTime.parse("2026-11-16T08:00"), zone)

            reminders.complete(id)

            val after = stored(id)
            assertThat(after.effectiveLocal).isEqualTo(LocalDateTime.parse("2026-11-20T18:00"))
            assertThat(after.isPostponed).isFalse()
        }

    @Test
    fun completing_before_the_regular_occurrence_is_due_keeps_that_date(): Unit =
        runBlocking {
            val id = create("2026-11-15T20:00", daily("2026-11-10T20:00"))

            reminders.complete(id)

            assertThat(stored(id).effectiveLocal).isEqualTo(LocalDateTime.parse("2026-11-15T20:00"))
            assertThat(stored(id).lastCompletedAt).isEqualTo(now)
        }

    @Test
    fun completing_twice_leaves_a_single_next_occurrence(): Unit =
        runBlocking {
            val id = create("2026-11-10T09:00", daily("2026-11-10T09:00"))

            reminders.complete(id)
            reminders.complete(id)

            assertThat(database.reminderDao().readAll()).hasSize(1)
            assertThat(stored(id).effectiveLocal).isEqualTo(LocalDateTime.parse("2026-11-16T09:00"))
        }

    @Test
    fun the_next_occurrence_is_read_in_the_device_zone(): Unit =
        runBlocking {
            val id = create("2026-11-10T21:00", daily("2026-11-10T21:00"))
            zone = ZoneId.of("Asia/Tokyo")

            reminders.complete(id)

            // 12:00 UTC is 21:00 in Tokyo, so today's occurrence has just been reached.
            assertThat(stored(id).effectiveLocal).isEqualTo(LocalDateTime.parse("2026-11-16T21:00"))
            assertThat(stored(id).zoneId).isEqualTo(zone)
        }

    @Test
    fun an_hour_repeated_in_autumn_is_not_offered_a_second_time(): Unit =
        runBlocking {
            val id = create("2026-10-24T01:30", daily("2026-10-24T01:30"))
            // 01:10 in Lisbon for the second time; 01:30 already happened at 00:30 UTC.
            now = Instant.parse("2026-10-25T01:10:00Z")

            reminders.complete(id)

            assertThat(stored(id).effectiveLocal).isEqualTo(LocalDateTime.parse("2026-10-26T01:30"))
        }

    @Test
    fun a_completed_or_unknown_item_has_nothing_to_complete(): Unit =
        runBlocking {
            val id = create("2026-11-10T09:00")
            reminders.complete(id)
            val completed = stored(id)
            now = now.plus(java.time.Duration.ofHours(1))

            assertThat(reminders.complete(id)).isFalse()
            assertThat(reminders.complete("missing")).isFalse()
            assertThat(stored(id)).isEqualTo(completed)
        }

    @Test
    fun a_refused_write_keeps_both_tables_as_they_were(): Unit =
        runBlocking {
            val id = create("2026-11-10T09:00")
            val before = stored(id)
            database.openHelper.writableDatabase.execSQL(
                "CREATE TRIGGER refuse_item BEFORE UPDATE ON items BEGIN SELECT RAISE(ABORT, 'refused'); END",
            )

            assertThrows(StorageFailure::class.java) { runBlocking { reminders.complete(id) } }

            assertThat(stored(id)).isEqualTo(before)
            assertThat(requireNotNull(database.itemDao().find(id)).status).isEqualTo(ItemStatus.ACTIVE)
        }

    private suspend fun create(
        local: String,
        rule: RecurrenceRule? = null,
    ): String = reminders.createWithItem("https://example.com/a", LocalDateTime.parse(local), ZoneOffset.UTC, rule)

    private suspend fun stored(itemId: String): ReminderEntity = requireNotNull(reminders.find(itemId))

    private fun daily(anchor: String) = rule(Frequency.DAILY, anchor)

    private fun weekly(anchor: String) = rule(Frequency.WEEKLY, anchor)

    private fun rule(
        frequency: Frequency,
        anchor: String,
    ): RecurrenceRule {
        val local = LocalDateTime.parse(anchor)
        return RecurrenceRule(frequency, 1, local.toLocalDate(), local.toLocalTime())
    }
}

private const val COMPLETE_TEST_SDK = 35
