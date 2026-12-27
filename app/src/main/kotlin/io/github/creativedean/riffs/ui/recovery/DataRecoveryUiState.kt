// SPDX-License-Identifier: AGPL-3.0-or-later

package io.github.creativedean.riffs.ui.recovery

internal sealed interface DataRecoveryUiState {
    data object Opening : DataRecoveryUiState

    /** The data can be read; the application's screens may show. */
    data object Ready : DataRecoveryUiState

    data class Damaged(
        val confirmingDelete: Boolean = false,
    ) : DataRecoveryUiState
}

internal class DataRecoveryActions(
    val onRetry: () -> Unit,
    val onDelete: () -> Unit,
    val onKeep: () -> Unit,
    val onConfirmDelete: () -> Unit,
)
