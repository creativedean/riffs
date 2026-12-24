// SPDX-License-Identifier: AGPL-3.0-or-later

package io.github.creativedean.riffs.reminders

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.google.common.truth.Truth.assertThat
import io.github.creativedean.riffs.IdGenerator
import io.github.creativedean.riffs.database.RiffsDatabase
import io.github.creativedean.riffs.items.ItemStatus
import io.github.creativedean.riffs.items.Items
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
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.ZoneOffset

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [PERSISTENCE_TEST_SDK])
class RemindersAgendaTest {
    private lateinit var database: RiffsDatabase
    private lateinit var reminders: Reminders
    private val clock = Clock.fixed(Instant.parse("2026-11-15T09:00:00Z"), ZoneOffset.UTC)
    private val zone = ZoneId.of("Europe/Lisbon")
    private var nextId = 0

    @Before
    fun setUp() {
        database =
            Room
                .inMemoryDatabaseBuilder(
                    ApplicationProvider.getApplicationContext(),
                    RiffsDatabase::class.java,
                ).build()
        val ids = IdGenerator { "item-${nextId++}" }
        reminders = Reminders(database, Items(database, clock, ids), clock, IdGenerator { "unused-rule" })
    }

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun an_empty_database_has_an_empty_agenda() =
        runBlocking {
            assertThat(reminders.observeAgenda().first()).isEmpty()
        }

    @Test
    fun the_agenda_joins_the_item_with_its_reminder() =
        runBlocking {
            val local = LocalDateTime.parse("2026-11-20T18:30")
            val itemId = reminders.createWithItem("https://example.com/a", local, zone)

            val entry = reminders.observeAgenda().first().single()

            assertThat(entry.itemId).isEqualTo(itemId)
            assertThat(entry.url).isEqualTo("https://example.com/a")
            assertThat(entry.status).isEqualTo(ItemStatus.ACTIVE)
            assertThat(entry.effectiveLocal).isEqualTo(local)
            assertThat(entry.zoneId).isEqualTo(zone)
            assertThat(entry.isPostponed).isFalse()
            assertThat(entry.lastCompletedAt).isNull()
        }

    @Test
    fun a_deleted_item_leaves_the_agenda() =
        runBlocking {
            val itemId =
                reminders.createWithItem(
                    "https://example.com/a",
                    LocalDateTime.parse("2026-11-20T18:30"),
                    zone,
                )

            reminders.delete(itemId)

            assertThat(reminders.observeAgenda().first()).isEmpty()
        }
}

private const val PERSISTENCE_TEST_SDK = 35
