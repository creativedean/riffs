// SPDX-License-Identifier: AGPL-3.0-or-later

package io.github.creativedean.riffs.schedule

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.google.common.truth.Truth.assertThat
import io.github.creativedean.riffs.IdGenerator
import io.github.creativedean.riffs.database.RiffsDatabase
import io.github.creativedean.riffs.items.ItemDraft
import io.github.creativedean.riffs.items.Items
import io.github.creativedean.riffs.notification.RecordingNotifier
import io.github.creativedean.riffs.reminders.ReminderEvents
import io.github.creativedean.riffs.reminders.Reminders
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

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [ALARMS_TEST_SDK])
class AlarmsTest {
    private lateinit var database: RiffsDatabase
    private lateinit var reminders: Reminders
    private lateinit var alarms: Alarms
    private val scheduler = InMemoryScheduler()
    private val notifier = RecordingNotifier()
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
        alarms = Alarms(ReminderEvents(database, clock), AlarmPorts(scheduler, notifier))
    }

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun syncing_a_new_reminder_schedules_its_effective_date() =
        runBlocking {
            reminders.createWithItem(LINK, future, zone)

            assertThat(alarms.sync(ITEM_ID)).isEqualTo(SyncResult.Scheduled)
            assertThat(scheduler.alarms).containsExactly(ITEM_ID, future).inOrder()
        }

    @Test
    fun syncing_after_an_edit_moves_the_alarm_and_leaves_exactly_one() =
        runBlocking {
            reminders.createWithItem(LINK, future, zone)
            alarms.sync(ITEM_ID)
            reminders.edit(ITEM_ID, ItemDraft(LINK), future.plusDays(2), zone, rule = null)

            alarms.sync(ITEM_ID)
            alarms.sync(ITEM_ID)

            assertThat(scheduler.alarms).containsExactly(ITEM_ID, future.plusDays(2)).inOrder()
        }

    @Test
    fun a_reminder_with_no_future_date_has_its_alarm_cancelled() =
        runBlocking {
            reminders.createWithItem(LINK, future, zone)
            alarms.sync(ITEM_ID)
            reminders.edit(ITEM_ID, ItemDraft(LINK), LocalDateTime.parse("2026-11-15T09:00"), zone, rule = null)

            assertThat(alarms.sync(ITEM_ID)).isEqualTo(SyncResult.NothingToSchedule)
            assertThat(scheduler.alarms).isEmpty()
        }

    @Test
    fun a_refused_alarm_is_reported_and_the_reminder_is_kept() =
        runBlocking {
            reminders.createWithItem(LINK, future, zone)
            scheduler.failure = ScheduleFailure(IllegalStateException("refused"))

            assertThat(alarms.sync(ITEM_ID)).isEqualTo(SyncResult.Failed)
            assertThat(reminders.find(ITEM_ID)?.effectiveLocal).isEqualTo(future)
        }

    @Test
    fun a_refused_alarm_is_remembered_until_a_later_sync_succeeds() =
        runBlocking {
            reminders.createWithItem(LINK, future, zone)
            scheduler.failure = ScheduleFailure(IllegalStateException("refused"))
            alarms.sync(ITEM_ID)
            assertThat(alarms.scheduleFailed(ITEM_ID).first()).isTrue()
            assertThat(alarms.scheduleFailed("other").first()).isFalse()

            scheduler.failure = null
            alarms.sync(ITEM_ID)

            assertThat(alarms.scheduleFailed(ITEM_ID).first()).isFalse()
        }

    @Test
    fun cancelling_an_item_forgets_its_failure() =
        runBlocking {
            reminders.createWithItem(LINK, future, zone)
            scheduler.failure = ScheduleFailure(IllegalStateException("refused"))
            alarms.sync(ITEM_ID)

            alarms.cancel(ITEM_ID)

            assertThat(alarms.scheduleFailed(ITEM_ID).first()).isFalse()
        }

    @Test
    fun cancelling_removes_the_alarm_and_dismisses_the_notification() =
        runBlocking {
            reminders.createWithItem(LINK, future, zone)
            alarms.sync(ITEM_ID)

            alarms.cancel(ITEM_ID)

            assertThat(scheduler.alarms).isEmpty()
            assertThat(notifier.dismissed).containsExactly(ITEM_ID).inOrder()
        }

    @Test
    fun a_firing_alarm_presents_the_entry_of_the_current_occurrence() =
        runBlocking {
            reminders.createWithItem(LINK, future, zone)

            alarms.fire(ITEM_ID, future)

            assertThat(notifier.posted.map { it.itemId }).containsExactly(ITEM_ID).inOrder()
        }

    @Test
    fun a_firing_alarm_settles_the_schedule_before_it_presents() =
        runBlocking {
            val log = mutableListOf<String>()
            val ordered =
                Alarms(
                    ReminderEvents(database, clock),
                    AlarmPorts(LoggingScheduler(scheduler, log), RecordingNotifier(log)),
                )
            reminders.createWithItem(LINK, future, zone)

            ordered.fire(ITEM_ID, future)

            // The fixed clock is before the key, so the next event is settled first; the post comes last.
            assertThat(log).containsExactly("schedule:$ITEM_ID", "post:$ITEM_ID").inOrder()
        }

    @Test
    fun a_stale_alarm_presents_nothing() =
        runBlocking {
            reminders.createWithItem(LINK, future, zone)
            reminders.edit(ITEM_ID, ItemDraft(LINK), future.plusDays(1), zone, rule = null)

            alarms.fire(ITEM_ID, future)

            assertThat(notifier.posted).isEmpty()
        }

    @Test
    fun an_alarm_for_a_deleted_item_presents_nothing() =
        runBlocking {
            reminders.createWithItem(LINK, future, zone)
            reminders.delete(ITEM_ID)

            alarms.fire(ITEM_ID, future)

            assertThat(notifier.posted).isEmpty()
        }
}

/** Records the call order across the two seams. */
private class LoggingScheduler(
    private val delegate: Scheduler,
    private val log: MutableList<String>,
) : Scheduler by delegate {
    override fun schedule(
        itemId: String,
        occurrenceLocal: LocalDateTime,
    ) {
        log += "schedule:$itemId"
        delegate.schedule(itemId, occurrenceLocal)
    }

    override fun cancel(itemId: String) {
        log += "cancel:$itemId"
        delegate.cancel(itemId)
    }
}

private const val ITEM_ID = "item-1"
private const val LINK = "https://open.spotify.com/track/1"
private const val ALARMS_TEST_SDK = 35
