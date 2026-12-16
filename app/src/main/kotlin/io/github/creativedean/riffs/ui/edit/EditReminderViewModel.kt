// SPDX-License-Identifier: AGPL-3.0-or-later

package io.github.creativedean.riffs.ui.edit

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.github.creativedean.riffs.reminders.Reminders
import io.github.creativedean.riffs.ui.create.Confirmed
import io.github.creativedean.riffs.ui.create.CreateReminderUiState
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.LocalTime

internal enum class EditStatus { LOADING, READY, GONE }

/** What the edit screen shows: the create form's fields, plus whether the reminder was found and saved. */
internal data class EditReminderUiState(
    val status: EditStatus = EditStatus.LOADING,
    val form: CreateReminderUiState = CreateReminderUiState(),
    /** Set once the changes are stored; the screen returns to the detail, then calls `onSavedHandled`. */
    val saved: Boolean = false,
)

internal class EditReminderViewModel(
    private val itemId: String,
    private val editReminder: EditReminder,
    reminders: Reminders,
    defaultReminderTime: LocalTime,
) : ViewModel() {
    private val mutableUiState = MutableStateFlow(EditReminderUiState())
    val uiState: StateFlow<EditReminderUiState> = mutableUiState.asStateFlow()

    init {
        viewModelScope.launch {
            val detail = reminders.observeDetail(itemId).first()
            mutableUiState.value =
                if (detail == null) {
                    EditReminderUiState(status = EditStatus.GONE)
                } else {
                    val local = detail.effectiveLocal
                    EditReminderUiState(
                        status = EditStatus.READY,
                        form =
                            CreateReminderUiState(
                                link = detail.url,
                                date = local?.toLocalDate(),
                                time = local?.toLocalTime() ?: defaultReminderTime,
                                navigationWarning = editReminder.hasNavigationWarning(detail.url),
                            ),
                    )
                }
        }
    }

    fun onLinkChange(link: String) =
        updateForm {
            it.copy(
                link = link,
                linkError = null,
                navigationWarning = editReminder.hasNavigationWarning(link),
                unknownHost = null,
                duplicateOf = null,
                duplicateAccepted = false,
                storageFailed = false,
            )
        }

    fun onDateChange(date: LocalDate?) =
        updateForm { it.copy(date = date, scheduleError = null, storageFailed = false) }

    fun onTimeChange(time: LocalTime) = updateForm { it.copy(time = time, scheduleError = null, storageFailed = false) }

    /** Tapping Save while the duplicate warning is shown means the user has read it and goes on. */
    fun save() = if (mutableUiState.value.form.duplicateOf != null) saveAnyway() else submit(allowUnknownDomain = false)

    fun saveAnyway() {
        updateForm { it.copy(duplicateAccepted = true) }
        submit(allowUnknownDomain = false)
    }

    fun confirmUnknownHost() = submit(allowUnknownDomain = true)

    /** Cancelling keeps the form as typed and stores nothing; the next save asks again. */
    fun dismissUnknownHost() = updateForm { it.copy(unknownHost = null) }

    fun onSavedHandled() = mutableUiState.update { it.copy(saved = false) }

    private fun updateForm(change: (CreateReminderUiState) -> CreateReminderUiState) =
        mutableUiState.update { it.copy(form = change(it.form)) }

    private fun submit(allowUnknownDomain: Boolean) {
        val form = mutableUiState.value.form
        if (form.saving) return
        updateForm {
            it.copy(
                saving = true,
                linkError = null,
                scheduleError = null,
                unknownHost = null,
                duplicateOf = null,
                storageFailed = false,
            )
        }
        viewModelScope.launch {
            val result =
                try {
                    editReminder.edit(
                        itemId,
                        form.link,
                        form.date,
                        form.time,
                        Confirmed(allowUnknownDomain, form.duplicateAccepted),
                    )
                } catch (cancelled: CancellationException) {
                    throw cancelled
                } catch (_: Exception) {
                    // Whatever the failure, the button must be free again and the form kept as typed.
                    EditReminderResult.StorageFailed
                }
            mutableUiState.update { it.after(result) }
        }
    }
}

private fun EditReminderUiState.after(result: EditReminderResult): EditReminderUiState {
    val idle = form.copy(saving = false)
    return when (result) {
        is EditReminderResult.Saved -> {
            copy(form = idle, saved = true)
        }

        is EditReminderResult.NeedsDomainConfirmation -> {
            copy(form = idle.copy(unknownHost = result.host))
        }

        is EditReminderResult.DuplicateFound -> {
            copy(form = idle.copy(duplicateOf = result.existingItemId))
        }

        is EditReminderResult.Rejected -> {
            copy(form = idle.copy(linkError = result.link, scheduleError = result.schedule))
        }

        EditReminderResult.NotFound -> {
            copy(status = EditStatus.GONE, form = idle)
        }

        EditReminderResult.StorageFailed -> {
            copy(form = idle.copy(storageFailed = true))
        }
    }
}
