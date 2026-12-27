// SPDX-License-Identifier: AGPL-3.0-or-later

package io.github.creativedean.riffs.preferences

import androidx.room.Entity
import androidx.room.PrimaryKey
import java.time.Instant

internal const val PREFERENCES_ID = 1

/** The single row of `preferences` (docs/data-model.md §2); no row reads as these defaults. */
@Entity(tableName = "preferences")
internal data class PreferencesEntity(
    @PrimaryKey val id: Int = PREFERENCES_ID,
    val notificationsRequested: Boolean = false,
    val lastBackupAt: Instant? = null,
)
