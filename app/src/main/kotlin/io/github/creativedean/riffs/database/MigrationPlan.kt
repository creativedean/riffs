// SPDX-License-Identifier: AGPL-3.0-or-later

package io.github.creativedean.riffs.database

import androidx.room.migration.Migration

/**
 * Whether moving a file from [fromVersion] to [toVersion] would run one of [destructive] migrations.
 * A destructive migration is never run inside the database open: the application exports a backup
 * and asks for confirmation first (docs/data-model.md §5).
 */
internal fun pendingDestructiveMigration(
    fromVersion: Int,
    toVersion: Int,
    destructive: Array<Migration>,
): Boolean =
    fromVersion in 1 until toVersion &&
        destructive.any { it.startVersion >= fromVersion && it.startVersion < toVersion }
