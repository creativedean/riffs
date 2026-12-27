// SPDX-License-Identifier: AGPL-3.0-or-later

package io.github.creativedean.riffs.backup

/**
 * Stable, machine-readable outcome of an import (docs/api.md §2). The UI maps each code to a key in
 * `ui-copy.md`; an error never carries the file path, a URL, a title or notes.
 */
internal enum class ImportError(
    val code: String,
) {
    INVALID_JSON("invalid_json"),
    UNSUPPORTED_SCHEMA_VERSION("unsupported_schema_version"),
    INVALID_DOCUMENT("invalid_document"),
    DUPLICATE_ID("duplicate_id"),
    DANGLING_REFERENCE("dangling_reference"),
    INVALID_STATE("invalid_state"),
    FILE_TOO_LARGE("file_too_large"),
    IO_ERROR("io_error"),
    SCHEDULE_ERROR("schedule_error"),
}

internal sealed interface ImportResult {
    data object Success : ImportResult

    /** The document was rejected and no data changed. */
    data class Rejected(
        val error: ImportError,
    ) : ImportResult

    /** The data was committed, but rebuilding the alarms failed; the restored data stays in place. */
    data class RestoredWithoutSchedule(
        val error: ImportError,
    ) : ImportResult
}
