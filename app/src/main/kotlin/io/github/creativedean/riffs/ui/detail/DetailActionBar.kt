// SPDX-License-Identifier: AGPL-3.0-or-later

package io.github.creativedean.riffs.ui.detail

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import io.github.creativedean.riffs.R

/** CMP-014: fixed, so completing and postponing never need a scroll (ux-specification.md, SCR-005). */
@Composable
internal fun ActionBar(
    completion: CompletionState,
    actions: OccurrenceActions,
) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(16.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        OutlinedButton(onClick = actions.onPostpone, modifier = Modifier.weight(1f).heightIn(min = 56.dp)) {
            Text(stringResource(R.string.postpone))
        }
        Button(
            onClick = actions.onComplete,
            enabled = completion != CompletionState.COMPLETING,
            modifier = Modifier.weight(COMPLETE_WEIGHT).heightIn(min = 56.dp),
        ) {
            Text(stringResource(R.string.complete))
        }
    }
}

@Composable
internal fun CompletionMessage(completion: CompletionState) {
    when (completion) {
        CompletionState.DONE -> LiveMessage(R.string.complete_success)
        CompletionState.FAILED -> LiveMessage(R.string.complete_error, MaterialTheme.colorScheme.error)
        CompletionState.IDLE, CompletionState.COMPLETING -> Unit
    }
}

private const val COMPLETE_WEIGHT = 1.4f
