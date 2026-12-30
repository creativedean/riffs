// SPDX-License-Identifier: AGPL-3.0-or-later

package io.github.creativedean.riffs.ui.create

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.github.creativedean.riffs.capture.CreateReminder
import io.github.creativedean.riffs.capture.CreateReminderResult
import io.github.creativedean.riffs.capture.FormChoices
import io.github.creativedean.riffs.capture.SharedContent
import io.github.creativedean.riffs.capture.UrlError
import io.github.creativedean.riffs.database.StorageFailure
import io.github.creativedean.riffs.items.ItemDetails
import io.github.creativedean.riffs.recurrence.RecurrenceChoice
import io.github.creativedean.riffs.reminders.FirstReminderSchedule
import io.github.creativedean.riffs.reminders.ScheduleError
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDate
import java.time.LocalTime

/** Everything the create form shows. Errors are cleared by the field that fixes them. */
internal data class CreateReminderUiState(
    val link: String = "",
    val date: LocalDate? = null,
    val time: LocalTime = LocalTime.MIDNIGHT,
    /** SCR-004: saved with the form, as a rule anchored on the date and time above. */
    val recurrence: RecurrenceChoice = RecurrenceChoice.NONE,
    /** The optional name, content type and notes, as typed; trimmed when saved. */
    val details: ItemDetails = ItemDetails(),
    val linkError: UrlError? = null,
    val scheduleError: ScheduleError? = null,
    /** Non-blocking: the link is a home, feed, search or results page. */
    val navigationWarning: Boolean = false,
    /** The host that needs an explicit confirmation before saving; null when no prompt is open. */
    val unknownHost: String? = null,
    /** The saved item whose link is equivalent: shows the non-blocking duplicate warning; null when none. */
    val duplicateOf: String? = null,
    /** The user chose to save anyway for this link text, so the duplicate is not reported again. */
    val duplicateAccepted: Boolean = false,
    val saving: Boolean = false,
    val storageFailed: Boolean = false,
    /** Set once the reminder is stored; the screen opens the detail, then calls `onCreatedHandled`. */
    val createdItemId: String? = null,
    /** The first reminder was stored with notifications off: explain and ask before leaving the form. */
    val askNotifications: Boolean = false,
)

internal class CreateReminderViewModel(
    private val createReminder: CreateReminder,
    schedule: FirstReminderSchedule,
    defaultReminderTime: LocalTime,
    private val notificationsEnabled: () -> Boolean,
    private val recordPermissionRequest: suspend () -> Unit,
    received: SharedContent? = null,
) : ViewModel() {
    private val mutableUiState =
        MutableStateFlow(initialState(schedule, defaultReminderTime).receiving(received, createReminder))
    val uiState: StateFlow<CreateReminderUiState> = mutableUiState.asStateFlow()

    fun onLinkChange(link: String) =
        mutableUiState.update {
            it.copy(
                link = link,
                linkError = null,
                navigationWarning = createReminder.hasNavigationWarning(link),
                unknownHost = null,
                duplicateOf = null,
                duplicateAccepted = false,
                storageFailed = false,
            )
        }

    fun onDateChange(date: LocalDate?) =
        mutableUiState.update { it.copy(date = date, scheduleError = null, storageFailed = false) }

    fun onTimeChange(time: LocalTime) =
        mutableUiState.update { it.copy(time = time, scheduleError = null, storageFailed = false) }

    fun onRecurrenceChange(choice: RecurrenceChoice) = mutableUiState.update { it.copy(recurrence = choice) }

    fun onDetailsChange(details: ItemDetails) =
        mutableUiState.update { it.copy(details = details, storageFailed = false) }

    /**
     * Also the "save anyway" of the duplicate warning: saving while it is shown means the user has
     * read it and goes on.
     */
    fun save() {
        if (mutableUiState.value.duplicateOf != null) mutableUiState.update { it.copy(duplicateAccepted = true) }
        submit(allowUnknownDomain = false)
    }

    fun confirmUnknownHost() = submit(allowUnknownDomain = true)

    /** Cancelling keeps the form as typed and stores nothing; the next save asks again. */
    fun dismissUnknownHost() = mutableUiState.update { it.copy(unknownHost = null) }

    /**
     * The user answered the rationale; the screen may now leave. [promptShown] when the system was
     * asked, which is recorded so Settings no longer says the permission is not set.
     */
    fun onNotificationsAnswered(promptShown: Boolean = false) {
        mutableUiState.update { it.copy(askNotifications = false) }
        if (!promptShown) return
        // The answer also leaves the form, which cancels this scope before the write may have ended.
        viewModelScope.launch {
            try {
                withContext(NonCancellable) { recordPermissionRequest() }
            } catch (_: StorageFailure) {
                // Only the status in Settings stays as it was.
            }
        }
    }

    fun onCreatedHandled() = mutableUiState.update { it.copy(createdItemId = null) }

    private fun submit(allowUnknownDomain: Boolean) {
        val form = mutableUiState.value
        if (form.saving) return
        mutableUiState.update {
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
                    createReminder.create(
                        form.link,
                        form.date,
                        form.time,
                        FormChoices(form.recurrence, allowUnknownDomain, form.duplicateAccepted, form.details),
                    )
                } catch (cancelled: CancellationException) {
                    throw cancelled
                } catch (_: Exception) {
                    // Whatever the failure, the button must be free again and the form kept as typed.
                    CreateReminderResult.StorageFailed
                }
            mutableUiState.update { it.after(result, result.asksNotifications(notificationsEnabled())) }
        }
    }
}

private fun CreateReminderResult.asksNotifications(enabled: Boolean): Boolean =
    this is CreateReminderResult.Created && firstReminder && !enabled

private fun CreateReminderUiState.after(
    result: CreateReminderResult,
    askNotifications: Boolean,
): CreateReminderUiState =
    when (result) {
        is CreateReminderResult.Created -> {
            copy(saving = false, createdItemId = result.itemId, askNotifications = askNotifications)
        }

        is CreateReminderResult.NeedsDomainConfirmation -> {
            copy(saving = false, unknownHost = result.host)
        }

        is CreateReminderResult.DuplicateFound -> {
            copy(saving = false, duplicateOf = result.existingItemId)
        }

        is CreateReminderResult.Rejected -> {
            copy(
                saving = false,
                linkError = result.link,
                scheduleError = result.schedule,
            )
        }

        CreateReminderResult.StorageFailed -> {
            copy(saving = false, storageFailed = true)
        }
    }

private fun initialState(
    schedule: FirstReminderSchedule,
    defaultReminderTime: LocalTime,
): CreateReminderUiState {
    val first = schedule.initial(defaultReminderTime)
    return CreateReminderUiState(date = first.toLocalDate(), time = first.toLocalTime())
}

/** The form as a share from another application opens it (SCR-003). */
private fun CreateReminderUiState.receiving(
    shared: SharedContent?,
    createReminder: CreateReminder,
): CreateReminderUiState =
    when (shared) {
        is SharedContent.Link -> {
            copy(link = shared.url, navigationWarning = createReminder.hasNavigationWarning(shared.url))
        }

        is SharedContent.NoLink -> {
            copy(link = shared.text, linkError = UrlError.InvalidUrl)
        }

        SharedContent.TooLarge, null -> {
            this
        }
    }
