// SPDX-License-Identifier: AGPL-3.0-or-later

package io.github.creativedean.riffs.ui.edit

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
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
        form = FormCallbacks(viewModel::onLinkChange, viewModel::onDateChange, viewModel::onTimeChange),
        submit =
            SubmitCallbacks(
                viewModel::save,
                viewModel::confirmUnknownHost,
                viewModel::dismissUnknownHost,
                onCancel,
                viewModel::saveAnyway,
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
) {
    if (uiState.status == EditStatus.READY) {
        CreateReminderScreen(
            uiState = uiState.form,
            form = form,
            submit = submit,
            titleRes = R.string.edit_title,
            storageErrorRes = R.string.edit_error,
        )
    } else {
        Column(
            modifier = Modifier.fillMaxSize().padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterVertically),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(stringResource(R.string.opening_data), style = MaterialTheme.typography.titleLarge)
        }
    }
}
