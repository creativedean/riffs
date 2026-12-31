// SPDX-License-Identifier: AGPL-3.0-or-later

package io.github.creativedean.riffs.ui.detail

import androidx.lifecycle.SavedStateHandle
import com.google.common.truth.Truth.assertThat
import io.github.creativedean.riffs.items.ContentType
import io.github.creativedean.riffs.items.ItemStatus
import io.github.creativedean.riffs.recurrence.Frequency
import io.github.creativedean.riffs.recurrence.RecurrenceChoice
import io.github.creativedean.riffs.reminders.OccurrenceState
import io.github.creativedean.riffs.reminders.ReminderDetail
import io.github.creativedean.riffs.ui.AdjustableClock
import io.github.creativedean.riffs.ui.ITEM_ID_ARGUMENT
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Before
import org.junit.Test
import java.time.Clock
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneId
import kotlin.coroutines.cancellation.CancellationException

@OptIn(ExperimentalCoroutinesApi::class)
class ReminderDetailViewModelTest {
    private val zone = ZoneId.of("Europe/Lisbon")
    private val clock = Clock.fixed(Instant.parse("2026-11-15T12:00:00Z"), zone)
    private val opened = mutableListOf<String>()
    private var outcome = OpenOutcome.OPENED

    private val opener =
        ContentOpener { url ->
            opened += url
            outcome
        }

    private val deleted = mutableListOf<String>()
    private var deleteFailure: Throwable? = null
    private var deleteGate: CompletableDeferred<Unit>? = null

    private val deleter =
        ReminderDeleter { itemId ->
            deleteGate?.await()
            deleteFailure?.let { throw it }
            deleted += itemId
            true
        }

    private val completed = mutableListOf<String>()
    private var completeFailure: Throwable? = null
    private var completeGate: CompletableDeferred<Unit>? = null

    private val completer =
        ReminderCompleter { itemId ->
            completeGate?.await()
            completeFailure?.let { throw it }
            completed += itemId
            true
        }

    private val schedule = FakeScheduleStatus()
    private val ports get() = DetailPorts(opener, deleter, completer, schedule)

    @Before
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun detail(
        local: String? = "2026-11-20T18:30",
        status: ItemStatus = ItemStatus.ACTIVE,
        postponed: Boolean = false,
        completedAt: Instant? = null,
    ) = ReminderDetail(
        itemId = "a",
        url = "https://open.spotify.com/track/1",
        status = status,
        effectiveLocal = local?.let(LocalDateTime::parse),
        zoneId = zone,
        isPostponed = postponed,
        lastCompletedAt = completedAt,
        savedAt = Instant.parse("2026-11-10T09:15:00Z"),
    )

    private fun viewModel(detail: Flow<ReminderDetail?>) =
        ReminderDetailViewModel(arguments("item-1"), {
            detail
        }, ports, clock)

