// SPDX-License-Identifier: AGPL-3.0-or-later

package io.github.creativedean.riffs.capture

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.google.common.truth.Truth.assertThat
import io.github.creativedean.riffs.IdGenerator
import io.github.creativedean.riffs.database.RiffsDatabase
import io.github.creativedean.riffs.items.ContentType
import io.github.creativedean.riffs.items.ItemDetails
import io.github.creativedean.riffs.items.ItemEntity
import io.github.creativedean.riffs.items.ItemStatus
import io.github.creativedean.riffs.items.Items
import io.github.creativedean.riffs.reminders.FirstReminderSchedule
import io.github.creativedean.riffs.reminders.ReminderEntity
import io.github.creativedean.riffs.reminders.Reminders
import io.github.creativedean.riffs.reminders.ScheduleError
import io.github.creativedean.riffs.schedule.RecordingSync
import io.github.creativedean.riffs.schedule.SyncResult
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Before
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
@Config(sdk = [EDIT_TEST_SDK])
class EditReminderTest {
    private lateinit var database: RiffsDatabase
    private lateinit var reminders: Reminders
    private lateinit var editReminder: EditReminder
    private val sync = RecordingSync()
    private val zone = ZoneId.of("Europe/Lisbon")
    private val clock = Clock.fixed(Instant.parse("2026-11-15T09:00:00Z"), zone)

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
        editReminder = EditReminder(Capture(), FirstReminderSchedule(clock), reminders, clock, sync)
    }

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun changing_the_date_and_the_time_replaces_the_schedule_of_the_same_reminder() =
        runBlocking {
            reminders.createWithItem(SPOTIFY, LocalDateTime.parse("2026-11-20T09:00"), zone)

            val result = editReminder.edit(ITEM_ID, SPOTIFY, LocalDate.parse("2026-12-24"), LocalTime.parse("21:30"))

            assertThat(result).isEqualTo(EditReminderResult.Saved(navigationWarning = false))
            assertThat(requireNotNull(reminders.find(ITEM_ID)).effectiveLocal)
                .isEqualTo(LocalDateTime.parse("2026-12-24T21:30"))
            assertThat(database.reminderDao().readAll()).hasSize(1)
        }

    @Test
    fun an_edit_replaces_the_name_type_and_notes_and_can_clear_them() =
        runBlocking<Unit> {
            val old = ItemDetails("Old", ContentType.MUSIC, "old notes")
            reminders.createWithItem(SPOTIFY, LocalDateTime.parse("2026-11-20T09:00"), zone, details = old)
            val date = LocalDate.parse("2026-11-20")
            val time = LocalTime.parse("09:00")

            val new = ItemDetails(" New ", ContentType.PLAYLIST, " new notes ")
            editReminder.edit(ITEM_ID, SPOTIFY, date, time, FormChoices(details = new))
            val changed = requireNotNull(database.itemDao().find(ITEM_ID))
            editReminder.edit(ITEM_ID, SPOTIFY, date, time, FormChoices(details = ItemDetails(title = " ")))
            val cleared = requireNotNull(database.itemDao().find(ITEM_ID))

            assertThat(listOf(changed.title, changed.notes)).containsExactly("New", "new notes").inOrder()
            assertThat(changed.contentType).isEqualTo(ContentType.PLAYLIST)
            assertThat(listOf(cleared.title, cleared.contentType, cleared.notes)).containsExactly(null, null, null)
        }

    @Test
    fun a_saved_edit_moves_the_alarm_of_the_same_item() =
        runBlocking {
            reminders.createWithItem(SPOTIFY, LocalDateTime.parse("2026-11-20T09:00"), zone)

            editReminder.edit(ITEM_ID, SPOTIFY, LocalDate.parse("2026-12-24"), LocalTime.parse("21:30"))

            assertThat(sync.synced).containsExactly(ITEM_ID).inOrder()
        }

    @Test
    fun a_refused_alarm_keeps_the_edit_and_reports_the_failure() =
        runBlocking {
            reminders.createWithItem(SPOTIFY, LocalDateTime.parse("2026-11-20T09:00"), zone)
            sync.result = SyncResult.Failed

            val result = editReminder.edit(ITEM_ID, SPOTIFY, LocalDate.parse("2026-12-24"), LocalTime.parse("21:30"))

            assertThat(result).isEqualTo(EditReminderResult.Saved(navigationWarning = false, scheduleFailed = true))
            assertThat(requireNotNull(reminders.find(ITEM_ID)).effectiveLocal)
                .isEqualTo(LocalDateTime.parse("2026-12-24T21:30"))
        }

    @Test
    fun a_rejected_edit_leaves_the_alarm_alone() =
        runBlocking {
            reminders.createWithItem(SPOTIFY, LocalDateTime.parse("2026-11-20T09:00"), zone)

            editReminder.edit(ITEM_ID, "not a link", LocalDate.parse("2026-12-24"), LocalTime.parse("21:30"))

            assertThat(sync.synced).isEmpty()
        }

    @Test
    fun changing_the_link_keeps_the_schedule_and_the_identifier() =
        runBlocking {
            reminders.createWithItem(SPOTIFY, LocalDateTime.parse("2026-11-20T09:00"), zone)

            val result =
                editReminder.edit(ITEM_ID, "  $BANDCAMP ", LocalDate.parse("2026-11-20"), LocalTime.parse("09:00"))

            assertThat(result).isEqualTo(EditReminderResult.Saved(navigationWarning = false))
            assertThat(requireNotNull(database.itemDao().find(ITEM_ID)).url).isEqualTo(BANDCAMP)
            assertThat(requireNotNull(reminders.find(ITEM_ID)).effectiveLocal)
                .isEqualTo(LocalDateTime.parse("2026-11-20T09:00"))
        }

    @Test
    fun a_navigation_path_is_saved_and_asks_the_screen_for_a_warning() =
        runBlocking {
            reminders.createWithItem(SPOTIFY, LocalDateTime.parse("2026-11-20T09:00"), zone)

            val result =
                editReminder.edit(ITEM_ID, "https://open.spotify.com/", LocalDate.parse("2026-11-20"), LocalTime.NOON)

            assertThat(result).isEqualTo(EditReminderResult.Saved(navigationWarning = true))
        }

    @Test
    fun an_unknown_host_asks_for_confirmation_and_changes_nothing_until_confirmed() =
        runBlocking {
            reminders.createWithItem(SPOTIFY, LocalDateTime.parse("2026-11-20T09:00"), zone)
            val url = "https://example.com/song"

            val asked = editReminder.edit(ITEM_ID, url, LocalDate.parse("2026-11-20"), LocalTime.NOON)

            assertThat(asked).isEqualTo(EditReminderResult.NeedsDomainConfirmation(url, "example.com"))
            assertThat(requireNotNull(database.itemDao().find(ITEM_ID)).url).isEqualTo(SPOTIFY)

            val date = LocalDate.parse("2026-11-20")
            val confirmed =
                editReminder.edit(ITEM_ID, url, date, LocalTime.NOON, FormChoices(unknownDomain = true))

            assertThat(confirmed).isEqualTo(EditReminderResult.Saved(navigationWarning = false))
            assertThat(requireNotNull(database.itemDao().find(ITEM_ID)).url).isEqualTo(url)
        }

    @Test
    fun an_invalid_or_oversized_link_is_rejected_and_nothing_is_saved() =
        runBlocking {
            reminders.createWithItem(SPOTIFY, LocalDateTime.parse("2026-11-20T09:00"), zone)
            val oversized = "https://open.spotify.com/" + "a".repeat(MAX_LINK_BYTES)

            val invalid = editReminder.edit(ITEM_ID, "not a link", LocalDate.parse("2026-12-01"), LocalTime.NOON)
            val tooBig = editReminder.edit(ITEM_ID, oversized, LocalDate.parse("2026-12-01"), LocalTime.NOON)
            val empty = editReminder.edit(ITEM_ID, " ", LocalDate.parse("2026-12-01"), LocalTime.NOON)

            assertThat(invalid).isEqualTo(EditReminderResult.Rejected(UrlError.InvalidUrl, schedule = null))
            assertThat(tooBig).isEqualTo(EditReminderResult.Rejected(UrlError.InvalidUrl, schedule = null))
            assertThat(empty).isEqualTo(EditReminderResult.Rejected(UrlError.LinkRequired, schedule = null))
            assertThat(requireNotNull(database.itemDao().find(ITEM_ID)).url).isEqualTo(SPOTIFY)
            assertThat(requireNotNull(reminders.find(ITEM_ID)).effectiveLocal)
                .isEqualTo(LocalDateTime.parse("2026-11-20T09:00"))
        }

    @Test
    fun a_past_or_missing_date_is_rejected_and_nothing_is_saved() =
        runBlocking {
            reminders.createWithItem(SPOTIFY, LocalDateTime.parse("2026-11-20T09:00"), zone)

            val past = editReminder.edit(ITEM_ID, SPOTIFY, LocalDate.parse("2026-11-14"), LocalTime.NOON)
            val missing = editReminder.edit(ITEM_ID, SPOTIFY, null, LocalTime.NOON)

            assertThat(past).isEqualTo(EditReminderResult.Rejected(link = null, schedule = ScheduleError.PastDate))
            assertThat(missing)
                .isEqualTo(EditReminderResult.Rejected(link = null, schedule = ScheduleError.DateRequired))
            assertThat(requireNotNull(reminders.find(ITEM_ID)).effectiveLocal)
                .isEqualTo(LocalDateTime.parse("2026-11-20T09:00"))
        }

    @Test
    fun an_overdue_reminder_can_change_its_link_while_keeping_its_past_date() =
        runBlocking {
            reminders.createWithItem(SPOTIFY, LocalDateTime.parse("2026-11-10T09:00"), zone)

            val result =
                editReminder.edit(ITEM_ID, BANDCAMP, LocalDate.parse("2026-11-10"), LocalTime.parse("09:00"))

            assertThat(result).isEqualTo(EditReminderResult.Saved(navigationWarning = false))
            assertThat(requireNotNull(database.itemDao().find(ITEM_ID)).url).isEqualTo(BANDCAMP)
        }

    @Test
    fun an_item_that_does_not_exist_is_reported_and_nothing_is_created() =
        runBlocking {
            val result = editReminder.edit("missing", SPOTIFY, LocalDate.parse("2026-11-20"), LocalTime.NOON)

            assertThat(result).isEqualTo(EditReminderResult.NotFound)
            assertThat(database.itemDao().readAll()).isEmpty()
        }

    @Test
    fun a_storage_failure_is_reported_and_keeps_the_previous_link_and_schedule() =
        runBlocking {
            reminders.createWithItem(SPOTIFY, LocalDateTime.parse("2026-11-20T09:00"), zone)
            database.openHelper.writableDatabase.execSQL(
                "CREATE TRIGGER reject_reminder BEFORE UPDATE ON reminders " +
                    "BEGIN SELECT RAISE(ABORT, 'rejected'); END",
            )

            val result = editReminder.edit(ITEM_ID, BANDCAMP, LocalDate.parse("2026-12-01"), LocalTime.NOON)

            assertThat(result).isEqualTo(EditReminderResult.StorageFailed)
            assertThat(requireNotNull(database.itemDao().find(ITEM_ID)).url).isEqualTo(SPOTIFY)
            assertThat(requireNotNull(reminders.find(ITEM_ID)).effectiveLocal)
                .isEqualTo(LocalDateTime.parse("2026-11-20T09:00"))
        }

    @Test
    fun editing_the_link_to_one_equivalent_to_another_saved_link_warns_and_changes_nothing() =
        runBlocking {
            reminders.createWithItem(SPOTIFY, LocalDateTime.parse("2026-11-20T09:00"), zone)
            saveOther(BANDCAMP)
            val date = LocalDate.parse("2026-11-20")

            val result = editReminder.edit(ITEM_ID, "  HTTPS://Artist.Bandcamp.COM/track/2 ", date, LocalTime.NOON)

            assertThat(result).isEqualTo(EditReminderResult.DuplicateFound(OTHER_ID))
            assertThat(requireNotNull(database.itemDao().find(ITEM_ID)).url).isEqualTo(SPOTIFY)
        }

    @Test
    fun saving_anyway_replaces_the_link_with_the_equivalent_one() =
        runBlocking {
            reminders.createWithItem(SPOTIFY, LocalDateTime.parse("2026-11-20T09:00"), zone)
            saveOther(BANDCAMP)

            val result =
                editReminder.edit(
                    ITEM_ID,
                    BANDCAMP,
                    LocalDate.parse("2026-11-20"),
                    LocalTime.NOON,
                    FormChoices(duplicate = true),
                )

            assertThat(result).isEqualTo(EditReminderResult.Saved(navigationWarning = false))
            assertThat(requireNotNull(database.itemDao().find(ITEM_ID)).url).isEqualTo(BANDCAMP)
        }

    @Test
    fun keeping_the_own_link_even_with_other_case_is_not_a_duplicate() =
        runBlocking {
            reminders.createWithItem(SPOTIFY, LocalDateTime.parse("2026-11-20T09:00"), zone)

            val result =
                editReminder.edit(
                    ITEM_ID,
                    "HTTPS://open.SPOTIFY.com/track/1",
                    LocalDate.parse("2026-12-01"),
                    LocalTime.NOON,
                )

            assertThat(result).isEqualTo(EditReminderResult.Saved(navigationWarning = false))
        }

    @Test
    fun a_link_that_differs_in_the_path_from_another_saved_link_is_not_a_duplicate() =
        runBlocking {
            reminders.createWithItem(SPOTIFY, LocalDateTime.parse("2026-11-20T09:00"), zone)
            saveOther(BANDCAMP)

            val result =
                editReminder.edit(ITEM_ID, "$BANDCAMP/", LocalDate.parse("2026-11-20"), LocalTime.NOON)

            assertThat(result).isEqualTo(EditReminderResult.Saved(navigationWarning = false))
        }

    @Test
    fun a_completed_item_is_not_edited_and_nothing_changes() =
        runBlocking {
            storeCompleted()

            val result = editReminder.edit(ITEM_ID, BANDCAMP, LocalDate.parse("2026-12-24"), LocalTime.NOON)

            assertThat(result).isEqualTo(EditReminderResult.NotEditable)
            assertThat(requireNotNull(database.itemDao().find(ITEM_ID)).url).isEqualTo(SPOTIFY)
            val reminder = requireNotNull(reminders.find(ITEM_ID))
            assertThat(reminder.effectiveLocal).isNull()
            assertThat(reminder.lastCompletedAt).isNotNull()
        }

    private suspend fun storeCompleted() {
        val now = clock.instant()
        database.itemDao().insert(ItemEntity(ITEM_ID, SPOTIFY, ItemStatus.COMPLETED, now, now))
        database.reminderDao().insert(
            ReminderEntity(ITEM_ID, null, null, zone, false, now, now, now),
        )
    }

    private suspend fun saveOther(url: String) {
        val other =
            Reminders(database, Items(database, clock, IdGenerator { OTHER_ID }), clock, IdGenerator { "unused-rule" })
        other.createWithItem(url, LocalDateTime.parse("2026-11-20T09:00"), zone)
    }

    private companion object {
        const val ITEM_ID = "00000000-0000-4000-8000-000000000001"
        const val OTHER_ID = "00000000-0000-4000-8000-000000000002"
        const val SPOTIFY = "https://open.spotify.com/track/1"
        const val BANDCAMP = "https://artist.bandcamp.com/track/2"
    }
}

private const val EDIT_TEST_SDK = 35
