// SPDX-License-Identifier: AGPL-3.0-or-later

package io.github.creativedean.riffs.database

import androidx.room.testing.MigrationTestHelper
import androidx.test.platform.app.InstrumentationRegistry
import com.google.common.truth.Truth.assertThat
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [SCHEMA_TEST_SDK])
class RiffsDatabaseSchemaTest {
    @get:Rule
    val helper =
        MigrationTestHelper(InstrumentationRegistry.getInstrumentation(), RiffsDatabase::class.java)

    @Test
    fun exported_schema_version_1_is_the_one_the_entities_declare() {
        helper.createDatabase(TEST_DATABASE, 1).close()

        // No migrations are needed at the same version: Room validates the file against 1.json.
        helper.runMigrationsAndValidate(TEST_DATABASE, 1, true).close()
    }

    @Test
    fun a_row_written_at_version_1_survives_reopening_with_validation() {
        helper.createDatabase(TEST_DATABASE, 1).apply {
            execSQL(
                "INSERT INTO items (id, url, status, createdAt, updatedAt) " +
                    "VALUES ('00000000-0000-4000-8000-000000000001', 'https://example.com/a', 'active', 1, 1)",
            )
            close()
        }

        helper.runMigrationsAndValidate(TEST_DATABASE, 1, true).use { db ->
            db.query("SELECT url, status FROM items").use { cursor ->
                assertThat(cursor.count).isEqualTo(1)
                cursor.moveToFirst()
                assertThat(cursor.getString(0)).isEqualTo("https://example.com/a")
                assertThat(cursor.getString(1)).isEqualTo("active")
            }
        }
    }

    @Test
    fun the_database_declares_the_version_of_the_latest_exported_schema() {
        assertThat(RiffsDatabase.VERSION).isEqualTo(1)
    }

    private companion object {
        const val TEST_DATABASE = "riffs-schema-test"
    }
}

private const val SCHEMA_TEST_SDK = 35
