// SPDX-License-Identifier: AGPL-3.0-or-later

package io.github.creativedean.riffs.ui.detail

import androidx.annotation.StringRes
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.creativedean.riffs.R
import io.github.creativedean.riffs.recurrence.RecurrenceChoice
import io.github.creativedean.riffs.reminders.OccurrenceState
import io.github.creativedean.riffs.ui.label
import io.github.creativedean.riffs.ui.recurrence.summary
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter

/** Stateful entry: owns nothing but the wiring. */
@Composable
internal fun ReminderDetailRoute(
    viewModel: ReminderDetailViewModel,
    navigation: DetailNavigation,
    modifier: Modifier = Modifier,
    notice: Int? = null,
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    LaunchedEffect(state) {
        if (state == ReminderDetailUiState.Gone) navigation.onGone()
    }
    val actions =
        remember(viewModel) {
            ReminderDetailActions(
                onOpenContent = viewModel::openContent,
                onRetry = viewModel::retry,
                onRetrySchedule = viewModel::retrySchedule,
                onEdit = {
                    viewModel.dismissCompletion()
                    navigation.onEdit()
                },
                occurrence =
                    OccurrenceActions(
                        onPostpone = {
                            viewModel.dismissCompletion()
                            navigation.onPostpone()
                        },
                        onComplete = viewModel::complete,
                    ),
                delete = DeleteActions(viewModel::requestDelete, viewModel::dismissDelete, viewModel::confirmDelete),
            )
        }
    ReminderDetailContent(state, actions, modifier, notice)
}

@Composable
internal fun ReminderDetailContent(
    uiState: ReminderDetailUiState,
    actions: ReminderDetailActions,
    modifier: Modifier = Modifier,
    notice: Int? = null,
) {
    when (uiState) {
        ReminderDetailUiState.Loading, ReminderDetailUiState.Gone -> {
            Notice(R.string.opening_data, null, {}, modifier)
        }

        ReminderDetailUiState.Error -> {
            Notice(R.string.list_error, R.string.retry, actions.onRetry, modifier)
        }

        is ReminderDetailUiState.Content -> {
            Facts(uiState.detail, actions, notice, modifier)
            if (uiState.detail.deletion == DeletionState.CONFIRMING) {
                DeleteConfirmation(uiState.detail.title, actions.delete.onDismiss, actions.delete.onConfirm)
            }
        }
    }
}

@Composable
private fun Notice(
    @StringRes title: Int,
    @StringRes action: Int?,
    onAction: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.fillMaxSize().padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(stringResource(title), style = MaterialTheme.typography.titleLarge)
        action?.let { Button(onClick = onAction) { Text(stringResource(it)) } }
    }
}

@Composable
private fun Facts(
    detail: ReminderDetailUi,
    actions: ReminderDetailActions,
    notice: Int?,
    modifier: Modifier = Modifier,
) {
    // A completed item has no schedule to change (docs/ARCHITECTURE.md, `reminders`).
    val scheduled = detail.state != OccurrenceState.COMPLETED
    Scaffold(
        modifier = modifier.fillMaxSize(),
        bottomBar = {
            if (scheduled) ActionBar(detail.completion, actions.occurrence)
        },
    ) { padding ->
        Column(
            modifier =
                Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(detail.title, style = MaterialTheme.typography.headlineSmall)
            HorizontalDivider()
            detail.effectiveLocal?.let { Fact(R.string.label_next_occurrence, it.format(DATE_LINE)) }
            if (detail.recurrence != RecurrenceChoice.NONE) {
                Fact(R.string.label_recurrence, stringResource(detail.recurrence.summary()))
            }
            Fact(R.string.label_state, stateText(detail.state))
            notice?.let { LiveMessage(it) }
            CompletionMessage(detail.completion)
            ScheduleNotice(detail.schedule, actions.onRetrySchedule)
            detail.lastCompleted?.let { Fact(R.string.last_completed, it.format(DATE_LINE)) }
            Fact(R.string.label_saved, detail.savedAt.format(DATE_LINE))
            detail.contentType?.let { Fact(R.string.field_type, stringResource(it.label())) }
            detail.notes?.let { Fact(R.string.field_notes, it) }
            HorizontalDivider()
            OpenContentRow(detail.url.takeIf { it != detail.title }, actions.onOpenContent)
            if (detail.openFailed) LiveMessage(R.string.open_content_error, MaterialTheme.colorScheme.error)
            if (scheduled) {
                OutlinedButton(onClick = actions.onEdit, modifier = Modifier.heightIn(min = 48.dp)) {
                    Text(stringResource(R.string.edit))
                }
            }
            HorizontalDivider()
            // Outlined, never filled: the destructive action must not look like the primary one.
            OutlinedButton(
                onClick = actions.delete.onRequest,
                enabled = detail.deletion != DeletionState.DELETING,
                modifier = Modifier.heightIn(min = 48.dp),
            ) {
                Text(stringResource(R.string.delete))
            }
            if (detail.deletion == DeletionState.FAILED) DeleteErrorMessage()
        }
    }
}

