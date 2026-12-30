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
    fun exported_schema_version_4_is_the_one_the_entities_declare() {
        helper.createDatabase(TEST_DATABASE, RiffsDatabase.VERSION).close()

        // No migration runs at the latest version: Room validates the file against the latest schema.
        helper.runMigrationsAndValidate(TEST_DATABASE, RiffsDatabase.VERSION, true).close()
    }

    @Test
    fun version_1_data_survives_the_migrations_to_the_latest_schema() {
        helper.createDatabase(TEST_DATABASE, 1).apply {
            execSQL(
                "INSERT INTO items (id, url, status, createdAt, updatedAt) " +
                    "VALUES ('00000000-0000-4000-8000-000000000001', 'https://example.com/a', 'active', 1, 1)",
            )
            close()
        }

        helper
            .runMigrationsAndValidate(TEST_DATABASE, RiffsDatabase.VERSION, true, *RiffsDatabase.MIGRATIONS)
            .use { db ->
                db.execSQL(
                    "INSERT INTO reminders (itemId, ruleId, effectiveLocal, zoneId, isPostponed, " +
                        "lastCompletedAt, createdAt, updatedAt) VALUES " +
                        "('00000000-0000-4000-8000-000000000001', NULL, '2026-11-20T09:00', " +
                        "'Europe/Lisbon', 0, NULL, 1, 1)",
                )
                db
                    .query(
                        "SELECT url, (SELECT COUNT(*) FROM reminders), " +
                            "(SELECT COUNT(*) FROM recurrence_rules), (SELECT COUNT(*) FROM preferences) " +
                            "FROM items",
                    ).use { cursor ->
                        assertThat(cursor.count).isEqualTo(1)
                        cursor.moveToFirst()
                        assertThat(cursor.getString(0)).isEqualTo("https://example.com/a")
                        assertThat(cursor.getInt(1)).isEqualTo(1)
                        assertThat(cursor.getInt(2)).isEqualTo(0)
                        assertThat(cursor.getInt(3)).isEqualTo(0)
                    }
            }
    }

    @Test
    fun version_2_data_survives_the_migrations_to_the_latest_schema() {
        helper.createDatabase(TEST_DATABASE, 2).apply {
            execSQL(
                "INSERT INTO items (id, url, status, createdAt, updatedAt) " +
                    "VALUES ('00000000-0000-4000-8000-000000000001', 'https://example.com/a', 'active', 1, 1)",
            )
            execSQL(
                "INSERT INTO reminders (itemId, ruleId, effectiveLocal, zoneId, isPostponed, " +
                    "lastCompletedAt, createdAt, updatedAt) VALUES " +
                    "('00000000-0000-4000-8000-000000000001', NULL, '2026-11-20T09:00', " +
                    "'Europe/Lisbon', 0, NULL, 1, 1)",
            )
            close()
        }

        helper
            .runMigrationsAndValidate(TEST_DATABASE, RiffsDatabase.VERSION, true, *RiffsDatabase.MIGRATIONS)
            .use { db ->
                val query = "SELECT effectiveLocal, zoneId, (SELECT COUNT(*) FROM preferences) FROM reminders"
                db.query(query).use { cursor ->
                    assertThat(cursor.count).isEqualTo(1)
                    cursor.moveToFirst()
                    assertThat(cursor.getString(0)).isEqualTo("2026-11-20T09:00")
                    assertThat(cursor.getString(1)).isEqualTo("Europe/Lisbon")
                    assertThat(cursor.getInt(2)).isEqualTo(0)
                }
            }
    }

    @Test
    fun version_2_data_survives_the_recurrence_rule_migration() {
        helper.createDatabase(TEST_DATABASE, 2).apply {
            execSQL(
                "INSERT INTO items (id, url, status, createdAt, updatedAt) " +
                    "VALUES ('00000000-0000-4000-8000-000000000001', 'https://example.com/a', 'active', 1, 1)",
            )
            execSQL(
                "INSERT INTO reminders (itemId, ruleId, effectiveLocal, zoneId, isPostponed, " +
                    "lastCompletedAt, createdAt, updatedAt) VALUES " +
                    "('00000000-0000-4000-8000-000000000001', NULL, '2026-11-20T09:00', " +
                    "'Europe/Lisbon', 0, NULL, 1, 1)",
            )
            close()
        }

        helper.runMigrationsAndValidate(TEST_DATABASE, 3, true, Schema2To3Migration).use { db ->
            db.execSQL(
                "INSERT INTO recurrence_rules (id, frequency, interval, anchorLocalDate, " +
                    "anchorLocalTime, anchorDayOfMonth, advancePolicy, createdAt, updatedAt) VALUES " +
                    "('00000000-0000-4000-8000-000000000002', 'daily', 1, '2026-11-20', " +
                    "'09:00:00', NULL, 'fixed', 1, 1)",
            )
            db
                .query(
                    "SELECT r.effectiveLocal, rr.frequency FROM reminders r " +
                        "JOIN recurrence_rules rr ON rr.id = '00000000-0000-4000-8000-000000000002'",
                ).use { cursor ->
                    assertThat(cursor.count).isEqualTo(1)
                    cursor.moveToFirst()
                    assertThat(cursor.getString(0)).isEqualTo("2026-11-20T09:00")
                    assertThat(cursor.getString(1)).isEqualTo("daily")
                }
        }
    }

    @Test
    fun version_3_data_survives_the_preferences_migration() {
        helper.createDatabase(TEST_DATABASE, 3).apply {
            execSQL(
                "INSERT INTO items (id, url, status, createdAt, updatedAt) " +
                    "VALUES ('a', 'https://example.com/a', 'active', 0, 0)",
            )
            close()
        }

        helper.runMigrationsAndValidate(TEST_DATABASE, 4, true, Schema3To4Migration).use { db ->
            db.query("SELECT url FROM items").use {
                assertThat(it.moveToFirst()).isTrue()
                assertThat(it.getString(0)).isEqualTo("https://example.com/a")
            }
            db.query("SELECT COUNT(*) FROM preferences").use {
                assertThat(it.moveToFirst()).isTrue()
                assertThat(it.getInt(0)).isEqualTo(0)
            }
        }
    }

    @Test
    fun version_4_items_survive_the_optional_fields_migration_without_values() {
        helper.createDatabase(TEST_DATABASE, 4).apply {
            execSQL(
                "INSERT INTO items (id, url, status, createdAt, updatedAt) " +
                    "VALUES ('a', 'https://example.com/a', 'active', 0, 0)",
            )
            close()
        }

        helper.runMigrationsAndValidate(TEST_DATABASE, 5, true, Schema4To5Migration).use { db ->
            db.query("SELECT url, title, contentType, notes FROM items").use {
                assertThat(it.moveToFirst()).isTrue()
                assertThat(it.getString(0)).isEqualTo("https://example.com/a")
                assertThat(listOf(1, 2, 3).map(it::isNull)).containsExactly(true, true, true)
            }
        }
    }

    @Test
    fun the_database_declares_the_version_of_the_latest_exported_schema() {
        assertThat(RiffsDatabase.VERSION).isEqualTo(5)
    }

    private companion object {
        const val TEST_DATABASE = "riffs-schema-test"
    }
}

private const val SCHEMA_TEST_SDK = 35
