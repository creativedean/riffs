// SPDX-License-Identifier: AGPL-3.0-or-later

package io.github.creativedean.riffs.reminders

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.google.common.truth.Truth.assertThat
import io.github.creativedean.riffs.IdGenerator
import io.github.creativedean.riffs.database.RiffsDatabase
import io.github.creativedean.riffs.database.StorageFailure
import io.github.creativedean.riffs.items.Items
import io.github.creativedean.riffs.recurrence.AdvancePolicy
import io.github.creativedean.riffs.recurrence.Frequency
import io.github.creativedean.riffs.recurrence.RecurrenceRule
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertThrows
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.time.Clock
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZoneOffset

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [RULES_TEST_SDK])
class RemindersRecurrenceRulesTest {
    private lateinit var database: RiffsDatabase
    private lateinit var reminders: Reminders
    private val clock = Clock.fixed(Instant.parse("2026-11-15T09:00:00Z"), ZoneOffset.UTC)

    @Before
    fun setUp() {
        database =
            Room
                .inMemoryDatabaseBuilder(
                    ApplicationProvider.getApplicationContext(),
                    RiffsDatabase::class.java,
                ).build()
        reminders = remindersAnchoredOn(ITEM_ID, RULE_ID)
    }

    @After
    fun tearDown() {
        database.close()
    }

    private fun remindersAnchoredOn(vararg generated: String): Reminders {
        val ids = ArrayDeque(generated.toList())
        return Reminders(
            database,
            Items(
                database,
                clock,
                IdGenerator {
                    ids.removeFirst()
                },
            ),
            clock,
            IdGenerator { ids.removeFirst() },
        )
    }

    @Test
    fun creating_a_reminder_with_a_rule_saves_and_links_the_rule() =
        runBlocking {
            val rule = RecurrenceRule(Frequency.DAILY, 1, ANCHOR_DATE, ANCHOR_TIME)

            val itemId =
                remindersAnchoredOn(ITEM_ID, RULE_ID)
                    .createWithItem(URL, FIRST_LOCAL, ZONE_ID, rule)

            val reminder = requireNotNull(reminders.find(itemId))
            val saved = requireNotNull(reminders.findRule(itemId))
            assertThat(reminder.ruleId).isEqualTo(RULE_ID)
            assertThat(saved).isEqualTo(
                RecurrenceRuleEntity(
                    id = RULE_ID,
                    frequency = Frequency.DAILY,
                    interval = 1,
                    anchorLocalDate = ANCHOR_DATE,
                    anchorLocalTime = ANCHOR_TIME,
                    anchorDayOfMonth = null,
                    advancePolicy = AdvancePolicy.FIXED,
                    createdAt = clock.instant(),
                    updatedAt = clock.instant(),
                ),
            )
        }

    @Test
    fun creating_a_one_off_reminder_stores_no_rule() =
        runBlocking {
            val itemId = reminders.createWithItem(URL, FIRST_LOCAL, ZONE_ID)

            assertThat(reminders.find(itemId)?.ruleId).isNull()
            assertThat(reminders.findRule(itemId)).isNull()
        }

    @Test
    fun save_rule_creates_it_then_replaces_it_in_place() =
        runBlocking {
            val itemId = reminders.createWithItem(URL, FIRST_LOCAL, ZONE_ID)

            val saved =
                reminders.saveRule(
                    itemId,
                    RecurrenceRule(Frequency.DAILY, 1, ANCHOR_DATE, ANCHOR_TIME),
                )
            val replaced =
                reminders.saveRule(
                    itemId,
                    RecurrenceRule(Frequency.WEEKLY, 1, ANCHOR_DATE, ANCHOR_TIME),
                )

            assertThat(saved).isTrue()
            assertThat(replaced).isTrue()
            assertThat(requireNotNull(reminders.find(itemId)).ruleId).isEqualTo(RULE_ID)
            val rules = reminders.readRules()
            assertThat(rules).hasSize(1)
            assertThat(rules.single().id).isEqualTo(RULE_ID)
            assertThat(rules.single().frequency).isEqualTo(Frequency.WEEKLY)
        }

    @Test
    fun save_rule_replaces_the_rule_of_a_reminder_created_with_one() =
        runBlocking {
            val itemId =
                remindersAnchoredOn(ITEM_ID, RULE_ID)
                    .createWithItem(
                        URL,
                        FIRST_LOCAL,
                        ZONE_ID,
                        RecurrenceRule(Frequency.DAILY, 1, ANCHOR_DATE, ANCHOR_TIME),
                    )

            val saved =
                reminders.saveRule(
                    itemId,
                    RecurrenceRule(Frequency.WEEKLY, 1, ANCHOR_DATE, ANCHOR_TIME),
                )

            assertThat(saved).isTrue()
            assertThat(reminders.readRules().single().id).isEqualTo(RULE_ID)
            assertThat(requireNotNull(reminders.findRule(itemId)).frequency)
                .isEqualTo(Frequency.WEEKLY)
        }

