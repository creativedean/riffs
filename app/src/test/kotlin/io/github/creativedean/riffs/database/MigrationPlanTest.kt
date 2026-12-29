// SPDX-License-Identifier: AGPL-3.0-or-later

package io.github.creativedean.riffs.database

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.google.common.truth.Truth.assertThat
import org.junit.Test

class MigrationPlanTest {
    private val destructiveFromFour =
        object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) = Unit
        }

    @Test
    fun a_destructive_step_after_the_file_version_needs_confirmation() {
        assertThat(pendingDestructiveMigration(4, 5, arrayOf(destructiveFromFour))).isTrue()
        assertThat(pendingDestructiveMigration(1, 5, arrayOf(destructiveFromFour))).isTrue()
    }

    @Test
    fun the_migrations_already_applied_do_not_need_confirmation() {
        assertThat(pendingDestructiveMigration(5, 5, arrayOf(destructiveFromFour))).isFalse()
        assertThat(pendingDestructiveMigration(3, 4, arrayOf(destructiveFromFour))).isFalse()
    }

    @Test
    fun an_additive_step_does_not_need_confirmation() {
        assertThat(pendingDestructiveMigration(1, RiffsDatabase.VERSION, emptyArray())).isFalse()
    }

    @Test
    fun every_version_between_one_and_the_latest_has_exactly_one_migration() {
        val steps = RiffsDatabase.MIGRATIONS.toList() + RiffsDatabase.DESTRUCTIVE_MIGRATIONS
        (1 until RiffsDatabase.VERSION).forEach { version ->
            val step = steps.filter { it.startVersion == version && it.endVersion == version + 1 }
            assertThat(step).hasSize(1)
        }
        assertThat(steps.flatMap { listOf(it.startVersion, it.endVersion) }.max()).isEqualTo(RiffsDatabase.VERSION)
        assertThat(RiffsDatabase.DESTRUCTIVE_MIGRATIONS).isEmpty()
    }
}
