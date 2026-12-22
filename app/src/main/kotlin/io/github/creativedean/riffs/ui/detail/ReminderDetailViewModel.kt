// SPDX-License-Identifier: AGPL-3.0-or-later

package io.github.creativedean.riffs.ui.detail

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.github.creativedean.riffs.reminders.ReminderDetail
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
    private val opener: ContentOpener,
    private val deleter: ReminderDeleter,
    private val clock: Clock,
    ticks: Flow<Unit> = minuteTicks(clock),
) : ViewModel() {
    private val attempt = MutableStateFlow(0)
    private val failedUrl = MutableStateFlow<String?>(null)
    private val deletion = MutableStateFlow(DeletionState.IDLE)

    val uiState: StateFlow<ReminderDetailUiState> =
        combine(
            storedDetail(observeDetail(checkNotNull(savedStateHandle[ITEM_ID_ARGUMENT])), ticks),
            failedUrl,
            deletion,
        ) { state, failedUrl, deletion ->
            if (state is ReminderDetailUiState.Content) {
                ReminderDetailUiState.Content(
                    state.detail.copy(openFailed = failedUrl == state.detail.url, deletion = deletion),
                )
            } else {
                state
            }
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), ReminderDetailUiState.Loading)

    /** Subscribes to the reminder again after a storage failure. */
    fun retry() {
        attempt.update { it + 1 }
    }

    /** Hands the saved link to Android; does nothing while no reminder is shown. */
    fun openContent() {
        val url = (uiState.value as? ReminderDetailUiState.Content)?.detail?.url ?: return
        failedUrl.value = url.takeIf { opener.open(url) == OpenOutcome.FAILED }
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
                deleter.delete(itemId)
                // The detail flow now emits null and the state becomes Gone; nothing else to show.
                deletion.value = DeletionState.IDLE
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                deletion.value = DeletionState.FAILED
            }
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
                title = url,
                url = url,
                savedAt = LocalDateTime.ofInstant(savedAt, zone),
                effectiveLocal = effectiveLocal,
                state = occurrenceState(clock.instant()),
                lastCompleted = lastCompletedAt?.let { LocalDateTime.ofInstant(it, zone) },
                openFailed = false,
                deletion = DeletionState.IDLE,
            ),
        )
    }
}

private const val STOP_TIMEOUT_MS = 5_000L
