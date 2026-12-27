// SPDX-License-Identifier: AGPL-3.0-or-later

package io.github.creativedean.riffs.ui.postpone

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.github.creativedean.riffs.capture.PostponeReminder
import io.github.creativedean.riffs.capture.PostponeResult
import io.github.creativedean.riffs.reminders.PostponeOptions
import io.github.creativedean.riffs.reminders.ScheduleError
import io.github.creativedean.riffs.reminders.postponeOptions
import io.github.creativedean.riffs.ui.ITEM_ID_ARGUMENT
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.Clock
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime

/** What SCR-006 shows: the quick [options], the custom date being built, and how the last attempt ended. */
internal data class PostponeUiState(
    val options: PostponeOptions,
    val date: LocalDate? = null,
    val time: LocalTime = LocalTime.MIDNIGHT,
    /** The custom date is open; Postpone only appears once a [date] is chosen. */
    val picking: Boolean = false,
    val scheduleError: ScheduleError? = null,
    val saving: Boolean = false,
    val storageFailed: Boolean = false,
    /** The occurrence moved; the host returns to the detail, then calls `onDoneHandled`. */
    val done: Boolean = false,
    /** The reminder was deleted or completed meanwhile; the host leaves the screen. */
    val gone: Boolean = false,
)

internal class PostponeViewModel(
    savedStateHandle: SavedStateHandle,
    private val postponeReminder: PostponeReminder,
    clock: Clock,
    defaultReminderTime: LocalTime,
) : ViewModel() {
    private val itemId: String = checkNotNull(savedStateHandle[ITEM_ID_ARGUMENT])
    private val mutableUiState =
        MutableStateFlow(
            PostponeUiState(
                options = postponeOptions(LocalDateTime.now(clock), defaultReminderTime),
                time = defaultReminderTime,
            ),
        )
    val uiState: StateFlow<PostponeUiState> = mutableUiState.asStateFlow()

    /** A quick option applies at once. */
    fun choose(until: LocalDateTime) = submit(until.toLocalDate(), until.toLocalTime())

    fun startPicking() = mutableUiState.update { it.copy(picking = true, scheduleError = null) }

    fun onDateChange(date: LocalDate?) =
        mutableUiState.update { it.copy(date = date, scheduleError = null, storageFailed = false) }

    fun onTimeChange(time: LocalTime) =
        mutableUiState.update { it.copy(time = time, scheduleError = null, storageFailed = false) }

    /** Confirms the custom date; a missing or past date is reported and nothing is stored. */
    fun confirm() = with(mutableUiState.value) { submit(date, time) }

    fun onDoneHandled() = mutableUiState.update { it.copy(done = false) }

    private fun submit(
        date: LocalDate?,
        time: LocalTime,
    ) {
        if (mutableUiState.value.saving) return
        mutableUiState.update { it.copy(saving = true, scheduleError = null, storageFailed = false) }
        viewModelScope.launch {
            val result =
                try {
                    postponeReminder.postpone(itemId, date, time)
                } catch (cancelled: CancellationException) {
                    throw cancelled
                } catch (_: Exception) {
                    PostponeResult.StorageFailed
                }
            mutableUiState.update { it.after(result) }
        }
    }
}

private fun PostponeUiState.after(result: PostponeResult): PostponeUiState {
    val idle = copy(saving = false)
    return when (result) {
        is PostponeResult.Postponed -> idle.copy(done = true)
        is PostponeResult.Rejected -> idle.copy(scheduleError = result.error)
        PostponeResult.NotFound -> idle.copy(gone = true)
        PostponeResult.StorageFailed -> idle.copy(storageFailed = true)
    }
}
