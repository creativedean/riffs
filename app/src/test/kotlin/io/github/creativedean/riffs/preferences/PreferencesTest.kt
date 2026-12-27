// SPDX-License-Identifier: AGPL-3.0-or-later

package io.github.creativedean.riffs.preferences

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.google.common.truth.Truth.assertThat
import io.github.creativedean.riffs.database.RiffsDatabase
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.time.Instant

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [PREFERENCES_TEST_SDK])
class PreferencesTest {
    private val database =
        Room.inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext(), RiffsDatabase::class.java).build()
    private val preferences = Preferences(database)

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun with_nothing_stored_no_permission_was_requested_and_there_is_no_backup() =
        runBlocking {
            val stored = preferences.observe().first()

            assertThat(stored.notificationsRequested).isFalse()
            assertThat(stored.lastBackupAt).isNull()
        }

    @Test
    fun a_change_is_kept_and_does_not_undo_an_earlier_one() =
        runBlocking {
            val at = Instant.parse("2026-11-15T12:00:00Z")

            preferences.update { it.copy(notificationsRequested = true) }
            preferences.update { it.copy(lastBackupAt = at) }

            val stored = Preferences(database).observe().first()
            assertThat(stored.notificationsRequested).isTrue()
            assertThat(stored.lastBackupAt).isEqualTo(at)
        }
}

private const val PREFERENCES_TEST_SDK = 35
