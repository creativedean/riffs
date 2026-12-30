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
import java.time.ZoneOffset

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [EDIT_TEST_SDK])
class RemindersEditTest {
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
    private var nextId = 0

    @Before
    fun setUp() {
        database =
            Room
                .inMemoryDatabaseBuilder(
                    ApplicationProvider.getApplicationContext(),
                    RiffsDatabase::class.java,
                ).build()
        reminders =
            Reminders(
                database,
                Items(database, clock, IdGenerator { "item-${nextId++}" }),
                clock,
                IdGenerator { "unused-rule" },
            )
    }

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun editing_replaces_the_link_and_the_schedule_and_keeps_the_identity() =
        runBlocking {
            val id = reminders.createWithItem("https://example.com/a", LocalDateTime.parse("2026-11-20T18:30"), lisbon)
            val before = requireNotNull(reminders.find(id))
            now = Instant.parse("2026-11-16T10:00:00Z")

            val edited =
                reminders.edit(
                    id,
                    ItemDraft("https://example.com/b"),
                    LocalDateTime.parse("2026-12-01T08:15"),
                    tokyo,
                    rule = null,
                )

            assertThat(edited).isTrue()
            val item = requireNotNull(database.itemDao().find(id))
            assertThat(item.url).isEqualTo("https://example.com/b")
            assertThat(item.createdAt).isEqualTo(Instant.parse("2026-11-15T09:00:00Z"))
            assertThat(item.updatedAt).isEqualTo(now)
            val after = requireNotNull(reminders.find(id))
            assertThat(after.effectiveLocal).isEqualTo(LocalDateTime.parse("2026-12-01T08:15"))
            assertThat(after.zoneId).isEqualTo(tokyo)
            assertThat(after.updatedAt).isEqualTo(now)
            val unchanged =
                after.copy(
                    effectiveLocal = before.effectiveLocal,
                    zoneId = before.zoneId,
                    updatedAt = before.updatedAt,
                )
            assertThat(unchanged)
                .isEqualTo(before)
        }

    @Test
    fun editing_never_creates_a_second_reminder_or_item() =
        runBlocking {
            val id = reminders.createWithItem("https://example.com/a", LocalDateTime.parse("2026-11-20T18:30"), lisbon)

            reminders.edit(
                id,
                ItemDraft("https://example.com/b"),
                LocalDateTime.parse("2026-11-21T18:30"),
                lisbon,
                rule = null,
            )
            reminders.edit(
                id,
                ItemDraft("https://example.com/c"),
                LocalDateTime.parse("2026-11-22T18:30"),
                lisbon,
                rule = null,
            )

            assertThat(database.itemDao().readAll()).hasSize(1)
            assertThat(database.reminderDao().readAll()).hasSize(1)
        }

    @Test
    fun editing_an_item_that_does_not_exist_changes_nothing() =
        runBlocking {
            val id = reminders.createWithItem("https://example.com/a", LocalDateTime.parse("2026-11-20T18:30"), lisbon)

            val whenLocal = LocalDateTime.parse("2026-11-21T18:30")
            val edited = reminders.edit("missing", ItemDraft("https://example.com/b"), whenLocal, lisbon, rule = null)

            assertThat(edited).isFalse()
            assertThat(requireNotNull(database.itemDao().find(id)).url).isEqualTo("https://example.com/a")
        }
}

private const val EDIT_TEST_SDK = 35
