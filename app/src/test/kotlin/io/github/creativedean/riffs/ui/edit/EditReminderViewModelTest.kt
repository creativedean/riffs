// SPDX-License-Identifier: AGPL-3.0-or-later

package io.github.creativedean.riffs.ui.edit

import androidx.lifecycle.SavedStateHandle
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.google.common.truth.Truth.assertThat
import io.github.creativedean.riffs.IdGenerator
import io.github.creativedean.riffs.capture.Capture
import io.github.creativedean.riffs.capture.EditReminder
import io.github.creativedean.riffs.capture.UrlError
import io.github.creativedean.riffs.database.RiffsDatabase
import io.github.creativedean.riffs.items.ContentType
import io.github.creativedean.riffs.items.ItemDetails
import io.github.creativedean.riffs.items.ItemEntity
import io.github.creativedean.riffs.items.ItemStatus
import io.github.creativedean.riffs.items.Items
import io.github.creativedean.riffs.recurrence.RecurrenceChoice
import io.github.creativedean.riffs.reminders.FirstReminderSchedule
import io.github.creativedean.riffs.reminders.ReminderEntity
import io.github.creativedean.riffs.reminders.Reminders
import io.github.creativedean.riffs.reminders.ScheduleError
import io.github.creativedean.riffs.reminders.readRules
import io.github.creativedean.riffs.schedule.RecordingSync
import io.github.creativedean.riffs.ui.ITEM_ID_ARGUMENT
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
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
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [EDIT_VIEW_MODEL_TEST_SDK])
class EditReminderViewModelTest {
    private lateinit var database: RiffsDatabase
    private lateinit var reminders: Reminders
    private lateinit var editReminder: EditReminder
    private val zone = ZoneId.of("Europe/Lisbon")
    private val fixed = Clock.fixed(Instant.parse("2026-11-15T09:00:00Z"), zone)
    private var clockFails = false
    private val clock =
        object : Clock() {
            override fun getZone(): ZoneId = fixed.zone

            override fun withZone(zone: ZoneId): Clock = fixed.withZone(zone)

