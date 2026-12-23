// SPDX-License-Identifier: AGPL-3.0-or-later

package io.github.creativedean.riffs.ui.postpone

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.creativedean.riffs.R
import io.github.creativedean.riffs.ui.create.CreateReminderUiState
import io.github.creativedean.riffs.ui.create.ScheduleFields

/**
 * Stateful entry: [onPostponed] returns to the updated detail; [onGone] runs when the reminder no
 * longer exists, so the host leaves the screen.
 */
@Composable
internal fun PostponeRoute(
    viewModel: PostponeViewModel,
    onPostponed: () -> Unit,
    onGone: () -> Unit,
    onCancel: () -> Unit,
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    LaunchedEffect(state.done) {
        if (state.done) {
            onPostponed()
            viewModel.onDoneHandled()
        }
    }
    LaunchedEffect(state.gone) {
        if (state.gone) onGone()
    }
    PostponeScreen(
        state,
        PostponeCallbacks(
            viewModel::choose,
            viewModel::startPicking,
            viewModel::onDateChange,
            viewModel::onTimeChange,
            viewModel::confirm,
            onCancel,
        ),
    )
}

/** SCR-006: quick options that apply at once, and a custom date that needs its own confirmation. */
@Composable
internal fun PostponeScreen(
    uiState: PostponeUiState,
    callbacks: PostponeCallbacks,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(stringResource(R.string.postpone_title), style = MaterialTheme.typography.headlineSmall)
        Text(stringResource(R.string.postpone_keeps), style = MaterialTheme.typography.bodyMedium)
        val enabled = !uiState.saving
        uiState.options.laterToday?.let { later ->
            QuickOption(R.string.postpone_later_today, enabled) { callbacks.onChoose(later) }
        }
        QuickOption(R.string.postpone_tomorrow, enabled) { callbacks.onChoose(uiState.options.tomorrow) }
        QuickOption(R.string.postpone_week, enabled) { callbacks.onChoose(uiState.options.inSevenDays) }
        if (uiState.picking) {
            ScheduleFields(
                CreateReminderUiState(date = uiState.date, time = uiState.time, scheduleError = uiState.scheduleError),
                callbacks.onDateChange,
                callbacks.onTimeChange,
            )
            // Confirm only appears after a date is chosen (ux-specification.md, SCR-006).
            if (uiState.date != null) {
                Button(
                    onClick = callbacks.onConfirm,
                    enabled = enabled,
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                ) {
                    Text(stringResource(R.string.postpone))
                }
            }
        } else {
            QuickOption(R.string.postpone_pick, enabled, callbacks.onPick)
            // A quick option is refused when the screen stayed open past its time.
            if (uiState.scheduleError != null) ErrorMessage(R.string.past_date)
        }
        if (uiState.storageFailed) ErrorMessage(R.string.postpone_error)
        TextButton(onClick = callbacks.onCancel) { Text(stringResource(R.string.cancel)) }
    }
}

@Composable
private fun QuickOption(
    label: Int,
    enabled: Boolean,
    onClick: () -> Unit,
) {
    OutlinedButton(
        onClick = onClick,
        enabled = enabled,
        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
    ) {
        Text(stringResource(label))
    }
}

@Composable
private fun ErrorMessage(
    @StringRes message: Int,
) {
    Text(
        text = stringResource(message),
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.error,
        modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
    )
}
