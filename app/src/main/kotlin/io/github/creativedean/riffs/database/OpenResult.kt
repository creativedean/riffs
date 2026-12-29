// SPDX-License-Identifier: AGPL-3.0-or-later

package io.github.creativedean.riffs.database

/** What opening the file found (FR-BKP-007). Only [DAMAGED] lets the user delete it. */
internal enum class OpenResult {
    READABLE,

    /** The device or the storage refused to open the file; nothing says its content is bad. */
    UNAVAILABLE,

    /** Corrupt, not a database, or a schema that cannot be migrated or verified. */
    DAMAGED,

    /** The file needs a destructive migration: the user exports a backup and confirms it first. */
    MIGRATION_REQUIRED,
}