/**
 * SCR-008. "Keep reminder" is the filled button and takes the first focus; "Delete" is outlined.
 * Back and a tap outside also keep the reminder.
 */
@Composable
private fun DeleteConfirmation(
    name: String,
    onKeep: () -> Unit,
    onDelete: () -> Unit,
) {
    val keepFocus = remember { FocusRequester() }
    AlertDialog(
        onDismissRequest = onKeep,
        title = { Text(stringResource(R.string.delete_title)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(name, style = MaterialTheme.typography.titleMedium)
                Text(stringResource(R.string.delete_body))
            }
        },
        confirmButton = {
            // Inside the dialog's own composition, where the button is attached to the focus tree.
            LaunchedEffect(Unit) { keepFocus.requestFocus() }
            Button(onClick = onKeep, modifier = Modifier.focusRequester(keepFocus)) {
                Text(stringResource(R.string.delete_keep))
            }
        },
        dismissButton = {
            OutlinedButton(onClick = onDelete) { Text(stringResource(R.string.delete)) }
        },
    )
}

/** Announced when it appears; the reminder above is untouched and the delete can be tried again. */
@Composable
private fun DeleteErrorMessage() {
    Text(
        text = stringResource(R.string.delete_error),
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.error,
        modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
    )
}

@Composable
private fun Fact(
    @StringRes label: Int,
    value: String,
) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
            stringResource(label),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(value, style = MaterialTheme.typography.bodyLarge)
    }
}

/**
 * The link row of the facts list (SCR-005), labelled `open_content`: the whole row is the tap
 * target, at least 48 dp tall. The link shows under it only when the title is not already the link.
 */
@Composable
private fun OpenContentRow(
    link: String?,
    onOpenContent: () -> Unit,
) {
    Column(
        modifier =
            Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .clickable(role = Role.Button, onClick = onOpenContent)
                .padding(vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Text(
            text = stringResource(R.string.open_content),
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.primary,
        )
        link?.let { Text(it, style = MaterialTheme.typography.bodyMedium) }
    }
}

/**
 * A message announced when it appears, such as `save_success`, `updated_success` or `postpone_success`
 * once after returning to the detail, or `open_content_error` until the next attempt, with the
 * reminder above untouched.
 */
@Composable
internal fun LiveMessage(
    @StringRes message: Int,
    color: Color = Color.Unspecified,
) {
    Text(
        text = stringResource(message),
        style = MaterialTheme.typography.bodyMedium,
        color = color,
        modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
    )
}

@Composable
private fun stateText(state: OccurrenceState): String =
    stringResource(
        when (state) {
            OccurrenceState.PENDING -> R.string.state_pending
            OccurrenceState.OVERDUE -> R.string.state_overdue
            OccurrenceState.POSTPONED -> R.string.state_postponed
            OccurrenceState.COMPLETED -> R.string.item_completed
        },
    )

// 24-hour clock (docs/ui-copy.md §4); the month name follows the device locale.
private fun LocalDateTime.format(formatter: DateTimeFormatter): String = formatter.format(this)

private val DATE_LINE: DateTimeFormatter = DateTimeFormatter.ofPattern("d MMM yyyy, HH:mm")
