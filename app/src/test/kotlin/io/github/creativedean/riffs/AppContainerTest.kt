// SPDX-License-Identifier: AGPL-3.0-or-later

package io.github.creativedean.riffs

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.google.common.truth.Truth.assertThat
import io.github.creativedean.riffs.backup.FileGateway
import io.github.creativedean.riffs.backup.FileLocation
import io.github.creativedean.riffs.backup.ReadOutcome
import io.github.creativedean.riffs.backup.WriteOutcome
import io.github.creativedean.riffs.database.RiffsDatabase
import io.github.creativedean.riffs.notification.RecordingNotifier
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
            ids = IdGenerator { "item-1" },
            contentOpener = { OpenOutcome.OPENED },
            fileGateway = NoGateway,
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
            assertThat(scheduler.alarms).containsExactly("item-1", LocalDateTime.parse("2026-11-20T18:30"))

            assertThat(container.delete("item-1")).isTrue()

            assertThat(scheduler.alarms).isEmpty()
            assertThat(notifier.dismissed).containsExactly("item-1").inOrder()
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
            assertThat(container.scheduleStatus.failed("item-1").first()).isTrue()

            scheduler.failure = null

            assertThat(container.scheduleStatus.retry("item-1")).isTrue()
            assertThat(container.scheduleStatus.failed("item-1").first()).isFalse()
            assertThat(scheduler.alarms).containsExactly("item-1", LocalDateTime.parse("2026-11-20T18:30")).inOrder()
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

private object NoGateway : FileGateway {
    override fun read(
        source: FileLocation,
        limit: Int,
    ): ReadOutcome = ReadOutcome.Failed

    override fun write(
        destination: FileLocation,
        bytes: ByteArray,
    ): WriteOutcome = WriteOutcome.Failed(destinationTouched = false)

    override fun delete(destination: FileLocation): Boolean = false
}

private const val CONTAINER_TEST_SDK = 35
