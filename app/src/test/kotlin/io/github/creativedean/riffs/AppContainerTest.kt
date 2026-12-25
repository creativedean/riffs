// SPDX-License-Identifier: AGPL-3.0-or-later

package io.github.creativedean.riffs

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.google.common.truth.Truth.assertThat
import io.github.creativedean.riffs.backup.ExportResult
import io.github.creativedean.riffs.backup.FileGateway
import io.github.creativedean.riffs.backup.FileLocation
import io.github.creativedean.riffs.backup.ImportResult
import io.github.creativedean.riffs.backup.ReadOutcome
import io.github.creativedean.riffs.backup.WriteOutcome
import io.github.creativedean.riffs.capture.FormChoices
import io.github.creativedean.riffs.database.RiffsDatabase
import io.github.creativedean.riffs.notification.RecordingNotifier
import io.github.creativedean.riffs.recurrence.Frequency
import io.github.creativedean.riffs.recurrence.RecurrenceChoice
import io.github.creativedean.riffs.recurrence.RecurrenceRule
import io.github.creativedean.riffs.schedule.AlarmPorts
import io.github.creativedean.riffs.schedule.InMemoryScheduler
import io.github.creativedean.riffs.schedule.ScheduleFailure
import io.github.creativedean.riffs.ui.detail.OpenOutcome
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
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
@Config(sdk = [CONTAINER_TEST_SDK])
class AppContainerTest {
    private val scheduler = InMemoryScheduler()
    private val notifier = RecordingNotifier()
    private val database =
        Room.inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext(), RiffsDatabase::class.java).build()
    private val container =
        AppContainer(
            database = database,
            clock = Clock.fixed(Instant.parse("2026-11-15T12:00:00Z"), ZoneId.of("Europe/Lisbon")),
            ids = IdGenerator { ITEM_ID },
            contentOpener = { OpenOutcome.OPENED },
            fileGateway = MemoryGateway(),
            alarmPorts = AlarmPorts(scheduler, notifier),
        )

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun creating_a_reminder_schedules_one_alarm_and_deleting_it_removes_the_alarm_and_the_notification() =
        runBlocking {
            container.createReminder.create(
                "https://open.spotify.com/track/1",
                LocalDate.parse("2026-11-20"),
                LocalTime.parse("18:30"),
            )
            assertThat(scheduler.alarms).containsExactly(ITEM_ID, LocalDateTime.parse("2026-11-20T18:30"))

            assertThat(container.delete(ITEM_ID)).isTrue()

            assertThat(scheduler.alarms).isEmpty()
            assertThat(notifier.dismissed).containsExactly(ITEM_ID).inOrder()
        }

    @Test
    fun completing_a_one_off_reminder_drops_its_alarm_and_its_notification(): Unit =
        runBlocking {
            container.createReminder.create(
                "https://open.spotify.com/track/1",
                LocalDate.parse("2026-11-20"),
                LocalTime.parse("18:30"),
            )

            assertThat(container.complete(ITEM_ID)).isTrue()

            assertThat(scheduler.alarms).isEmpty()
            assertThat(notifier.dismissed).containsExactly(ITEM_ID)
        }

    @Test
    fun completing_a_repeating_reminder_places_the_alarm_of_the_next_occurrence(): Unit =
        runBlocking {
            container.createReminder.create(
                "https://open.spotify.com/track/1",
                LocalDate.parse("2026-11-20"),
                LocalTime.parse("18:30"),
                FormChoices(repeat = RecurrenceChoice.DAILY),
            )
            container.postponeReminder.postpone(ITEM_ID, LocalDate.parse("2026-11-25"), LocalTime.parse("10:00"))

            container.complete(ITEM_ID)

            assertThat(scheduler.alarms).containsExactly(ITEM_ID, LocalDateTime.parse("2026-11-20T18:30"))
            assertThat(notifier.dismissed).containsExactly(ITEM_ID)
        }

    @Test
    fun a_refused_alarm_on_create_reaches_the_detail_and_a_retry_clears_it() =
        runBlocking {
            scheduler.failure = ScheduleFailure(IllegalStateException("refused"))
            container.createReminder.create(
                "https://open.spotify.com/track/1",
                LocalDate.parse("2026-11-20"),
                LocalTime.parse("18:30"),
            )
            assertThat(container.scheduleStatus.failed(ITEM_ID).first()).isTrue()

            scheduler.failure = null

            assertThat(container.scheduleStatus.retry(ITEM_ID)).isTrue()
            assertThat(container.scheduleStatus.failed(ITEM_ID).first()).isFalse()
            assertThat(scheduler.alarms).containsExactly(ITEM_ID, LocalDateTime.parse("2026-11-20T18:30")).inOrder()
        }

    @Test
    fun importing_a_backup_rebuilds_the_alarms_of_the_restored_reminders() =
        runBlocking<Unit> {
            container.createReminder.create(
                "https://open.spotify.com/track/1",
                LocalDate.parse("2026-11-20"),
                LocalTime.parse("18:30"),
            )
            assertThat(container.backup.export(FileLocation("backup"))).isEqualTo(ExportResult.Success)
            scheduler.alarms.clear()

            val result = container.backupImport.import(FileLocation("backup"))

            assertThat(result).isEqualTo(ImportResult.Success)
            assertThat(scheduler.alarms).containsExactly(ITEM_ID, LocalDateTime.parse("2026-11-20T18:30"))
        }

    @Test
    fun importing_a_backup_brings_a_past_recurring_date_up_to_date() =
        runBlocking<Unit> {
            val first = LocalDateTime.parse("2026-11-10T09:00")
            val rule = RecurrenceRule(Frequency.DAILY, 1, first.toLocalDate(), first.toLocalTime())
            container.reminders.createWithItem(
                "https://open.spotify.com/track/1",
                first,
                ZoneId.of("Europe/Lisbon"),
                rule,
            )
            assertThat(container.backup.export(FileLocation("backup"))).isEqualTo(ExportResult.Success)

            val result = container.backupImport.import(FileLocation("backup"))

            assertThat(result).isEqualTo(ImportResult.Success)
            assertThat(container.reminders.find(ITEM_ID)?.effectiveLocal)
                .isEqualTo(LocalDateTime.parse("2026-11-15T09:00"))
            assertThat(scheduler.alarms).containsExactly(ITEM_ID, LocalDateTime.parse("2026-11-16T09:00"))
        }

    @Test
    fun deleting_an_item_that_does_not_exist_leaves_the_other_alarms_alone() =
        runBlocking {
            container.createReminder.create(
                "https://open.spotify.com/track/1",
                LocalDate.parse("2026-11-20"),
                LocalTime.parse("18:30"),
            )

            assertThat(container.delete("missing")).isFalse()

            assertThat(scheduler.alarms).hasSize(1)
        }
}

private class MemoryGateway : FileGateway {
    private var stored = ByteArray(0)

    override fun read(
        source: FileLocation,
        limit: Int,
    ): ReadOutcome = ReadOutcome.Content(stored)

    override fun write(
        destination: FileLocation,
        bytes: ByteArray,
    ): WriteOutcome {
        stored = bytes
        return WriteOutcome.Written
    }

    override fun delete(destination: FileLocation): Boolean = false
}

private const val CONTAINER_TEST_SDK = 35
private const val ITEM_ID = "3f2b6c1e-9d4a-4f7b-8a2c-5e1d0b9a7c64"
