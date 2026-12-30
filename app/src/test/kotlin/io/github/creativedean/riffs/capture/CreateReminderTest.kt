// SPDX-License-Identifier: AGPL-3.0-or-later

package io.github.creativedean.riffs.capture

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.google.common.truth.Truth.assertThat
import io.github.creativedean.riffs.IdGenerator
import io.github.creativedean.riffs.database.RiffsDatabase
import io.github.creativedean.riffs.items.ContentType
import io.github.creativedean.riffs.items.ItemDetails
import io.github.creativedean.riffs.items.Items
import io.github.creativedean.riffs.reminders.FirstReminderSchedule
import io.github.creativedean.riffs.reminders.Reminders
import io.github.creativedean.riffs.reminders.ScheduleError
import io.github.creativedean.riffs.schedule.RecordingSync
import io.github.creativedean.riffs.schedule.SyncResult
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
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [CREATE_TEST_SDK])
class CreateReminderTest {
    private lateinit var database: RiffsDatabase
    private lateinit var reminders: Reminders
    private lateinit var createReminder: CreateReminder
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
        createReminder = CreateReminder(Capture(), FirstReminderSchedule(clock), reminders, clock, sync)
    }

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun a_valid_link_with_a_future_date_creates_one_reminder_in_the_device_zone() =
        runBlocking {
            val result = createReminder.create("  $SPOTIFY\n", FUTURE_DATE, FUTURE_TIME)

            assertThat(
                result,
            ).isEqualTo(CreateReminderResult.Created(ITEM_ID, navigationWarning = false, firstReminder = true))
            assertThat(requireNotNull(database.itemDao().find(ITEM_ID)).url).isEqualTo(SPOTIFY)
            val reminder = requireNotNull(reminders.find(ITEM_ID))
            assertThat(reminder.effectiveLocal).isEqualTo(LocalDateTime.of(FUTURE_DATE, FUTURE_TIME))
            assertThat(reminder.zoneId).isEqualTo(zone)
            assertThat(reminder.ruleId).isNull()
            assertThat(storedCount()).isEqualTo(1)
        }

    @Test
    fun a_created_reminder_has_its_alarm_scheduled() =
        runBlocking {
            createReminder.create(SPOTIFY, FUTURE_DATE, FUTURE_TIME)

            assertThat(sync.synced).containsExactly(ITEM_ID).inOrder()
        }

    @Test
    fun a_refused_alarm_keeps_the_reminder_and_reports_the_failure() =
        runBlocking {
            sync.result = SyncResult.Failed

            val result = createReminder.create(SPOTIFY, FUTURE_DATE, FUTURE_TIME)

            assertThat(
                result,
            ).isEqualTo(
                CreateReminderResult.Created(
                    ITEM_ID,
                    navigationWarning = false,
                    scheduleFailed = true,
                    firstReminder = true,
                ),
            )
            assertThat(storedCount()).isEqualTo(1)
        }

    @Test
    fun a_rejected_form_schedules_nothing() =
        runBlocking {
            createReminder.create("not a link", FUTURE_DATE, FUTURE_TIME)

            assertThat(sync.synced).isEmpty()
        }

    @Test
    fun only_the_reminder_saved_into_an_empty_list_is_reported_as_the_first() =
        runBlocking {
            saveExisting("https://open.spotify.com/track/9")

            val result = createReminder.create(SPOTIFY, FUTURE_DATE, FUTURE_TIME)

            assertThat((result as CreateReminderResult.Created).firstReminder).isFalse()
        }

    @Test
    fun a_navigation_path_is_saved_and_asks_the_screen_for_a_warning() =
        runBlocking {
            val result = createReminder.create("https://open.spotify.com/", FUTURE_DATE, FUTURE_TIME)

            assertThat(
                result,
            ).isEqualTo(CreateReminderResult.Created(ITEM_ID, navigationWarning = true, firstReminder = true))
        }

    @Test
    fun an_unknown_host_asks_for_confirmation_and_saves_nothing_until_confirmed() =
        runBlocking {
            val url = "https://example.com/song"

            val asked = createReminder.create(url, FUTURE_DATE, FUTURE_TIME)

            assertThat(asked).isEqualTo(CreateReminderResult.NeedsDomainConfirmation(url, "example.com"))
            assertThat(storedCount()).isEqualTo(0)

            val confirmed = createReminder.create(url, FUTURE_DATE, FUTURE_TIME, FormChoices(unknownDomain = true))

            assertThat(
                confirmed,
            ).isEqualTo(CreateReminderResult.Created(ITEM_ID, navigationWarning = false, firstReminder = true))
            assertThat(storedCount()).isEqualTo(1)
        }

    @Test
    fun an_empty_link_is_rejected_with_link_required() =
        runBlocking {
            val result = createReminder.create("   ", FUTURE_DATE, FUTURE_TIME)

            assertThat(result).isEqualTo(CreateReminderResult.Rejected(link = UrlError.LinkRequired, schedule = null))
            assertThat(UrlError.LinkRequired.code).isEqualTo("link_required")
            assertThat(storedCount()).isEqualTo(0)
        }

    @Test
    fun text_that_is_not_a_link_is_rejected_with_invalid_url() =
        runBlocking {
            val result =
                createReminder.create(
                    "javascript:alert(1)",
                    FUTURE_DATE,
                    FUTURE_TIME,
                    FormChoices(unknownDomain = true),
                )

            assertThat(result).isEqualTo(CreateReminderResult.Rejected(link = UrlError.InvalidUrl, schedule = null))
            assertThat(storedCount()).isEqualTo(0)
        }

    @Test
    fun a_past_date_is_rejected_with_past_date() =
        runBlocking {
            val result = createReminder.create(SPOTIFY, LocalDate.parse("2026-11-14"), FUTURE_TIME)

            assertThat(result)
                .isEqualTo(CreateReminderResult.Rejected(link = null, schedule = ScheduleError.PastDate))
            assertThat(storedCount()).isEqualTo(0)
        }

    @Test
    fun a_link_error_and_a_schedule_error_are_reported_together() =
        runBlocking {
            val result = createReminder.create("not a link", null, FUTURE_TIME)

            assertThat(result)
                .isEqualTo(CreateReminderResult.Rejected(UrlError.InvalidUrl, ScheduleError.DateRequired))
        }

    @Test
    fun an_unknown_host_is_not_confirmed_while_the_schedule_is_invalid() =
        runBlocking {
            val result = createReminder.create("https://example.com/song", null, FUTURE_TIME)

            assertThat(result)
                .isEqualTo(CreateReminderResult.Rejected(link = null, schedule = ScheduleError.DateRequired))
        }

    @Test
    fun a_storage_failure_is_reported_and_keeps_nothing() =
        runBlocking {
            database.openHelper.writableDatabase.execSQL(
                "CREATE TRIGGER reject_reminder BEFORE INSERT ON reminders " +
                    "BEGIN SELECT RAISE(ABORT, 'rejected'); END",
            )

            val result = createReminder.create(SPOTIFY, FUTURE_DATE, FUTURE_TIME)

            assertThat(result).isEqualTo(CreateReminderResult.StorageFailed)
            assertThat(database.itemDao().find(ITEM_ID)).isNull()
        }

    @Test
    fun an_equivalent_saved_link_stores_nothing_and_names_the_existing_reminder() =
        runBlocking {
            saveExisting("https://open.spotify.com/track/1?si=abc")

            val result = createReminder.create(" HTTPS://OPEN.Spotify.com/track/1?si=abc ", FUTURE_DATE, FUTURE_TIME)

            assertThat(result).isEqualTo(CreateReminderResult.DuplicateFound(EXISTING_ID))
            assertThat(storedCount()).isEqualTo(1)
        }

    @Test
    fun saving_anyway_creates_a_second_reminder_for_the_same_content() =
        runBlocking {
            saveExisting(SPOTIFY)

            val result = createReminder.create(SPOTIFY, FUTURE_DATE, FUTURE_TIME, FormChoices(duplicate = true))

            assertThat(result).isEqualTo(CreateReminderResult.Created(ITEM_ID, navigationWarning = false))
            assertThat(storedCount()).isEqualTo(2)
        }

    @Test
    fun a_link_that_differs_in_the_path_the_parameters_or_the_fragment_is_not_a_duplicate() =
        runBlocking {
            saveExisting("https://open.spotify.com/track/1?si=abc#t=1")

            val result = createReminder.create("https://open.spotify.com/track/1?si=abc#t=2", FUTURE_DATE, FUTURE_TIME)

            assertThat(result).isEqualTo(CreateReminderResult.Created(ITEM_ID, navigationWarning = false))
        }

    @Test
    fun a_duplicate_is_reported_before_an_unknown_host_is_confirmed() =
        runBlocking {
            val url = "https://example.com/song"
            saveExisting(url)

            val result = createReminder.create(url, FUTURE_DATE, FUTURE_TIME)

            assertThat(result).isEqualTo(CreateReminderResult.DuplicateFound(EXISTING_ID))
        }

    @Test
    fun an_invalid_form_reports_its_errors_instead_of_the_duplicate() =
        runBlocking {
            saveExisting(SPOTIFY)

            val result = createReminder.create(SPOTIFY, LocalDate.parse("2026-11-14"), FUTURE_TIME)

            assertThat(result)
                .isEqualTo(CreateReminderResult.Rejected(link = null, schedule = ScheduleError.PastDate))
        }

    @Test
    fun the_name_type_and_notes_are_stored_without_surrounding_spaces() =
        runBlocking {
            val typed = ItemDetails("  Kind of Blue ", ContentType.ALBUM, "\nSide B first\n")

            createReminder.create(SPOTIFY, FUTURE_DATE, FUTURE_TIME, FormChoices(details = typed))

            val item = requireNotNull(database.itemDao().find(ITEM_ID))
            assertThat(item.title).isEqualTo("Kind of Blue")
            assertThat(item.contentType).isEqualTo(ContentType.ALBUM)
            assertThat(item.notes).isEqualTo("Side B first")
        }

    @Test
    fun a_blank_name_and_blank_notes_are_stored_as_absent() =
        runBlocking {
            val typed = ItemDetails(title = "   ", notes = "\n")

            createReminder.create(SPOTIFY, FUTURE_DATE, FUTURE_TIME, FormChoices(details = typed))

            val item = requireNotNull(database.itemDao().find(ITEM_ID))
            assertThat(item.title).isNull()
            assertThat(item.contentType).isNull()
            assertThat(item.notes).isNull()
        }

    private suspend fun saveExisting(url: String) {
        val existing =
            Reminders(
                database,
                Items(database, clock, IdGenerator { EXISTING_ID }),
                clock,
                IdGenerator { "unused-rule" },
            )
        existing.createWithItem(url, LocalDateTime.of(FUTURE_DATE, FUTURE_TIME), zone)
    }

    private suspend fun storedCount(): Int = reminders.observeAll().first().size

    private companion object {
        const val ITEM_ID = "00000000-0000-4000-8000-000000000001"
        const val EXISTING_ID = "00000000-0000-4000-8000-000000000002"
        const val SPOTIFY = "https://open.spotify.com/track/1"
        val FUTURE_DATE: LocalDate = LocalDate.parse("2026-11-20")
        val FUTURE_TIME: LocalTime = LocalTime.parse("09:00")
    }
}

private const val CREATE_TEST_SDK = 35
