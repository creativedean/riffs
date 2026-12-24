// SPDX-License-Identifier: AGPL-3.0-or-later

package io.github.creativedean.riffs.ui.postpone

import androidx.lifecycle.SavedStateHandle
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.google.common.truth.Truth.assertThat
import io.github.creativedean.riffs.IdGenerator
import io.github.creativedean.riffs.capture.PostponeReminder
import io.github.creativedean.riffs.database.RiffsDatabase
import io.github.creativedean.riffs.items.Items
import io.github.creativedean.riffs.reminders.FirstReminderSchedule
import io.github.creativedean.riffs.reminders.Reminders
import io.github.creativedean.riffs.reminders.ScheduleError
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
@Config(sdk = [POSTPONE_VIEW_MODEL_TEST_SDK])
class PostponeViewModelTest {
    private lateinit var database: RiffsDatabase
    private lateinit var reminders: Reminders
    private val sync = RecordingSync()
    private val zone = ZoneId.of("Europe/Lisbon")
    private val clock = Clock.fixed(Instant.parse("2026-11-15T09:00:00Z"), zone)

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
    }

    @After
    fun tearDown() {
        database.close()
        Dispatchers.resetMain()
    }

    private fun viewModel() =
        PostponeViewModel(
            SavedStateHandle(mapOf(ITEM_ID_ARGUMENT to ITEM_ID)),
            PostponeReminder(FirstReminderSchedule(clock), reminders, clock, sync),
            clock,
            LocalTime.parse("09:00"),
        )

    private suspend fun stored() = reminders.createWithItem(LINK, LocalDateTime.parse("2026-11-20T18:30"), zone)

    @Test
    fun the_quick_options_follow_the_clock() {
        val options = viewModel().uiState.value.options

        assertThat(options.laterToday).isEqualTo(LocalDateTime.parse("2026-11-15T12:00"))
        assertThat(options.tomorrow).isEqualTo(LocalDateTime.parse("2026-11-16T09:00"))
        assertThat(options.inSevenDays).isEqualTo(LocalDateTime.parse("2026-11-22T09:00"))
    }

    @Test
    fun a_quick_option_applies_at_once() =
        runBlocking {
            stored()
            val model = viewModel()

            model.choose(model.uiState.value.options.tomorrow)

            assertThat(model.uiState.first { it.done }.done).isTrue()
            val reminder = requireNotNull(reminders.find(ITEM_ID))
            assertThat(reminder.effectiveLocal).isEqualTo(LocalDateTime.parse("2026-11-16T09:00"))
            assertThat(reminder.isPostponed).isTrue()
        }

    @Test
    fun a_custom_date_is_applied_only_after_it_is_confirmed() =
        runBlocking {
            stored()
            val model = viewModel()

            model.onDateChange(LocalDate.parse("2026-11-25"))
            model.onTimeChange(LocalTime.parse("18:30"))
            assertThat(requireNotNull(reminders.find(ITEM_ID)).isPostponed).isFalse()
            model.confirm()

            assertThat(model.uiState.first { it.done }.done).isTrue()
            assertThat(requireNotNull(reminders.find(ITEM_ID)).effectiveLocal)
                .isEqualTo(LocalDateTime.parse("2026-11-25T18:30"))
        }

    @Test
    fun a_past_custom_date_shows_past_date_and_stores_nothing() =
        runBlocking {
            stored()
            val model = viewModel()

            model.onDateChange(LocalDate.parse("2026-11-10"))
            model.confirm()

            val state = model.uiState.value
            assertThat(state.scheduleError).isEqualTo(ScheduleError.PastDate)
            assertThat(state.done).isFalse()
            assertThat(requireNotNull(reminders.find(ITEM_ID)).isPostponed).isFalse()
        }

    @Test
    fun choosing_a_new_date_clears_the_past_date_message() {
        val model = viewModel()
        model.onDateChange(LocalDate.parse("2026-11-10"))
        model.confirm()

        model.onDateChange(LocalDate.parse("2026-11-25"))

        assertThat(model.uiState.value.scheduleError).isNull()
    }

    @Test
    fun an_item_that_is_gone_leaves_the_screen() =
        runBlocking {
            val model = viewModel()

            model.choose(model.uiState.value.options.tomorrow)

            assertThat(model.uiState.first { it.gone }.gone).isTrue()
        }

    @Test
    fun done_can_be_acknowledged_once() =
        runBlocking {
            stored()
            val model = viewModel()
            model.choose(model.uiState.value.options.tomorrow)
            model.uiState.first { it.done }

            model.onDoneHandled()

            assertThat(model.uiState.value.done).isFalse()
        }

    private companion object {
        const val ITEM_ID = "00000000-0000-4000-8000-000000000001"
        const val LINK = "https://open.spotify.com/track/1"
    }
}

private const val POSTPONE_VIEW_MODEL_TEST_SDK = 35
