// SPDX-License-Identifier: AGPL-3.0-or-later

package io.github.creativedean.riffs.ui.recovery

import androidx.annotation.StringRes
import io.github.creativedean.riffs.R

/** The outcome of the last migration backup, with the copy that reports it (docs/ui-copy.md). */
internal enum class MigrationMessage(
    @StringRes val text: Int,
) {
    EXPORT_SUCCESS(R.string.export_success),
    EXPORT_CANCELLED(R.string.export_cancelled),
    EXPORT_TOO_LARGE(R.string.export_too_large),
    EXPORT_ERROR(R.string.export_error),
    EXPORT_PARTIAL(R.string.export_partial_warning),
}

internal sealed interface DataRecoveryUiState {
    data object Opening : DataRecoveryUiState

    /** The data can be read; the application's screens may show. */
    data object Ready : DataRecoveryUiState

    /** The file could not be opened for now: retry only, never deletion. */
    data object Unavailable : DataRecoveryUiState

    data class Damaged(
        val confirmingDelete: Boolean = false,
    ) : DataRecoveryUiState

    /**
     * The file needs a destructive migration. It stays on the old schema until a backup is exported
     * ([exported]) and the user confirms the update ([confirming]).
     */
    data class MigrationRequired(
        val exported: Boolean = false,
        val confirming: Boolean = false,
        val exporting: Boolean = false,
        val message: MigrationMessage? = null,
    ) : DataRecoveryUiState
}

internal class DataRecoveryActions(
    val onRetry: () -> Unit,
    val onDelete: () -> Unit,
    val onKeep: () -> Unit,
    val onConfirmDelete: () -> Unit,
    val migration: MigrationActions = MigrationActions({}, {}, {}),
)

internal class MigrationActions(
    val onExport: () -> Unit,
    val onMigrate: () -> Unit,
    val onConfirmMigrate: () -> Unit,
)
