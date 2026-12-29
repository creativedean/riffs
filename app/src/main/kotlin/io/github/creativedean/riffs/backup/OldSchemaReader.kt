// SPDX-License-Identifier: AGPL-3.0-or-later

package io.github.creativedean.riffs.backup

import java.time.Instant

/**
 * Reads the source entities of the database file as it is before a destructive migration, while
 * Room still cannot open it. The document it returns is the same versioned backup contract.
 */
internal fun interface OldSchemaReader {
    /** Null when the file cannot be read; the migration then does not run. */
    fun read(
        path: String,
        now: Instant,
    ): BackupDocument?
}
