// SPDX-License-Identifier: AGPL-3.0-or-later

package io.github.creativedean.riffs.ui.detail

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.github.creativedean.riffs.reminders.ReminderDetail
import io.github.creativedean.riffs.reminders.occurrenceState
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import java.time.Clock
import java.time.LocalDateTime

/**
 * State of the reminder detail. Opening the content never changes the reminder: a failed open only
 * marks the shown detail as failed, and the next open replaces it.
 */
internal class ReminderDetailViewModel(
    detail: Flow<ReminderDetail?>,
    private val opener: ContentOpener,
    private val clock: Clock,
) : ViewModel() {
    private val attempt = MutableStateFlow(0)
    private val openFailed = MutableStateFlow(false)

    @OptIn(ExperimentalCoroutinesApi::class)
    val uiState: StateFlow<ReminderDetailUiState> =
        attempt
            .flatMapLatest {
                detail
                    .map { reminder -> reminder.toBaseState() }
                    // `catch` never intercepts cancellation, so a cancelled collector still stops.
                    .catch { emit(ReminderDetailUiState.Error) }
            }.combine(openFailed) { state, failed ->
                if (state is ReminderDetailUiState.Content) {
                    ReminderDetailUiState.Content(state.detail.copy(openFailed = failed))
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
        openFailed.value = opener.open(url) == OpenOutcome.FAILED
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
            ),
        )
    }
}

private const val STOP_TIMEOUT_MS = 5_000L
