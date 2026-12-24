// SPDX-License-Identifier: AGPL-3.0-or-later

package io.github.creativedean.riffs.reminders

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.google.common.truth.Truth.assertThat
import io.github.creativedean.riffs.IdGenerator
import io.github.creativedean.riffs.database.RiffsDatabase
import io.github.creativedean.riffs.items.ItemEntity
import io.github.creativedean.riffs.items.ItemStatus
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
import java.time.ZoneOffset

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [POSTPONE_TEST_SDK])
class RemindersPostponeTest {
    private lateinit var database: RiffsDatabase
    private lateinit var reminders: Reminders
    private var now = Instant.parse("2026-11-15T09:00:00Z")
    private val clock =
        object : Clock() {
            override fun getZone(): ZoneId = ZoneOffset.UTC

            override fun withZone(zone: ZoneId): Clock = this

            override fun instant(): Instant = now
        }
    private val lisbon = ZoneId.of("Europe/Lisbon")
    private val tokyo = ZoneId.of("Asia/Tokyo")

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
    }

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun postponing_moves_only_the_effective_date_and_marks_the_reminder_as_postponed() =
        runBlocking {
            reminders.createWithItem("https://example.com/a", LocalDateTime.parse("2026-11-20T18:30"), lisbon)
            val before = requireNotNull(reminders.find(ITEM_ID))
            now = Instant.parse("2026-11-16T10:00:00Z")

            val postponed = reminders.postpone(ITEM_ID, LocalDateTime.parse("2026-11-25T09:00"), lisbon)

            assertThat(postponed).isTrue()
            val after = requireNotNull(reminders.find(ITEM_ID))
            assertThat(after.effectiveLocal).isEqualTo(LocalDateTime.parse("2026-11-25T09:00"))
            assertThat(after.isPostponed).isTrue()
            assertThat(after.updatedAt).isEqualTo(now)
            assertThat(
                after.copy(effectiveLocal = before.effectiveLocal, isPostponed = false, updatedAt = before.updatedAt),
            ).isEqualTo(before)
        }

    @Test
    fun postponing_never_creates_a_second_occurrence() =
        runBlocking {
            reminders.createWithItem("https://example.com/a", LocalDateTime.parse("2026-11-20T18:30"), lisbon)

            reminders.postpone(ITEM_ID, LocalDateTime.parse("2026-11-25T09:00"), lisbon)
            reminders.postpone(ITEM_ID, LocalDateTime.parse("2026-11-30T09:00"), lisbon)

            assertThat(database.reminderDao().readAll()).hasSize(1)
            assertThat(requireNotNull(reminders.find(ITEM_ID)).effectiveLocal)
                .isEqualTo(LocalDateTime.parse("2026-11-30T09:00"))
        }

    @Test
    fun postponing_an_item_that_does_not_exist_changes_nothing() =
        runBlocking {
            reminders.createWithItem("https://example.com/a", LocalDateTime.parse("2026-11-20T18:30"), lisbon)

            val postponed = reminders.postpone("missing", LocalDateTime.parse("2026-11-25T09:00"), lisbon)

            assertThat(postponed).isFalse()
            assertThat(requireNotNull(reminders.find(ITEM_ID)).isPostponed).isFalse()
        }

    @Test
    fun the_moment_is_stored_with_the_zone_it_was_read_in() =
        runBlocking {
            reminders.createWithItem("https://example.com/a", LocalDateTime.parse("2026-11-20T18:30"), lisbon)

            reminders.postpone(ITEM_ID, LocalDateTime.parse("2026-11-25T09:00"), tokyo)

            val after = requireNotNull(reminders.find(ITEM_ID))
            assertThat(after.effectiveLocal).isEqualTo(LocalDateTime.parse("2026-11-25T09:00"))
            assertThat(after.zoneId).isEqualTo(tokyo)
        }

    @Test
    fun a_completed_reminder_has_no_occurrence_to_postpone() =
        runBlocking {
            database.itemDao().insert(ItemEntity(ITEM_ID, "https://example.com/a", ItemStatus.COMPLETED, now, now))
            database.reminderDao().insert(ReminderEntity(ITEM_ID, null, null, lisbon, false, now, now, now))

            val postponed = reminders.postpone(ITEM_ID, LocalDateTime.parse("2026-11-25T09:00"), lisbon)

            val stored = requireNotNull(reminders.find(ITEM_ID))
            assertThat(postponed).isFalse()
            assertThat(stored.effectiveLocal).isNull()
            assertThat(stored.isPostponed).isFalse()
            assertThat(requireNotNull(database.itemDao().find(ITEM_ID)).status).isEqualTo(ItemStatus.COMPLETED)
        }
}

private const val POSTPONE_TEST_SDK = 35
private const val ITEM_ID = "item-1"
