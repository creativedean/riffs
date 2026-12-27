// SPDX-License-Identifier: AGPL-3.0-or-later

package io.github.creativedean.riffs.preferences

import androidx.room.withTransaction
import io.github.creativedean.riffs.database.RiffsDatabase
import io.github.creativedean.riffs.database.storageGuarded
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/**
 * The owner of the `preferences` table. It lives in the application database, so deleting the local
 * data deletes it too; the backup neither carries nor replaces what this device recorded.
 */
internal class Preferences(
    private val database: RiffsDatabase,
) {
    fun observe(): Flow<PreferencesEntity> =
        database
            .preferencesDao()
            .observe()
            .map { it ?: PreferencesEntity() }
            .storageGuarded()

    /** Reads and writes in one transaction, so two changes to different values do not undo each other. */
    suspend fun update(change: (PreferencesEntity) -> PreferencesEntity) {
        storageGuarded {
            database.withTransaction {
                val dao = database.preferencesDao()
                dao.upsert(change(dao.read() ?: PreferencesEntity()))
            }
        }
    }
}
