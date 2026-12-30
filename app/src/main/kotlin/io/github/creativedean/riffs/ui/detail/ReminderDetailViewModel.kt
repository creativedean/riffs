// SPDX-License-Identifier: AGPL-3.0-or-later

package io.github.creativedean.riffs.ui.detail

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.github.creativedean.riffs.recurrence.RecurrenceChoice
import io.github.creativedean.riffs.reminders.ReminderDetail
import io.github.creativedean.riffs.reminders.itemName
import io.github.creativedean.riffs.reminders.occurrenceState
import io.github.creativedean.riffs.ui.ITEM_ID_ARGUMENT
import io.github.creativedean.riffs.ui.minuteTicks
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.Clock
import java.time.LocalDateTime

/**
 * State of the reminder detail. Opening the content never changes the reminder: a failed open only
 * marks the shown detail as failed, until the next open or a change of the link. Deleting needs a
 * confirmation first; a storage failure keeps the reminder and allows another attempt. The occurrence
 * state is derived again on every tick, so a reminder that comes due while the detail is open turns
 * overdue.
 */
internal class ReminderDetailViewModel(
    savedStateHandle: SavedStateHandle,
    observeDetail: (String) -> Flow<ReminderDetail?>,
    private val ports: DetailPorts,
    private val clock: Clock,
    ticks: Flow<Unit> = minuteTicks(clock),
) : ViewModel() {
    private val attempt = MutableStateFlow(0)
    private val failedUrl = MutableStateFlow<String?>(null)
    private val deletion = MutableStateFlow(DeletionState.IDLE)
    private val restored = MutableStateFlow(false)
    private val completion = MutableStateFlow(CompletionState.IDLE)
    private val itemId: String = checkNotNull(savedStateHandle[ITEM_ID_ARGUMENT])

    val uiState: StateFlow<ReminderDetailUiState> =
        combine(
            storedDetail(observeDetail(itemId), ticks),
            failedUrl,
            deletion,
            scheduleState(),
            completion,
        ) { state, failedUrl, deletion, scheduleState, completion ->
            if (state is ReminderDetailUiState.Content) {
                ReminderDetailUiState.Content(
                    state.detail.copy(
                        openFailed = failedUrl == state.detail.url,
                        deletion = deletion,
                        schedule = scheduleState,
                        completion = completion,
                    ),
                )
            } else {
                state
            }
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), ReminderDetailUiState.Loading)

    /** Subscribes to the reminder again after a storage failure. */
    fun retry() {
        attempt.update { it + 1 }
    }

    /** Asks the schedule to settle the alarm again after a refusal; the reminder is never touched. */
    fun retrySchedule() {
        viewModelScope.launch {
            restored.value =
                try {
                    ports.schedule.retry(itemId)
                } catch (cancelled: CancellationException) {
                    throw cancelled
                } catch (_: Exception) {
                    false
                }
        }
    }

    /** Hands the saved link to Android; does nothing while no reminder is shown. */
    fun openContent() {
        val url = (uiState.value as? ReminderDetailUiState.Content)?.detail?.url ?: return
        failedUrl.value = url.takeIf { ports.opener.open(url) == OpenOutcome.FAILED }
    }

    /** Completes the current occurrence; ignored while a completion is already running. */
    fun complete() {
        val itemId = (uiState.value as? ReminderDetailUiState.Content)?.detail?.itemId ?: return
        if (completion.value == CompletionState.COMPLETING) return
        completion.value = CompletionState.COMPLETING
        viewModelScope.launch {
            completion.value =
                try {
                    if (ports.completer.complete(itemId)) CompletionState.DONE else CompletionState.IDLE
                } catch (cancelled: CancellationException) {
                    throw cancelled
                } catch (_: Exception) {
                    CompletionState.FAILED
                }
        }
    }

    /** Forgets the outcome of the last completion, when the user moves on to another action. */
    fun dismissCompletion() {
        completion.value = CompletionState.IDLE
    }

    /** Opens the confirmation; nothing is deleted until [confirmDelete]. */
    fun requestDelete() {
        if (uiState.value !is ReminderDetailUiState.Content) return
        deletion.update { if (it == DeletionState.DELETING) it else DeletionState.CONFIRMING }
    }

    /** "Keep reminder": closes the confirmation, or the failure message, and deletes nothing. */
    fun dismissDelete() {
        deletion.update { if (it == DeletionState.DELETING) it else DeletionState.IDLE }
    }

    /** Deletes the reminder; ignored unless the confirmation is open, so it cannot run twice. */
    fun confirmDelete() {
        val itemId = (uiState.value as? ReminderDetailUiState.Content)?.detail?.itemId ?: return
        if (!deletion.compareAndSet(DeletionState.CONFIRMING, DeletionState.DELETING)) return
        viewModelScope.launch {
            try {
                ports.deleter.delete(itemId)
                // The detail flow now emits null and the state becomes Gone; nothing else to show.
                deletion.value = DeletionState.IDLE
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                deletion.value = DeletionState.FAILED
            }
        }
    }

    private fun scheduleState(): Flow<ScheduleState> =
        combine(ports.schedule.failed(itemId), restored) { failed, restored ->
            when {
                failed -> ScheduleState.FAILED
                restored -> ScheduleState.RESTORED
                else -> ScheduleState.OK
            }
        }

    @OptIn(ExperimentalCoroutinesApi::class)
    private fun storedDetail(
        detail: Flow<ReminderDetail?>,
        ticks: Flow<Unit>,
    ): Flow<ReminderDetailUiState> =
        attempt.flatMapLatest {
            // The occurrence state depends on the time, so it is derived again on every tick.
            combine(detail, ticks) { reminder, _ -> reminder.toBaseState() }
                // `catch` never intercepts cancellation, so a cancelled collector still stops.
                .catch { emit(ReminderDetailUiState.Error) }
        }

    private fun ReminderDetail?.toBaseState(): ReminderDetailUiState {
        if (this == null) return ReminderDetailUiState.Gone
        val zone = clock.zone
        return ReminderDetailUiState.Content(
            ReminderDetailUi(
                itemId = itemId,
                title = itemName(title, url),
                url = url,
                savedAt = LocalDateTime.ofInstant(savedAt, zone),
                effectiveLocal = effectiveLocal,
                state = occurrenceState(clock.instant()),
                lastCompleted = lastCompletedAt?.let { LocalDateTime.ofInstant(it, zone) },
                openFailed = false,
                deletion = DeletionState.IDLE,
                schedule = ScheduleState.OK,
                recurrence = RecurrenceChoice.of(frequency),
                contentType = contentType,
                notes = notes?.takeIf { it.isNotBlank() },
            ),
        )
    }
}

private const val STOP_TIMEOUT_MS = 5_000L