    @Test
    fun save_rule_refuses_an_interval_the_mvp_does_not_support() =
        runBlocking {
            val itemId = reminders.createWithItem(URL, FIRST_LOCAL, ZONE_ID)

            val saved =
                reminders.saveRule(
                    itemId,
                    RecurrenceRule(Frequency.DAILY, 2, ANCHOR_DATE, ANCHOR_TIME),
                )

            assertThat(saved).isFalse()
            assertThat(reminders.readRules()).isEmpty()
            assertThat(reminders.find(itemId)?.ruleId).isNull()
        }

    @Test
    fun save_rule_refuses_an_unknown_reminder() =
        runBlocking {
            val saved =
                reminders.saveRule(
                    "missing",
                    RecurrenceRule(Frequency.DAILY, 1, ANCHOR_DATE, ANCHOR_TIME),
                )

            assertThat(saved).isFalse()
            assertThat(reminders.readRules()).isEmpty()
        }

    @Test
    fun save_rule_refuses_a_completed_reminder() =
        runBlocking {
            val itemId = reminders.createWithItem(URL, FIRST_LOCAL, ZONE_ID)
            val current = requireNotNull(reminders.find(itemId))
            database.reminderDao().update(
                current.copy(
                    effectiveLocal = null,
                    lastCompletedAt = clock.instant(),
                    updatedAt = clock.instant(),
                ),
            )

            val saved =
                reminders.saveRule(
                    itemId,
                    RecurrenceRule(Frequency.DAILY, 1, ANCHOR_DATE, ANCHOR_TIME),
                )

            assertThat(saved).isFalse()
            assertThat(reminders.readRules()).isEmpty()
        }

    @Test
    fun remove_rule_deletes_it_and_clears_the_reminder_link() =
        runBlocking {
            val itemId =
                remindersAnchoredOn(ITEM_ID, RULE_ID)
                    .createWithItem(
                        URL,
                        FIRST_LOCAL,
                        ZONE_ID,
                        RecurrenceRule(Frequency.DAILY, 1, ANCHOR_DATE, ANCHOR_TIME),
                    )

            val removed = reminders.removeRule(itemId)
            val removedAgain = reminders.removeRule(itemId)

            assertThat(removed).isTrue()
            assertThat(removedAgain).isFalse()
            assertThat(reminders.findRule(itemId)).isNull()
            assertThat(requireNotNull(reminders.find(itemId)).ruleId).isNull()
            assertThat(reminders.readRules()).isEmpty()
        }

    @Test
    fun deleting_an_item_removes_its_rule() =
        runBlocking {
            val itemId =
                remindersAnchoredOn(ITEM_ID, RULE_ID)
                    .createWithItem(
                        URL,
                        FIRST_LOCAL,
                        ZONE_ID,
                        RecurrenceRule(Frequency.WEEKLY, 1, ANCHOR_DATE, ANCHOR_TIME),
                    )

            assertThat(reminders.delete(itemId)).isTrue()

            assertThat(reminders.find(itemId)).isNull()
            assertThat(reminders.readRules()).isEmpty()
        }

    @Test
    fun a_rule_that_cannot_be_written_rolls_the_item_and_reminder_back() =
        runBlocking {
            database.openHelper.writableDatabase.execSQL(
                "CREATE TRIGGER reject_rule BEFORE INSERT ON recurrence_rules " +
                    "BEGIN SELECT RAISE(ABORT, 'rejected'); END",
            )

            assertThrows(StorageFailure::class.java) {
                runBlocking {
                    remindersAnchoredOn(ITEM_ID, RULE_ID)
                        .createWithItem(
                            URL,
                            FIRST_LOCAL,
                            ZONE_ID,
                            RecurrenceRule(Frequency.DAILY, 1, ANCHOR_DATE, ANCHOR_TIME),
                        )
                }
            }
            assertThat(database.itemDao().find(ITEM_ID)).isNull()
            assertThat(reminders.find(ITEM_ID)).isNull()
            assertThat(reminders.readRules()).isEmpty()
        }

    private companion object {
        const val ITEM_ID = "00000000-0000-4000-8000-000000000001"
        const val RULE_ID = "00000000-0000-4000-8000-000000000002"
        const val URL = "https://example.com/a"
        val FIRST_LOCAL: LocalDateTime = LocalDateTime.parse("2026-11-20T09:00")
        val ANCHOR_DATE: LocalDate = LocalDate.parse("2026-11-20")
        val ANCHOR_TIME: LocalTime = LocalTime.parse("09:00")
        val ZONE_ID: ZoneId = ZoneId.of("Europe/Lisbon")
    }
}

private const val RULES_TEST_SDK = 35
