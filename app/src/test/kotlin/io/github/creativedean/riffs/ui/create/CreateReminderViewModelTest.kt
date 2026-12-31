// SPDX-License-Identifier: AGPL-3.0-or-later

package io.github.creativedean.riffs.ui.create

import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.google.common.truth.Truth.assertThat
import io.github.creativedean.riffs.IdGenerator
import io.github.creativedean.riffs.capture.Capture
import io.github.creativedean.riffs.capture.CreateReminder
import io.github.creativedean.riffs.capture.MAX_LINK_BYTES
import io.github.creativedean.riffs.capture.UrlError
import io.github.creativedean.riffs.database.RiffsDatabase
import io.github.creativedean.riffs.items.ContentType
import io.github.creativedean.riffs.items.ItemDetails
import io.github.creativedean.riffs.items.Items
import io.github.creativedean.riffs.recurrence.Frequency
import io.github.creativedean.riffs.recurrence.RecurrenceChoice
import io.github.creativedean.riffs.reminders.FirstReminderSchedule
import io.github.creativedean.riffs.reminders.Reminders
import io.github.creativedean.riffs.reminders.ScheduleError
import io.github.creativedean.riffs.schedule.RecordingSync
import io.github.creativedean.riffs.ui.Destination
import io.github.creativedean.riffs.ui.ScreenStores
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.time.Clock
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [VIEW_MODEL_TEST_SDK])
class CreateReminderViewModelTest {
    private lateinit var database: RiffsDatabase
    private lateinit var reminders: Reminders
    private lateinit var viewModel: CreateReminderViewModel
    private val zone = ZoneId.of("Europe/Lisbon")
    private val clock = Clock.fixed(Instant.parse("2026-11-15T09:00:00Z"), zone)
    private var idGeneratorFails = false
    private var notificationsOn = false
    private var permissionRequests = 0
    private var recording: Job = Job().apply { complete() }

