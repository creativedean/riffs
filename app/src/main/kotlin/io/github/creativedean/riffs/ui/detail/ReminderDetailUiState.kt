// SPDX-License-Identifier: AGPL-3.0-or-later

package io.github.creativedean.riffs.ui.detail

import androidx.compose.runtime.Immutable
import io.github.creativedean.riffs.items.ContentType
import io.github.creativedean.riffs.recurrence.RecurrenceChoice
import io.github.creativedean.riffs.reminders.OccurrenceState
import java.time.LocalDateTime

/** What SCR-005 renders; every state has a screen (docs/conventions.md §1.15). */
internal sealed interface ReminderDetailUiState {
    data object Loading : ReminderDetailUiState

    /** The reminder no longer exists, for instance after a delete; the host leaves the screen. */
    data object Gone : ReminderDetailUiState

    data object Error : ReminderDetailUiState

    @Immutable
    data class Content(
        val detail: ReminderDetailUi,
    ) : ReminderDetailUiState
}

/** Where a delete stands. The reminder is only removed once the storage confirms it. */
internal enum class DeletionState {
    IDLE,

    /** The confirmation dialog is open; nothing is deleted yet. */
    CONFIRMING,

    DELETING,

    /** The last attempt failed; the reminder is untouched and the delete can be tried again. */
    FAILED,
}

/** Where "Complete" stands; the dates shown always come from the stored reminder. */
internal enum class CompletionState {
    IDLE,
    COMPLETING,
    DONE,

    /** The write failed; the item and the occurrence are untouched. */
    FAILED,
}

/** What the detail says about the item's alarm (SCR-005, FR-NOT-001). */
internal enum class ScheduleState {
    OK,

    /** The last attempt to schedule was refused; the reminder is kept and the user can retry. */
    FAILED,

    /** A retry succeeded: the alarm now matches the reminder. */
    RESTORED,
}

/**
 * [openFailed] is true after an attempt to open the content failed; the reminder is untouched.
 * Dates are wall-clock time: [savedAt] in the device zone, [effectiveLocal] in the reminder's own
 * zone. [effectiveLocal] is null once the item is completed.
 */
@Immutable
internal data class ReminderDetailUi(
    val itemId: String,
    /** The name the user wrote, or else the link. */
    val title: String,
    val url: String,
    val savedAt: LocalDateTime,
    val effectiveLocal: LocalDateTime?,
    val state: OccurrenceState,
    val lastCompleted: LocalDateTime?,
    val openFailed: Boolean,
    val deletion: DeletionState,
    val schedule: ScheduleState,
    val recurrence: RecurrenceChoice = RecurrenceChoice.NONE,
    val completion: CompletionState = CompletionState.IDLE,
    val contentType: ContentType? = null,
    val notes: String? = null,
)
