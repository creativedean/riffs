// SPDX-License-Identifier: AGPL-3.0-or-later

package io.github.creativedean.riffs.ui.detail

import androidx.compose.runtime.Immutable

/** The three steps of a delete: ask, keep, confirm. */
@Immutable
internal class DeleteActions(
    val onRequest: () -> Unit,
    val onDismiss: () -> Unit,
    val onConfirm: () -> Unit,
)

/** What can be done with the current occurrence. */
@Immutable
internal class OccurrenceActions(
    val onPostpone: () -> Unit,
    val onComplete: () -> Unit,
)

/** What the detail can ask of its host; the user's intents only, the screen never changes data itself. */
@Immutable
internal class ReminderDetailActions(
    val onOpenContent: () -> Unit,
    val onRetry: () -> Unit,
    val onRetrySchedule: () -> Unit,
    val onEdit: () -> Unit,
    val occurrence: OccurrenceActions,
    val delete: DeleteActions,
)

/** Where the detail can send the user; the host decides what each one opens. */
internal class DetailNavigation(
    val onEdit: () -> Unit,
    val onPostpone: () -> Unit,
    /** The reminder no longer exists, so the host leaves the detail. */
    val onGone: () -> Unit,
)
