// SPDX-License-Identifier: AGPL-3.0-or-later

package io.github.creativedean.riffs.preferences

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

@Dao
internal interface PreferencesDao {
    @Query("SELECT * FROM preferences WHERE id = $PREFERENCES_ID")
    fun observe(): Flow<PreferencesEntity?>

    @Query("SELECT * FROM preferences WHERE id = $PREFERENCES_ID")
    suspend fun read(): PreferencesEntity?

    @Upsert
    suspend fun upsert(preferences: PreferencesEntity)
}
