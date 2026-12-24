// SPDX-License-Identifier: AGPL-3.0-or-later

package io.github.creativedean.riffs.schedule

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.google.common.truth.Truth.assertThat
import io.github.creativedean.riffs.IdGenerator
import io.github.creativedean.riffs.database.RiffsDatabase
import io.github.creativedean.riffs.items.Items
import io.github.creativedean.riffs.notification.RecordingNotifier
import io.github.creativedean.riffs.reminders.ReminderEvents
import io.github.creativedean.riffs.reminders.Reminders
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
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
@Config(sdk = [REQUEST_TEST_SDK])
class AlarmRequestTest {
    private val context: Context = ApplicationProvider.getApplicationContext()
    private lateinit var database: RiffsDatabase
    private lateinit var reminders: Reminders
    private lateinit var alarms: Alarms
    private val notifier = RecordingNotifier()
    private val zone = ZoneId.of("Europe/Lisbon")
    private val clock = Clock.fixed(Instant.parse("2026-11-15T09:00:00Z"), zone)
    private val future = LocalDateTime.parse("2026-11-20T18:30")

    @Before
    fun setUp() {
        database = Room.inMemoryDatabaseBuilder(context, RiffsDatabase::class.java).build()
        reminders =
            Reminders(database, Items(database, clock, IdGenerator { ITEM }), clock, IdGenerator { "unused-rule" })
        alarms = Alarms(ReminderEvents(database, clock), AlarmPorts(InMemoryScheduler(), notifier))
    }

    @After
    fun tearDown() {
        database.close()
    }

    private fun intent(
        item: String? = ITEM,
        occurrence: String? = future.toString(),
    ) = Intent().apply {
        item?.let { putExtra(EXTRA_ITEM_ID, it) }
        occurrence?.let { putExtra(EXTRA_OCCURRENCE, it) }
    }

    @Test
    fun a_complete_intent_becomes_a_request() {
        assertThat(AlarmRequest.from(intent())).isEqualTo(AlarmRequest(ITEM, future))
    }

    @Test
    fun a_missing_blank_or_malformed_extra_is_not_a_request() {
        assertThat(AlarmRequest.from(intent(item = null))).isNull()
        assertThat(AlarmRequest.from(intent(item = "  "))).isNull()
        assertThat(AlarmRequest.from(intent(occurrence = null))).isNull()
        assertThat(AlarmRequest.from(intent(occurrence = "tomorrow"))).isNull()
    }

    @Test
    fun the_receiver_ignores_a_broadcast_without_valid_extras_and_is_not_exported() {
        AlarmReceiver().onReceive(context, Intent())

        val info =
            context.packageManager.getReceiverInfo(
                android.content.ComponentName(context, AlarmReceiver::class.java),
                PackageManager.GET_META_DATA,
            )
        assertThat(info.exported).isFalse()
    }

    @Test
    fun delivering_a_request_presents_the_notification_and_releases_the_broadcast() =
        runBlocking {
            reminders.createWithItem(LINK, future, zone)
            var finished = 0

            alarms.deliver(AlarmRequest(ITEM, future)) { finished++ }

            assertThat(notifier.posted.map { it.itemId }).containsExactly(ITEM)
            assertThat(finished).isEqualTo(1)
        }

    @Test
    fun a_failure_while_presenting_is_swallowed_and_the_broadcast_is_still_released() =
        runBlocking {
            reminders.createWithItem(LINK, future, zone)
            notifier.failure = IllegalStateException("platform refused")
            var finished = 0

            alarms.deliver(AlarmRequest(ITEM, future)) { finished++ }

            assertThat(finished).isEqualTo(1)
        }

    @Test
    fun cancellation_is_not_swallowed_and_still_releases_the_broadcast() =
        runBlocking {
            reminders.createWithItem(LINK, future, zone)
            var finished = 0
            var rethrown: Throwable? = null

            launch {
                cancel()
                try {
                    alarms.deliver(AlarmRequest(ITEM, future)) { finished++ }
                } catch (cancelled: CancellationException) {
                    rethrown = cancelled
                }
            }.join()

            assertThat(rethrown).isNotNull()
            assertThat(finished).isEqualTo(1)
            assertThat(notifier.posted).isEmpty()
        }

    private companion object {
        const val ITEM = "item-1"
        const val LINK = "https://open.spotify.com/track/1"
    }
}

private const val REQUEST_TEST_SDK = 35
