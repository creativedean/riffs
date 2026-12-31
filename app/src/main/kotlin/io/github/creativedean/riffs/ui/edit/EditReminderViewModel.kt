// SPDX-License-Identifier: AGPL-3.0-or-later

package io.github.creativedean.riffs.ui.edit

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.github.creativedean.riffs.capture.EditReminder
import io.github.creativedean.riffs.capture.EditReminderResult
import io.github.creativedean.riffs.capture.FormChoices
import io.github.creativedean.riffs.items.ItemDetails
import io.github.creativedean.riffs.items.ItemStatus
import io.github.creativedean.riffs.recurrence.RecurrenceChoice
import io.github.creativedean.riffs.reminders.ReminderDetail
import io.github.creativedean.riffs.reminders.Reminders
import io.github.creativedean.riffs.ui.ITEM_ID_ARGUMENT
import io.github.creativedean.riffs.ui.create.CreateReminderUiState
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime

internal enum class EditStatus {
    LOADING,
    READY,
    GONE,

    /** Reading the reminder failed; the screen offers a retry. */
    ERROR,

    /** The item is completed, so it has no schedule to edit; the screen says so. */
    COMPLETED,
}

/** What the edit screen shows: the create form's fields, plus whether the reminder was found and saved. */
internal data class EditReminderUiState(
    val status: EditStatus = EditStatus.LOADING,
    val form: CreateReminderUiState = CreateReminderUiState(),
    /** True when the stored occurrence was postponed; saving then makes the date typed the effective one. */
    val postponed: Boolean = false,
    /** Set once the changes are stored; the screen returns to the detail, then calls `onSavedHandled`. */
    val saved: Boolean = false,
    /** The repeat choice and the moment as stored, to tell what saving would do to the repetition. */
    val storedRecurrence: RecurrenceChoice = RecurrenceChoice.NONE,
    val storedLocal: LocalDateTime? = null,
) {
    /** A new choice, or a new moment on a repeating reminder, changes the next occurrences. */
    val changesRule: Boolean
        get() =
            form.recurrence != storedRecurrence ||
                (storedRecurrence != RecurrenceChoice.NONE && formLocal() != storedLocal)

    private fun formLocal(): LocalDateTime? = form.date?.let { LocalDateTime.of(it, form.time) }
}

internal class EditReminderViewModel(
    savedStateHandle: SavedStateHandle,
    private val editReminder: EditReminder,
    private val reminders: Reminders,
    private val defaultReminderTime: LocalTime,
) : ViewModel() {
    private val itemId: String = checkNotNull(savedStateHandle[ITEM_ID_ARGUMENT])
    private val mutableUiState = MutableStateFlow(EditReminderUiState())
    val uiState: StateFlow<EditReminderUiState> = mutableUiState.asStateFlow()

    init {
        retry()
    }

    /** Reads the reminder; also called again after a storage failure. */
    fun retry() {
        mutableUiState.value = EditReminderUiState()
        viewModelScope.launch {
            mutableUiState.value =
                try {
                    reminders.observeDetail(itemId).first().toUiState(editReminder, defaultReminderTime)
                } catch (cancelled: CancellationException) {
                    throw cancelled
                } catch (_: Exception) {
                    EditReminderUiState(status = EditStatus.ERROR)
                }
        }
    }

    fun onLinkChange(link: String) =
        mutableUiState.updateForm {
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
        mutableUiState.updateForm { it.copy(date = date, scheduleError = null, storageFailed = false) }

    fun onRecurrenceChange(choice: RecurrenceChoice) = mutableUiState.updateForm { it.copy(recurrence = choice) }

    fun onTimeChange(time: LocalTime) =
        mutableUiState.updateForm {
            it.copy(time = time, scheduleError = null, storageFailed = false)
        }

    fun onDetailsChange(details: ItemDetails) =
        mutableUiState.updateForm { it.copy(details = details, storageFailed = false) }

    /**
     * Also the "save anyway" of the duplicate warning: saving while it is shown means the user has
     * read it and goes on.
     */
    fun save() {
        if (mutableUiState.value.form.duplicateOf != null) {
            mutableUiState.updateForm { it.copy(duplicateAccepted = true) }
        }
        submit(allowUnknownDomain = false)
    }

    fun confirmUnknownHost() = submit(allowUnknownDomain = true)

    /** Cancelling keeps the form as typed and stores nothing; the next save asks again. */
    fun dismissUnknownHost() = mutableUiState.updateForm { it.copy(unknownHost = null) }

    fun onSavedHandled() = mutableUiState.update { it.copy(saved = false) }

    private fun submit(allowUnknownDomain: Boolean) {
        val form = mutableUiState.value.form
        if (form.saving) return
        mutableUiState.updateForm {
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
                        FormChoices(form.recurrence, allowUnknownDomain, form.duplicateAccepted, form.details),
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

        EditReminderResult.NotEditable -> {
            copy(status = EditStatus.COMPLETED, form = idle)
        }

        EditReminderResult.StorageFailed -> {
            copy(form = idle.copy(storageFailed = true))
        }
    }
}

private fun MutableStateFlow<EditReminderUiState>.updateForm(change: (CreateReminderUiState) -> CreateReminderUiState) =
    update { it.copy(form = change(it.form)) }

private fun ReminderDetail?.toUiState(
    editReminder: EditReminder,
    defaultReminderTime: LocalTime,
): EditReminderUiState =
    when {
        this == null -> {
            EditReminderUiState(status = EditStatus.GONE)
        }

        status == ItemStatus.COMPLETED -> {
            EditReminderUiState(status = EditStatus.COMPLETED)
        }

        else -> {
            val repeat = RecurrenceChoice.of(frequency)
            EditReminderUiState(
                status = EditStatus.READY,
                storedRecurrence = repeat,
                storedLocal = effectiveLocal,
                form =
                    CreateReminderUiState(
                        link = url,
                        date = effectiveLocal?.toLocalDate(),
                        time = effectiveLocal?.toLocalTime() ?: defaultReminderTime,
                        navigationWarning = editReminder.hasNavigationWarning(url),
                        recurrence = repeat,
                        details = ItemDetails(title, contentType, notes),
                    ),
                postponed = isPostponed,
            )
        }
    }
