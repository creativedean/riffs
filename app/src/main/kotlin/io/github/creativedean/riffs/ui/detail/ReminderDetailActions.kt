// SPDX-License-Identifier: AGPL-3.0-or-later

package io.github.creativedean.riffs.ui.detail

import androidx.compose.runtime.Immutable

/** What the detail can ask of its host; the user's intents only, the screen never changes data itself. */
@Immutable
internal class ReminderDetailActions(
    val onOpenContent: () -> Unit,
    val onRetry: () -> Unit,
    val onEdit: () -> Unit,
    val onRequestDelete: () -> Unit,
    val onDismissDelete: () -> Unit,
    val onConfirmDelete: () -> Unit,
)
