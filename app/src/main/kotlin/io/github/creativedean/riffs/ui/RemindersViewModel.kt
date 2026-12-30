// SPDX-License-Identifier: AGPL-3.0-or-later

package io.github.creativedean.riffs.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.github.creativedean.riffs.recurrence.RecurrenceChoice
import io.github.creativedean.riffs.reminders.AgendaEntry
import io.github.creativedean.riffs.reminders.AgendaGroup
import io.github.creativedean.riffs.reminders.itemName
import io.github.creativedean.riffs.reminders.toAgendaSections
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
import java.time.Clock

/**
 * State of the reminders list. The list is re-grouped each time the agenda emits and on every
 * tick, so an overdue or day boundary crossed while the screen stays open shows within a minute.
 */
internal class RemindersViewModel(
    agenda: Flow<List<AgendaEntry>>,
    clock: Clock,
    ticks: Flow<Unit> = minuteTicks(clock),
) : ViewModel() {
    private val attempt = MutableStateFlow(0)

    @OptIn(ExperimentalCoroutinesApi::class)
    val uiState: StateFlow<RemindersUiState> =
        attempt
            .flatMapLatest {
                combine(agenda, ticks) { entries, _ -> entries.toUiState(clock) }
                    // `catch` never intercepts cancellation, so a cancelled collector still stops.
                    .catch { emit(RemindersUiState.Error) }
            }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), RemindersUiState.Loading)

    /** Subscribes to the agenda again after a storage failure. */
    fun retry() {
        attempt.update { it + 1 }
    }
}

private fun List<AgendaEntry>.toUiState(clock: Clock): RemindersUiState {
    if (isEmpty()) return RemindersUiState.Empty
    val sections =
        toAgendaSections(clock.instant()).map { section ->
            ReminderSectionUi(
                group = section.group,
                cards =
                    section.entries.map { entry ->
                        ReminderCardUi(
                            itemId = entry.itemId,
                            title = itemName(entry.title, entry.url),
                            effectiveLocal = entry.effectiveLocal,
                            isOverdue = section.group == AgendaGroup.OVERDUE,
                            isPostponed = entry.isPostponed,
                            recurrence = RecurrenceChoice.of(entry.frequency),
                            contentType = entry.contentType,
                        )
                    },
            )
        }
    return RemindersUiState.Content(sections)
}

private const val STOP_TIMEOUT_MS = 5_000L