            override fun instant(): Instant = if (clockFails) error("boom") else fixed.instant()
        }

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
            Reminders(database, Items(database, clock, IdGenerator { ITEM_ID }), clock, IdGenerator { "unused-rule" })
        editReminder = EditReminder(Capture(), FirstReminderSchedule(clock), reminders, clock, RecordingSync())
    }

    @After
    fun tearDown() {
        database.close()
        Dispatchers.resetMain()
    }

    private fun viewModel(itemId: String = ITEM_ID) =
        EditReminderViewModel(arguments(itemId), editReminder, reminders, LocalTime.parse("09:00"))

    /** The form loads from Room on another thread, so wait for it before touching the form. */
    private suspend fun loaded(itemId: String = ITEM_ID): EditReminderViewModel =
        viewModel(itemId).also { model -> model.uiState.first { it.status != EditStatus.LOADING } }

    private suspend fun stored() = reminders.createWithItem(SPOTIFY, LocalDateTime.parse("2026-11-20T18:30"), zone)

    @Test
    fun the_form_opens_filled_with_the_stored_link_date_and_time() =
        runBlocking {
            stored()

            val form = loaded().uiState.value

            assertThat(form.status).isEqualTo(EditStatus.READY)
            assertThat(form.form.link).isEqualTo(SPOTIFY)
            assertThat(form.form.date).isEqualTo(LocalDate.parse("2026-11-20"))
            assertThat(form.form.time).isEqualTo(LocalTime.parse("18:30"))
            assertThat(form.saved).isFalse()
        }

    @Test
    fun an_item_that_does_not_exist_leaves_the_screen() =
        runBlocking {
            assertThat(loaded("missing").uiState.value.status).isEqualTo(EditStatus.GONE)
        }

    @Test
    fun the_repeat_choice_follows_the_pick() =
        runBlocking {
            stored()
            val model = loaded()

            model.onRecurrenceChange(RecurrenceChoice.DAILY)

            assertThat(model.uiState.value.form.recurrence).isEqualTo(RecurrenceChoice.DAILY)
        }

    @Test
    fun saving_the_new_schedule_stores_it_and_reports_the_edit_as_saved() =
        runBlocking {
            stored()
            val model = loaded()

            model.onDateChange(LocalDate.parse("2026-12-24"))
            model.onTimeChange(LocalTime.parse("21:00"))
            model.save()

            model.uiState.first { it.saved }
            assertThat(model.uiState.value.form.saving).isFalse()
            assertThat(requireNotNull(reminders.find(ITEM_ID)).effectiveLocal)
                .isEqualTo(LocalDateTime.parse("2026-12-24T21:00"))
            model.onSavedHandled()
            assertThat(model.uiState.value.saved).isFalse()
        }

    @Test
    fun the_form_opens_with_the_stored_name_type_and_notes_and_saves_the_changes() =
        runBlocking {
            val details = ItemDetails("Kind of Blue", ContentType.ALBUM, "Side B")
            reminders.createWithItem(SPOTIFY, LocalDateTime.parse("2026-11-20T18:30"), zone, details = details)
            val model = loaded()
            assertThat(model.uiState.value.form.details).isEqualTo(details)

            model.onDetailsChange(details.copy(notes = "Side A"))
            model.save()

            model.uiState.first { it.saved }
            val stored = requireNotNull(reminders.observeDetail(ITEM_ID).first())
            assertThat(stored.title).isEqualTo("Kind of Blue")
            assertThat(stored.notes).isEqualTo("Side A")
        }

    @Test
    fun an_invalid_link_keeps_the_text_shows_invalid_url_and_stores_nothing() =
        runBlocking {
            stored()
            val model = loaded()

            model.onLinkChange("not a link")
            model.save()

            model.uiState.first { it.form.linkError != null }
            assertThat(model.uiState.value.form.link).isEqualTo("not a link")
            assertThat(model.uiState.value.form.linkError).isEqualTo(UrlError.InvalidUrl)
            assertThat(model.uiState.value.saved).isFalse()
            model.onLinkChange("not a link!")
            assertThat(model.uiState.value.form.linkError).isNull()
            assertThat(requireNotNull(database.itemDao().find(ITEM_ID)).url).isEqualTo(SPOTIFY)
        }

    @Test
    fun a_past_date_shows_past_date_until_the_date_is_changed() =
        runBlocking {
            stored()
            val model = loaded()

            model.onDateChange(LocalDate.parse("2026-11-14"))
            model.save()

            model.uiState.first { it.form.scheduleError != null }
            assertThat(model.uiState.value.form.scheduleError).isEqualTo(ScheduleError.PastDate)
            model.onDateChange(LocalDate.parse("2026-11-16"))
            assertThat(model.uiState.value.form.scheduleError).isNull()
        }

    @Test
    fun an_unknown_host_asks_first_and_saves_only_after_the_confirmation() =
        runBlocking {
            stored()
            val model = loaded()
            model.onLinkChange("https://example.com/song")

            model.save()

            model.uiState.first { it.form.unknownHost != null }
            assertThat(model.uiState.value.form.unknownHost).isEqualTo("example.com")
            assertThat(model.uiState.value.saved).isFalse()
            model.confirmUnknownHost()
            model.uiState.first { it.saved }
            assertThat(requireNotNull(database.itemDao().find(ITEM_ID)).url).isEqualTo("https://example.com/song")
        }

    @Test
    fun cancelling_the_unknown_host_prompt_keeps_the_form_and_stores_nothing() =
        runBlocking {
            stored()
            val model = loaded()
            model.onLinkChange("https://example.com/song")
            model.save()
            model.uiState.first { it.form.unknownHost != null }

            model.dismissUnknownHost()

            assertThat(model.uiState.value.form.unknownHost).isNull()
            assertThat(model.uiState.value.form.link).isEqualTo("https://example.com/song")
            assertThat(requireNotNull(database.itemDao().find(ITEM_ID)).url).isEqualTo(SPOTIFY)
        }

    @Test
    fun a_storage_failure_keeps_the_form_and_shows_the_error() =
        runBlocking {
            stored()
            database.openHelper.writableDatabase.execSQL(
                "CREATE TRIGGER reject_reminder BEFORE UPDATE ON reminders " +
                    "BEGIN SELECT RAISE(ABORT, 'rejected'); END",
            )
            val model = loaded()
            model.onDateChange(LocalDate.parse("2026-12-24"))

            model.save()

            model.uiState.first { it.form.storageFailed }
            assertThat(model.uiState.value.form.storageFailed).isTrue()
            assertThat(model.uiState.value.saved).isFalse()
            assertThat(model.uiState.value.form.date).isEqualTo(LocalDate.parse("2026-12-24"))
        }

    @Test
    fun an_unexpected_failure_while_saving_frees_the_button_and_reports_it() =
        runBlocking {
            stored()
            val model = loaded()
            model.onDateChange(LocalDate.parse("2026-12-24"))
            clockFails = true

            model.save()

            val form = model.uiState.first { it.form.storageFailed }.form
            assertThat(form.saving).isFalse()
            assertThat(model.uiState.value.saved).isFalse()
            assertThat(form.date).isEqualTo(LocalDate.parse("2026-12-24"))
        }

    @Test
    fun editing_to_an_equivalent_link_warns_then_saves_anyway() =
        runBlocking {
            stored()
            val other =
                Reminders(
                    database,
                    Items(database, clock, IdGenerator { OTHER_ID }),
                    clock,
                    IdGenerator { "unused-rule" },
                )
            other.createWithItem(BANDCAMP, LocalDateTime.parse("2026-11-20T09:00"), zone)
            val model = loaded()
            model.onLinkChange("HTTPS://artist.bandcamp.com/track/2")

            model.save()

            val warned = model.uiState.first { it.form.duplicateOf != null }
            assertThat(warned.form.duplicateOf).isEqualTo(OTHER_ID)
            assertThat(warned.form.link).isEqualTo("HTTPS://artist.bandcamp.com/track/2")
            assertThat(warned.saved).isFalse()
            assertThat(requireNotNull(database.itemDao().find(ITEM_ID)).url).isEqualTo(SPOTIFY)

            model.save()

            model.uiState.first { it.saved }
            assertThat(
                requireNotNull(database.itemDao().find(ITEM_ID)).url,
            ).isEqualTo("HTTPS://artist.bandcamp.com/track/2")
        }

    @Test
    fun a_postponed_reminder_opens_with_the_postponed_notice() =
        runBlocking {
            stored()
            reminders.postpone(ITEM_ID, LocalDateTime.parse("2026-11-25T09:00"), zone)

            assertThat(loaded().uiState.value.postponed).isTrue()
        }

    @Test
    fun a_reminder_that_is_not_postponed_shows_no_notice() =
        runBlocking {
            stored()

            assertThat(loaded().uiState.value.postponed).isFalse()
        }

    @Test
    fun a_completed_item_cannot_be_edited_and_the_form_does_not_open() =
        runBlocking {
            val now = clock.instant()
            database.itemDao().insert(ItemEntity(ITEM_ID, SPOTIFY, ItemStatus.COMPLETED, now, now))
            database.reminderDao().insert(ReminderEntity(ITEM_ID, null, null, zone, false, now, now, now))

            assertThat(loaded().uiState.value.status).isEqualTo(EditStatus.COMPLETED)
        }

    @Test
    fun a_storage_failure_while_loading_is_an_error() =
        runBlocking {
            stored()
            val failing =
                Reminders(
                    database,
                    Items(database, clock, IdGenerator { ITEM_ID }),
                    clock,
                    IdGenerator { "unused-rule" },
                )
            database.close()
            val model = EditReminderViewModel(arguments(ITEM_ID), editReminder, failing, LocalTime.parse("09:00"))

            model.uiState.first { it.status != EditStatus.LOADING }

            assertThat(model.uiState.value.status).isEqualTo(EditStatus.ERROR)
        }

    private suspend fun storedWeekly() {
        val local = LocalDateTime.parse("2026-11-20T18:30")
        val rule = RecurrenceChoice.WEEKLY.toRule(local.toLocalDate(), local.toLocalTime())
        reminders.createWithItem(SPOTIFY, local, zone, rule)
    }

    @Test
    fun the_form_opens_with_the_stored_repeat_and_saving_can_remove_it() =
        runBlocking {
            storedWeekly()
            val model = loaded()
            assertThat(model.uiState.value.form.recurrence).isEqualTo(RecurrenceChoice.WEEKLY)

            model.onRecurrenceChange(RecurrenceChoice.NONE)
            model.save()

            model.uiState.first { it.saved }
            assertThat(reminders.readRules()).isEmpty()
        }

    @Test
    fun the_rule_notice_follows_what_saving_would_do_to_the_repetition() =
        runBlocking {
            storedWeekly()
            val model = loaded()
            assertThat(model.uiState.value.changesRule).isFalse()

            model.onLinkChange(BANDCAMP)
            assertThat(model.uiState.value.changesRule).isFalse()

            model.onDateChange(LocalDate.parse("2026-11-21"))
            assertThat(model.uiState.value.changesRule).isTrue()

            model.onDateChange(LocalDate.parse("2026-11-20"))
            model.onRecurrenceChange(RecurrenceChoice.DAILY)
            assertThat(model.uiState.value.changesRule).isTrue()
        }

    @Test
    fun a_one_off_reminder_shows_the_rule_notice_only_once_a_repeat_is_picked() =
        runBlocking {
            stored()
            val model = loaded()

            model.onDateChange(LocalDate.parse("2026-12-24"))
            assertThat(model.uiState.value.changesRule).isFalse()

            model.onRecurrenceChange(RecurrenceChoice.DAILY)
            assertThat(model.uiState.value.changesRule).isTrue()
        }

    private companion object {
        const val ITEM_ID = "00000000-0000-4000-8000-000000000001"
        const val SPOTIFY = "https://open.spotify.com/track/1"
        const val BANDCAMP = "https://artist.bandcamp.com/track/2"
        const val OTHER_ID = "00000000-0000-4000-8000-000000000002"
    }
}

private const val EDIT_VIEW_MODEL_TEST_SDK = 35

private fun arguments(itemId: String) = SavedStateHandle(mapOf(ITEM_ID_ARGUMENT to itemId))