    private fun TestScope.content(viewModel: ReminderDetailViewModel): ReminderDetailUi {
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.uiState.collect {} }
        return (viewModel.uiState.value as ReminderDetailUiState.Content).detail
    }

    @Test
    fun the_state_is_loading_until_the_reminder_arrives() =
        runTest {
            val viewModel = viewModel(flow { awaitCancellation() })
            backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.uiState.collect {} }

            assertThat(viewModel.uiState.value).isEqualTo(ReminderDetailUiState.Loading)
        }

    @Test
    fun the_detail_carries_the_repetition_of_the_reminder() =
        runTest {
            val weekly = content(viewModel(MutableStateFlow(detail().copy(frequency = Frequency.WEEKLY))))
            val once = content(viewModel(MutableStateFlow(detail())))

            assertThat(weekly.recurrence).isEqualTo(RecurrenceChoice.WEEKLY)
            assertThat(once.recurrence).isEqualTo(RecurrenceChoice.NONE)
        }

    @Test
    fun the_detail_shows_the_link_as_title_when_there_is_no_name() =
        runTest {
            val ui = content(viewModel(MutableStateFlow(detail())))

            assertThat(ui.title).isEqualTo("https://open.spotify.com/track/1")
            assertThat(ui.url).isEqualTo("https://open.spotify.com/track/1")
            assertThat(ui.savedAt).isEqualTo(LocalDateTime.parse("2026-11-10T09:15"))
            assertThat(ui.effectiveLocal).isEqualTo(LocalDateTime.parse("2026-11-20T18:30"))
            assertThat(ui.state).isEqualTo(OccurrenceState.PENDING)
            assertThat(ui.openFailed).isFalse()
        }

    @Test
    fun the_detail_carries_the_name_type_and_notes_of_the_item() =
        runTest {
            val written = detail().copy(title = "Kind of Blue", contentType = ContentType.ALBUM, notes = "Side B")

            val ui = content(viewModel(MutableStateFlow(written)))

            assertThat(ui.title).isEqualTo("Kind of Blue")
            assertThat(ui.url).isEqualTo("https://open.spotify.com/track/1")
            assertThat(ui.contentType).isEqualTo(ContentType.ALBUM)
            assertThat(ui.notes).isEqualTo("Side B")
        }

    @Test
    fun an_overdue_and_a_postponed_reminder_report_their_state() =
        runTest {
            val overdue = content(viewModel(MutableStateFlow(detail(local = "2026-11-14T09:00"))))
            val postponed = content(viewModel(MutableStateFlow(detail(postponed = true))))

            assertThat(overdue.state).isEqualTo(OccurrenceState.OVERDUE)
            assertThat(postponed.state).isEqualTo(OccurrenceState.POSTPONED)
        }

    @Test
    fun a_pending_reminder_becomes_overdue_when_the_clock_passes_it() =
        runTest {
            val adjustable = AdjustableClock(Instant.parse("2026-11-20T18:00:00Z"), zone)
            val ticks = MutableSharedFlow<Unit>(replay = 1).also { it.tryEmit(Unit) }
            val viewModel =
                ReminderDetailViewModel(
                    arguments("item-1"),
                    { MutableStateFlow(detail()) },
                    ports,
                    adjustable,
                    ticks,
                )
            content(viewModel)
            assertThat((viewModel.uiState.value as ReminderDetailUiState.Content).detail.state)
                .isEqualTo(OccurrenceState.PENDING)

            adjustable.now = Instant.parse("2026-11-20T18:31:00Z")
            ticks.emit(Unit)

            assertThat((viewModel.uiState.value as ReminderDetailUiState.Content).detail.state)
                .isEqualTo(OccurrenceState.OVERDUE)
        }

    @Test
    fun a_postponed_reminder_that_is_reached_becomes_overdue_and_keeps_the_open_failure() =
        runTest {
            val adjustable = AdjustableClock(Instant.parse("2026-11-20T18:00:00Z"), zone)
            val ticks = MutableSharedFlow<Unit>(replay = 1).also { it.tryEmit(Unit) }
            outcome = OpenOutcome.FAILED
            val viewModel =
                ReminderDetailViewModel(arguments("item-1"), {
                    MutableStateFlow(detail(postponed = true))
                }, ports, adjustable, ticks)
            content(viewModel)
            viewModel.openContent()

            adjustable.now = Instant.parse("2026-11-20T18:31:00Z")
            ticks.emit(Unit)

            val ui = (viewModel.uiState.value as ReminderDetailUiState.Content).detail
            assertThat(ui.state).isEqualTo(OccurrenceState.OVERDUE)
            assertThat(ui.openFailed).isTrue()
        }

    @Test
    fun a_completed_item_has_no_next_date_and_shows_its_last_completion() =
        runTest {
            val ui =
                content(
                    viewModel(
                        MutableStateFlow(
                            detail(
                                local = null,
                                status = ItemStatus.COMPLETED,
                                completedAt = Instant.parse("2026-11-14T20:00:00Z"),
                            ),
                        ),
                    ),
                )

            assertThat(ui.state).isEqualTo(OccurrenceState.COMPLETED)
            assertThat(ui.effectiveLocal).isNull()
            assertThat(ui.lastCompleted).isEqualTo(LocalDateTime.parse("2026-11-14T20:00"))
        }

    @Test
    fun a_missing_reminder_is_gone() =
        runTest {
            val viewModel = viewModel(MutableStateFlow(null))
            backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.uiState.collect {} }

            assertThat(viewModel.uiState.value).isEqualTo(ReminderDetailUiState.Gone)
        }

    @Test
    fun a_deleted_reminder_turns_a_shown_detail_into_gone() =
        runTest {
            val source = MutableStateFlow<ReminderDetail?>(detail())
            val viewModel = viewModel(source)
            backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.uiState.collect {} }

            source.value = null

            assertThat(viewModel.uiState.value).isEqualTo(ReminderDetailUiState.Gone)
        }

    @Test
    fun a_storage_failure_is_an_error_and_retry_reads_again() =
        runTest {
            var attempts = 0
            val viewModel =
                viewModel(
                    flow {
                        if (attempts++ == 0) error("disk")
                        emit(detail())
                    },
                )
            backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.uiState.collect {} }
            assertThat(viewModel.uiState.value).isEqualTo(ReminderDetailUiState.Error)

            viewModel.retry()

            assertThat(viewModel.uiState.value).isInstanceOf(ReminderDetailUiState.Content::class.java)
        }

    @Test
    fun opening_the_content_hands_the_link_to_the_opener_and_leaves_no_error() =
        runTest {
            val viewModel = viewModel(MutableStateFlow(detail()))
            content(viewModel)

            viewModel.openContent()

            assertThat(opened).containsExactly("https://open.spotify.com/track/1")
            assertThat((viewModel.uiState.value as ReminderDetailUiState.Content).detail.openFailed).isFalse()
        }

    @Test
    fun a_failed_open_shows_the_error_and_keeps_the_reminder() =
        runTest {
            outcome = OpenOutcome.FAILED
            val viewModel = viewModel(MutableStateFlow(detail()))
            content(viewModel)

            viewModel.openContent()

            val ui = (viewModel.uiState.value as ReminderDetailUiState.Content).detail
            assertThat(ui.openFailed).isTrue()
            assertThat(ui.effectiveLocal).isEqualTo(LocalDateTime.parse("2026-11-20T18:30"))
        }

    @Test
    fun a_later_successful_open_clears_the_error() =
        runTest {
            val viewModel = viewModel(MutableStateFlow(detail()))
            content(viewModel)
            outcome = OpenOutcome.FAILED
            viewModel.openContent()

            outcome = OpenOutcome.OPENED
            viewModel.openContent()

            assertThat((viewModel.uiState.value as ReminderDetailUiState.Content).detail.openFailed).isFalse()
        }

    @Test
    fun a_failed_open_is_forgotten_when_the_link_changes() =
        runTest {
            outcome = OpenOutcome.FAILED
            val stored = MutableStateFlow(detail())
            val viewModel = viewModel(stored)
            content(viewModel)
            viewModel.openContent()

            stored.value = detail().copy(url = "https://artist.bandcamp.com/track/2")

            val ui = (viewModel.uiState.value as ReminderDetailUiState.Content).detail
            assertThat(ui.url).isEqualTo("https://artist.bandcamp.com/track/2")
            assertThat(ui.openFailed).isFalse()
        }

    @Test
    fun an_open_does_nothing_while_there_is_no_detail() =
        runTest {
            val viewModel = viewModel(MutableStateFlow(null))
            backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.uiState.collect {} }

            viewModel.openContent()

            assertThat(opened).isEmpty()
        }

    private fun ReminderDetailViewModel.deletion() = (uiState.value as ReminderDetailUiState.Content).detail.deletion

    @Test
    fun a_detail_starts_without_a_delete_in_progress() =
        runTest {
            assertThat(content(viewModel(MutableStateFlow(detail()))).deletion).isEqualTo(DeletionState.IDLE)
        }

    @Test
    fun requesting_a_delete_asks_for_confirmation_and_deletes_nothing() =
        runTest {
            val viewModel = viewModel(MutableStateFlow(detail()))
            content(viewModel)

            viewModel.requestDelete()

            assertThat(viewModel.deletion()).isEqualTo(DeletionState.CONFIRMING)
            assertThat(deleted).isEmpty()
        }

    @Test
    fun keeping_the_reminder_closes_the_confirmation_and_deletes_nothing() =
        runTest {
            val viewModel = viewModel(MutableStateFlow(detail()))
            content(viewModel)
            viewModel.requestDelete()

            viewModel.dismissDelete()

            assertThat(viewModel.deletion()).isEqualTo(DeletionState.IDLE)
            assertThat(deleted).isEmpty()
        }

    @Test
    fun confirming_without_having_asked_deletes_nothing() =
        runTest {
            val viewModel = viewModel(MutableStateFlow(detail()))
            content(viewModel)

            viewModel.confirmDelete()

            assertThat(deleted).isEmpty()
        }

    @Test
    fun confirming_deletes_the_reminder_and_the_detail_becomes_gone() =
        runTest {
            val source = MutableStateFlow<ReminderDetail?>(detail())
            val viewModel = viewModel(source)
            content(viewModel)
            viewModel.requestDelete()

            viewModel.confirmDelete()
            source.value = null

            assertThat(deleted).containsExactly("a")
            assertThat(viewModel.uiState.value).isEqualTo(ReminderDetailUiState.Gone)
        }

    @Test
    fun a_storage_failure_keeps_the_reminder_and_reports_the_failure() =
        runTest {
            deleteFailure = IllegalStateException("disk")
            val viewModel = viewModel(MutableStateFlow(detail()))
            content(viewModel)
            viewModel.requestDelete()

            viewModel.confirmDelete()

            assertThat(viewModel.deletion()).isEqualTo(DeletionState.FAILED)
            assertThat((viewModel.uiState.value as ReminderDetailUiState.Content).detail.effectiveLocal)
                .isEqualTo(LocalDateTime.parse("2026-11-20T18:30"))
        }

    @Test
    fun a_delete_can_be_tried_again_after_a_failure() =
        runTest {
            deleteFailure = IllegalStateException("disk")
            val viewModel = viewModel(MutableStateFlow(detail()))
            content(viewModel)
            viewModel.requestDelete()
            viewModel.confirmDelete()

            deleteFailure = null
            viewModel.requestDelete()
            assertThat(viewModel.deletion()).isEqualTo(DeletionState.CONFIRMING)
            viewModel.confirmDelete()

            assertThat(deleted).containsExactly("a")
        }

    @Test
    fun a_second_confirmation_while_deleting_is_ignored() =
        runTest {
            deleteGate = CompletableDeferred()
            val viewModel = viewModel(MutableStateFlow(detail()))
            content(viewModel)
            viewModel.requestDelete()

            viewModel.confirmDelete()
            assertThat(viewModel.deletion()).isEqualTo(DeletionState.DELETING)
            viewModel.confirmDelete()
            viewModel.dismissDelete()
            deleteGate?.complete(Unit)

            assertThat(deleted).containsExactly("a")
        }

    @Test
    fun a_cancelled_delete_is_not_reported_as_a_failure() =
        runTest {
            deleteFailure = CancellationException("scope closed")
            val viewModel = viewModel(MutableStateFlow(detail()))
            content(viewModel)
            viewModel.requestDelete()

            viewModel.confirmDelete()

            assertThat(viewModel.deletion()).isNotEqualTo(DeletionState.FAILED)
        }

    @Test
    fun a_delete_request_does_nothing_while_there_is_no_detail() =
        runTest {
            val viewModel = viewModel(MutableStateFlow(null))
            backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.uiState.collect {} }

            viewModel.requestDelete()
            viewModel.confirmDelete()

            assertThat(deleted).isEmpty()
            assertThat(viewModel.uiState.value).isEqualTo(ReminderDetailUiState.Gone)
        }

    private fun ReminderDetailViewModel.completion() =
        (uiState.value as ReminderDetailUiState.Content).detail.completion

    @Test
    fun completing_the_occurrence_confirms_it() =
        runTest {
            val viewModel = viewModel(MutableStateFlow(detail()))
            content(viewModel)

            viewModel.complete()

            assertThat(completed).containsExactly("a")
            assertThat(viewModel.completion()).isEqualTo(CompletionState.DONE)
        }

    @Test
    fun a_second_completion_while_one_is_running_is_ignored() =
        runTest {
            completeGate = CompletableDeferred()
            val viewModel = viewModel(MutableStateFlow(detail()))
            content(viewModel)

            viewModel.complete()
            viewModel.complete()
            assertThat(viewModel.completion()).isEqualTo(CompletionState.COMPLETING)
            completeGate?.complete(Unit)

            assertThat(completed).containsExactly("a")
        }

    @Test
    fun a_failed_completion_is_reported_and_can_be_tried_again() =
        runTest {
            completeFailure = IllegalStateException("disk full")
            val viewModel = viewModel(MutableStateFlow(detail()))
            content(viewModel)

            viewModel.complete()
            assertThat(viewModel.completion()).isEqualTo(CompletionState.FAILED)
            completeFailure = null
            viewModel.complete()

            assertThat(viewModel.completion()).isEqualTo(CompletionState.DONE)
        }

    @Test
    fun a_cancelled_completion_is_not_reported_as_a_failure() =
        runTest {
            completeFailure = CancellationException("scope closed")
            val viewModel = viewModel(MutableStateFlow(detail()))
            content(viewModel)

            viewModel.complete()

            assertThat(viewModel.completion()).isNotEqualTo(CompletionState.FAILED)
        }

    @Test
    fun leaving_the_detail_forgets_the_completion_message() =
        runTest {
            val viewModel = viewModel(MutableStateFlow(detail()))
            content(viewModel)
            viewModel.complete()

            viewModel.dismissCompletion()

            assertThat(viewModel.completion()).isEqualTo(CompletionState.IDLE)
        }

    @Test
    fun a_reminder_whose_alarm_was_refused_shows_the_schedule_failure() =
        runTest {
            schedule.failed.value = true

            val ui = content(viewModel(MutableStateFlow(detail())))

            assertThat(ui.schedule).isEqualTo(ScheduleState.FAILED)
        }

    @Test
    fun a_reminder_with_its_alarm_shows_no_schedule_message() =
        runTest {
            val ui = content(viewModel(MutableStateFlow(detail())))

            assertThat(ui.schedule).isEqualTo(ScheduleState.OK)
        }

    @Test
    fun retrying_the_schedule_clears_the_failure_and_confirms_the_new_alarm() =
        runTest {
            schedule.failed.value = true
            val viewModel = viewModel(MutableStateFlow(detail()))
            content(viewModel)

            viewModel.retrySchedule()

            assertThat(schedule.retried).containsExactly("item-1")
            assertThat((viewModel.uiState.value as ReminderDetailUiState.Content).detail.schedule)
                .isEqualTo(ScheduleState.RESTORED)
        }

    @Test
    fun a_retry_that_fails_again_keeps_the_failure() =
        runTest {
            schedule.failed.value = true
            schedule.retryWorks = false
            val viewModel = viewModel(MutableStateFlow(detail()))
            content(viewModel)

            viewModel.retrySchedule()

            assertThat((viewModel.uiState.value as ReminderDetailUiState.Content).detail.schedule)
                .isEqualTo(ScheduleState.FAILED)
        }
}

private class FakeScheduleStatus : ScheduleStatus {
    val failed = MutableStateFlow(false)
    val retried = mutableListOf<String>()
    var retryWorks = true

    override fun failed(itemId: String): Flow<Boolean> = failed

    override suspend fun retry(itemId: String): Boolean {
        retried += itemId
        failed.value = !retryWorks
        return retryWorks
    }
}

private fun arguments(itemId: String) = SavedStateHandle(mapOf(ITEM_ID_ARGUMENT to itemId))