    @Before
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
        database =
            Room
                .inMemoryDatabaseBuilder(
                    ApplicationProvider.getApplicationContext(),
                    RiffsDatabase::class.java,
                ).build()
        reminders =
            Reminders(
                database,
                Items(database, clock, IdGenerator { if (idGeneratorFails) error("boom") else ITEM_ID }),
                clock,
                IdGenerator { "unused-rule" },
            )
        viewModel = newViewModel()
    }

    private fun newViewModel(): CreateReminderViewModel {
        val schedule = FirstReminderSchedule(clock)
        return CreateReminderViewModel(
            createReminder = CreateReminder(Capture(), schedule, reminders, clock, RecordingSync()),
            schedule = schedule,
            defaultReminderTime = LocalTime.parse("09:00"),
            notificationsEnabled = { notificationsOn },
            recordPermissionRequest = {
                recording.join()
                permissionRequests++
            },
        )
    }

    @After
    fun tearDown() {
        database.close()
        Dispatchers.resetMain()
    }

    @Test
    fun the_form_starts_empty_with_the_first_reminder_on_the_next_default_time() {
        val state = viewModel.uiState.value

        assertThat(state.link).isEmpty()
        // The clock is exactly 09:00, so the default time has not passed yet: today is offered.
        assertThat(state.date).isEqualTo(LocalDate.parse("2026-11-15"))
        assertThat(state.time).isEqualTo(LocalTime.parse("09:00"))
        assertThat(state.linkError).isNull()
        assertThat(state.scheduleError).isNull()
        assertThat(state.saving).isFalse()
        assertThat(state.createdItemId).isNull()
    }

    @Test
    fun saving_a_valid_link_reports_the_new_item_and_stores_one_reminder() =
        runBlocking {
            viewModel.onLinkChange(SPOTIFY)

            viewModel.save()

            val state = viewModel.uiState.first { it.createdItemId != null }
            assertThat(state.createdItemId).isEqualTo(ITEM_ID)
            assertThat(state.saving).isFalse()
            assertThat(reminders.observeAll().first()).hasSize(1)
        }

    @Test
    fun an_empty_link_shows_link_required_and_keeps_what_was_typed() =
        runBlocking {
            viewModel.onDateChange(LocalDate.parse("2026-11-20"))

            viewModel.save()

            val state = viewModel.uiState.value
            assertThat(state.linkError).isEqualTo(UrlError.LinkRequired)
            assertThat(state.date).isEqualTo(LocalDate.parse("2026-11-20"))
            assertThat(state.saving).isFalse()
            assertThat(reminders.observeAll().first()).isEmpty()
        }

    @Test
    fun an_invalid_link_keeps_the_text_and_shows_invalid_url_until_it_is_edited() {
        viewModel.onLinkChange("not a link")

        viewModel.save()

        assertThat(viewModel.uiState.value.link).isEqualTo("not a link")
        assertThat(viewModel.uiState.value.linkError).isEqualTo(UrlError.InvalidUrl)

        viewModel.onLinkChange("not a link!")

        assertThat(viewModel.uiState.value.linkError).isNull()
    }

    @Test
    fun a_link_above_64_kib_shows_invalid_url_and_does_not_save() =
        runBlocking {
            val oversized = "https://open.spotify.com/track/" + "a".repeat(MAX_LINK_BYTES)
            viewModel.onDateChange(LocalDate.parse("2026-11-20"))
            viewModel.onLinkChange(oversized)

            viewModel.save()

            val state = viewModel.uiState.value
            assertThat(state.linkError).isEqualTo(UrlError.InvalidUrl)
            assertThat(state.link).isEqualTo(oversized)
            assertThat(reminders.observeAll().first()).isEmpty()
        }

    @Test
    fun a_past_date_shows_past_date_and_a_missing_date_shows_date_required() {
        viewModel.onLinkChange(SPOTIFY)
        viewModel.onDateChange(LocalDate.parse("2026-11-14"))

        viewModel.save()

        assertThat(viewModel.uiState.value.scheduleError).isEqualTo(ScheduleError.PastDate)

        viewModel.onDateChange(null)
        viewModel.save()

        assertThat(viewModel.uiState.value.scheduleError).isEqualTo(ScheduleError.DateRequired)
    }

    @Test
    fun a_navigation_path_shows_a_non_blocking_warning_and_can_still_be_saved() =
        runBlocking {
            viewModel.onLinkChange("https://open.spotify.com/")

            assertThat(viewModel.uiState.value.navigationWarning).isTrue()

            viewModel.save()

            assertThat(viewModel.uiState.first { it.createdItemId != null }.createdItemId).isEqualTo(ITEM_ID)
        }

    @Test
    fun a_content_link_shows_no_navigation_warning() {
        viewModel.onLinkChange(SPOTIFY)

        assertThat(viewModel.uiState.value.navigationWarning).isFalse()
    }

    @Test
    fun an_unknown_host_asks_for_confirmation_and_saves_only_after_it() =
        runBlocking {
            viewModel.onLinkChange("https://example.com/song")

            viewModel.save()

            assertThat(viewModel.uiState.first { it.unknownHost != null }.unknownHost).isEqualTo("example.com")
            assertThat(reminders.observeAll().first()).isEmpty()

            viewModel.confirmUnknownHost()

            val state = viewModel.uiState.first { it.createdItemId != null }
            assertThat(state.unknownHost).isNull()
            assertThat(reminders.observeAll().first()).hasSize(1)
        }

    @Test
    fun cancelling_the_unknown_host_confirmation_keeps_the_form_and_saves_nothing() =
        runBlocking {
            viewModel.onLinkChange("https://example.com/song")
            viewModel.save()

            viewModel.dismissUnknownHost()

            val state = viewModel.uiState.value
            assertThat(state.unknownHost).isNull()
            assertThat(state.link).isEqualTo("https://example.com/song")
            assertThat(reminders.observeAll().first()).isEmpty()
        }

    @Test
    fun the_confirmation_is_asked_again_for_the_next_save() =
        runBlocking {
            viewModel.onLinkChange("https://example.com/song")
            viewModel.save()
            viewModel.uiState.first { it.unknownHost != null }
            viewModel.dismissUnknownHost()

            viewModel.save()

            assertThat(viewModel.uiState.first { it.unknownHost != null }.unknownHost).isEqualTo("example.com")
        }

    @Test
    fun a_storage_failure_keeps_the_form_and_reports_it() =
        runBlocking {
            database.openHelper.writableDatabase.execSQL(
                "CREATE TRIGGER reject_reminder BEFORE INSERT ON reminders " +
                    "BEGIN SELECT RAISE(ABORT, 'rejected'); END",
            )
            viewModel.onLinkChange(SPOTIFY)

            viewModel.save()

            val state = viewModel.uiState.first { it.storageFailed }
            assertThat(state.link).isEqualTo(SPOTIFY)
            assertThat(state.saving).isFalse()
            assertThat(state.createdItemId).isNull()
        }

    @Test
    fun an_unexpected_failure_while_saving_frees_the_button_and_reports_it() =
        runBlocking {
            viewModel.onLinkChange(SPOTIFY)
            idGeneratorFails = true

            viewModel.save()

            val state = viewModel.uiState.first { it.storageFailed }
            assertThat(state.saving).isFalse()
            assertThat(state.createdItemId).isNull()
            assertThat(state.link).isEqualTo(SPOTIFY)
        }

    @Test
    fun editing_a_field_clears_the_storage_failure() =
        runBlocking {
            database.openHelper.writableDatabase.execSQL(
                "CREATE TRIGGER reject_reminder BEFORE INSERT ON reminders " +
                    "BEGIN SELECT RAISE(ABORT, 'rejected'); END",
            )
            viewModel.onLinkChange(SPOTIFY)
            viewModel.save()
            viewModel.uiState.first { it.storageFailed }

            viewModel.onTimeChange(LocalTime.parse("10:00"))

            assertThat(viewModel.uiState.value.storageFailed).isFalse()
        }

    @Test
    fun the_repeat_choice_starts_as_not_repeating_and_follows_the_pick() {
        assertThat(viewModel.uiState.value.recurrence).isEqualTo(RecurrenceChoice.NONE)

        viewModel.onRecurrenceChange(RecurrenceChoice.WEEKLY)

        assertThat(viewModel.uiState.value.recurrence).isEqualTo(RecurrenceChoice.WEEKLY)
    }

    @Test
    fun the_first_reminder_asks_for_notifications_when_they_are_off_and_keeps_the_created_item() =
        runBlocking {
            viewModel.onLinkChange(SPOTIFY)

            viewModel.save()

            val state = viewModel.uiState.first { it.createdItemId != null }
            assertThat(state.askNotifications).isTrue()
            assertThat(state.createdItemId).isEqualTo(ITEM_ID)
        }

    @Test
    fun answering_the_notification_rationale_clears_the_request_only() =
        runBlocking {
            viewModel.onLinkChange(SPOTIFY)
            viewModel.save()
            viewModel.uiState.first { it.createdItemId != null }

            viewModel.onNotificationsAnswered()

            assertThat(viewModel.uiState.value.askNotifications).isFalse()
            assertThat(viewModel.uiState.value.createdItemId).isEqualTo(ITEM_ID)
        }

    @Test
    fun the_first_reminder_does_not_ask_when_notifications_are_already_on() =
        runBlocking {
            notificationsOn = true
            viewModel.onLinkChange(SPOTIFY)

            viewModel.save()

            assertThat(viewModel.uiState.first { it.createdItemId != null }.askNotifications).isFalse()
        }

    @Test
    fun a_later_reminder_does_not_ask_again() =
        runBlocking {
            saveExisting(SPOTIFY)
            viewModel.onLinkChange("https://open.spotify.com/track/2")

            viewModel.save()

            assertThat(viewModel.uiState.first { it.createdItemId != null }.askNotifications).isFalse()
        }

    @Test
    fun the_created_item_is_consumed_once_the_screen_has_navigated() =
        runBlocking {
            viewModel.onLinkChange(SPOTIFY)
            viewModel.save()
            viewModel.uiState.first { it.createdItemId != null }

            viewModel.onCreatedHandled()

            assertThat(viewModel.uiState.value.createdItemId).isNull()
        }

    @Test
    fun an_equivalent_saved_link_shows_the_warning_keeps_the_form_and_stores_nothing() =
        runBlocking {
            saveExisting(SPOTIFY)
            viewModel.onLinkChange(" HTTPS://open.spotify.com/track/1")

            viewModel.save()

            val state = viewModel.uiState.first { it.duplicateOf != null }
            assertThat(state.duplicateOf).isEqualTo(EXISTING_ID)
            assertThat(state.link).isEqualTo(" HTTPS://open.spotify.com/track/1")
            assertThat(state.saving).isFalse()
            assertThat(state.createdItemId).isNull()
            assertThat(reminders.observeAll().first()).hasSize(1)
        }

    @Test
    fun saving_anyway_stores_the_second_reminder() =
        runBlocking {
            saveExisting(SPOTIFY)
            viewModel.onLinkChange(SPOTIFY)
            viewModel.save()
            viewModel.uiState.first { it.duplicateOf != null }

            viewModel.save()

            val state = viewModel.uiState.first { it.createdItemId != null }
            assertThat(state.createdItemId).isEqualTo(ITEM_ID)
            assertThat(state.duplicateOf).isNull()
            assertThat(reminders.observeAll().first()).hasSize(2)
        }

    @Test
    fun tapping_save_again_while_the_warning_is_shown_saves_anyway() =
        runBlocking {
            saveExisting(SPOTIFY)
            viewModel.onLinkChange(SPOTIFY)
            viewModel.save()
            viewModel.uiState.first { it.duplicateOf != null }

            viewModel.save()

            viewModel.uiState.first { it.createdItemId != null }
            assertThat(reminders.observeAll().first()).hasSize(2)
        }

    @Test
    fun changing_the_link_clears_the_warning_and_asks_again_for_the_next_duplicate() =
        runBlocking {
            saveExisting(SPOTIFY)
            viewModel.onLinkChange(SPOTIFY)
            viewModel.save()
            viewModel.uiState.first { it.duplicateOf != null }

            viewModel.onLinkChange("$SPOTIFY ")

            assertThat(viewModel.uiState.value.duplicateOf).isNull()
            viewModel.save()
            assertThat(viewModel.uiState.first { it.duplicateOf != null }.createdItemId).isNull()
        }

    @Test
    fun saving_anyway_an_unknown_host_still_asks_for_its_confirmation_once() =
        runBlocking {
            val url = "https://example.com/song"
            saveExisting(url)
            viewModel.onLinkChange(url)
            viewModel.save()
            viewModel.uiState.first { it.duplicateOf != null }

            viewModel.save()
            viewModel.uiState.first { it.unknownHost != null }
            viewModel.confirmUnknownHost()

            viewModel.uiState.first { it.createdItemId != null }
            assertThat(reminders.observeAll().first()).hasSize(2)
        }

    @Test
    fun saving_stores_the_picked_repeat() =
        runBlocking {
            viewModel.onLinkChange(SPOTIFY)
            viewModel.onRecurrenceChange(RecurrenceChoice.DAILY)

            viewModel.save()

            viewModel.uiState.first { it.createdItemId != null }
            assertThat(reminders.observeDetail(ITEM_ID).first()?.frequency).isEqualTo(Frequency.DAILY)
        }

    @Test
    fun saving_stores_the_name_type_and_notes() =
        runBlocking {
            viewModel.onLinkChange(SPOTIFY)
            viewModel.onDetailsChange(ItemDetails("Kind of Blue", ContentType.ALBUM, "Side B"))

            viewModel.save()

            viewModel.uiState.first { it.createdItemId != null }
            val stored = requireNotNull(reminders.observeDetail(ITEM_ID).first())
            assertThat(stored.title).isEqualTo("Kind of Blue")
            assertThat(stored.contentType).isEqualTo(ContentType.ALBUM)
            assertThat(stored.notes).isEqualTo("Side B")
        }

    private suspend fun saveExisting(url: String) {
        val existing =
            Reminders(
                database,
                Items(database, clock, IdGenerator { EXISTING_ID }),
                clock,
                IdGenerator { "unused-rule" },
            )
        existing.createWithItem(url, java.time.LocalDateTime.parse("2026-11-20T09:00"), zone)
    }

    @Test
    fun the_permission_request_is_recorded_only_when_the_system_was_asked() {
        viewModel.onNotificationsAnswered()
        assertThat(permissionRequests).isEqualTo(0)

        viewModel.onNotificationsAnswered(promptShown = true)

        assertThat(permissionRequests).isEqualTo(1)
    }

    @Test
    fun the_permission_request_is_recorded_even_when_the_screen_is_left_before_the_write_ends() {
        val write = Job()
        recording = write
        val screens = ScreenStores()
        val factory = viewModelFactory { initializer { newViewModel() } }
        val screen = ViewModelProvider(screens.ownerAt(1, Destination.Create), factory)

        screen[CreateReminderViewModel::class.java].onNotificationsAnswered(promptShown = true)
        screens.reconcile(listOf(Destination.Reminders, Destination.Detail(ITEM_ID)))
        write.complete()

        assertThat(permissionRequests).isEqualTo(1)
    }

    private companion object {
        const val ITEM_ID = "00000000-0000-4000-8000-000000000001"
        const val EXISTING_ID = "00000000-0000-4000-8000-000000000002"
        const val SPOTIFY = "https://open.spotify.com/track/1"
    }
}

private const val VIEW_MODEL_TEST_SDK = 35
