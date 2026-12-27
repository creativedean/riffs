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
@Config(sdk = [DETAIL_TEST_SDK])
class RemindersDetailTest {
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
    fun the_detail_joins_the_item_with_its_reminder_and_the_save_date() =
        runBlocking {
            val local = LocalDateTime.parse("2026-11-20T18:30")
            val itemId = reminders.createWithItem("https://example.com/a", local, zone)

            val detail = reminders.observeDetail(itemId).first()

            assertThat(detail).isEqualTo(
                ReminderDetail(
                    itemId = itemId,
                    url = "https://example.com/a",
                    status = ItemStatus.ACTIVE,
                    effectiveLocal = local,
                    zoneId = zone,
                    isPostponed = false,
                    lastCompletedAt = null,
                    savedAt = clock.instant(),
                ),
            )
        }

    @Test
    fun an_unknown_item_has_no_detail() =
        runBlocking {
            assertThat(reminders.observeDetail("missing").first()).isNull()
        }

    @Test
    fun the_detail_follows_the_reminder_and_disappears_with_the_item() =
        runBlocking {
            val itemId =
                reminders.createWithItem(
                    "https://example.com/a",
                    LocalDateTime.parse("2026-11-20T18:30"),
                    zone,
                )

            reminders.postpone(itemId, LocalDateTime.parse("2026-11-21T08:00"), zone)
            val updated = reminders.observeDetail(itemId).first()
            reminders.delete(itemId)

            assertThat(updated?.effectiveLocal).isEqualTo(LocalDateTime.parse("2026-11-21T08:00"))
            assertThat(updated?.isPostponed).isTrue()
            assertThat(reminders.observeDetail(itemId).first()).isNull()
        }
}

private const val DETAIL_TEST_SDK = 35
