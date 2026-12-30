// SPDX-License-Identifier: AGPL-3.0-or-later

package io.github.creativedean.riffs.ui.edit

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.creativedean.riffs.R
import io.github.creativedean.riffs.ui.create.CreateReminderScreen
import io.github.creativedean.riffs.ui.create.FormCallbacks
import io.github.creativedean.riffs.ui.create.FormTexts
import io.github.creativedean.riffs.ui.create.SubmitCallbacks

/**
 * Stateful entry: [onSaved] returns to the updated detail; [onGone] runs when the reminder no longer
 * exists, so the host leaves the screen.
 */
@Composable
internal fun EditReminderRoute(
    viewModel: EditReminderViewModel,
    onSaved: () -> Unit,
    onGone: () -> Unit,
    onOpenExisting: (itemId: String) -> Unit,
    onCancel: () -> Unit,
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    LaunchedEffect(state.saved) {
        if (state.saved) {
            onSaved()
            viewModel.onSavedHandled()
        }
    }
    LaunchedEffect(state.status) {
        if (state.status == EditStatus.GONE) onGone()
    }
    EditReminderScreen(
        uiState = state,
        onRetry = viewModel::retry,
        form =
            FormCallbacks(
                viewModel::onLinkChange,
                viewModel::onDateChange,
                viewModel::onTimeChange,
                viewModel::onRecurrenceChange,
                viewModel::onDetailsChange,
            ),
        submit =
            SubmitCallbacks(
                viewModel::save,
                viewModel::confirmUnknownHost,
                viewModel::dismissUnknownHost,
                onCancel,
                viewModel::save,
                onOpenExisting,
            ),
    )
}

/** SCR-007: the create form, filled with the stored reminder, titled `edit_title`. */
@Composable
internal fun EditReminderScreen(
    uiState: EditReminderUiState,
    form: FormCallbacks,
    submit: SubmitCallbacks,
    onRetry: () -> Unit = {},
) {
    when (uiState.status) {
        EditStatus.READY -> {
            CreateReminderScreen(
                uiState = uiState.form,
                form = form,
                submit = submit,
                texts =
                    FormTexts(
                        titleRes = R.string.edit_title,
                        saveRes = R.string.save_changes,
                        storageErrorRes = R.string.edit_error,
                        noticeRes = R.string.edit_postponed_notice.takeIf { uiState.postponed },
                        recurrenceNoticeRes = R.string.edit_rule_notice.takeIf { uiState.changesRule },
                    ),
            )
        }

        EditStatus.ERROR -> {
            Notice(R.string.list_error, R.string.retry, onRetry)
        }

        EditStatus.COMPLETED -> {
            Notice(R.string.edit_completed_notice, R.string.ok, submit.onCancel)
        }

        EditStatus.LOADING, EditStatus.GONE -> {
            Notice(R.string.opening_data, null) {}
        }
    }
}

@Composable
private fun Notice(
    @StringRes title: Int,
    @StringRes action: Int?,
    onAction: () -> Unit,
) {
    Column(
        modifier = Modifier.fillMaxSize().padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(stringResource(title), style = MaterialTheme.typography.titleLarge)
        action?.let { Button(onClick = onAction, content = { Text(stringResource(it)) }) }
    }
}
