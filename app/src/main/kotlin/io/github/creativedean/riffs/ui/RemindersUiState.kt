// SPDX-License-Identifier: AGPL-3.0-or-later

package io.github.creativedean.riffs.ui

import androidx.compose.runtime.Immutable
import io.github.creativedean.riffs.items.ContentType
import io.github.creativedean.riffs.recurrence.RecurrenceChoice
import io.github.creativedean.riffs.reminders.AgendaGroup
import java.time.LocalDateTime

/** What SCR-001 renders; every state has a screen (docs/conventions.md §1.15). */
internal sealed interface RemindersUiState {
    data object Loading : RemindersUiState

    data object Empty : RemindersUiState

    data object Error : RemindersUiState

    @Immutable
    data class Content(
        val sections: List<ReminderSectionUi>,
    ) : RemindersUiState
}

@Immutable
internal data class ReminderSectionUi(
    val group: AgendaGroup,
    val cards: List<ReminderCardUi>,
)

/** [effectiveLocal] is wall-clock time in the reminder's own zone; it is null once completed. */
@Immutable
internal data class ReminderCardUi(
    val itemId: String,
    val title: String,
    val effectiveLocal: LocalDateTime?,
    val isOverdue: Boolean,
    val isPostponed: Boolean,
    val recurrence: RecurrenceChoice = RecurrenceChoice.NONE,
    val contentType: ContentType? = null,
)
