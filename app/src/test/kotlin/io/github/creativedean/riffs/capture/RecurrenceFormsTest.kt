// SPDX-License-Identifier: AGPL-3.0-or-later

package io.github.creativedean.riffs.capture

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.google.common.truth.Truth.assertThat
import io.github.creativedean.riffs.IdGenerator
import io.github.creativedean.riffs.database.RiffsDatabase
import io.github.creativedean.riffs.items.Items
import io.github.creativedean.riffs.recurrence.Frequency
import io.github.creativedean.riffs.recurrence.RecurrenceChoice
import io.github.creativedean.riffs.reminders.FirstReminderSchedule
import io.github.creativedean.riffs.reminders.Reminders
import io.github.creativedean.riffs.reminders.findRule
import io.github.creativedean.riffs.reminders.readRules
import io.github.creativedean.riffs.schedule.RecordingSync
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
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

/** The create and edit forms storing, keeping and removing the repeat choice (FR-SCH-003, FR-SCH-004). */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [RECURRENCE_FORMS_TEST_SDK])
class RecurrenceFormsTest {
    private lateinit var database: RiffsDatabase
    private lateinit var reminders: Reminders
    private lateinit var createReminder: CreateReminder
    private lateinit var editReminder: EditReminder
    private val zone = ZoneId.of("Europe/Lisbon")
    private val clock = Clock.fixed(Instant.parse("2026-11-15T09:00:00Z"), zone)
    private var ruleIds = 0

    @Before
    fun setUp() {
        database =
            Room
                .inMemoryDatabaseBuilder(
                    ApplicationProvider.getApplicationContext(),
                    RiffsDatabase::class.java,
                ).build()
        reminders =
            Reminders(database, Items(database, clock, IdGenerator { ID }), clock, IdGenerator { "rule-${++ruleIds}" })
        val schedule = FirstReminderSchedule(clock)
        createReminder = CreateReminder(Capture(), schedule, reminders, clock, RecordingSync())
        editReminder = EditReminder(Capture(), schedule, reminders, clock, RecordingSync())
    }

    @After
    fun tearDown() {
        database.close()
    }

    private suspend fun create(repeat: RecurrenceChoice) =
        createReminder.create(LINK, FIRST.toLocalDate(), FIRST.toLocalTime(), FormChoices(repeat))

    private suspend fun edit(
        repeat: RecurrenceChoice,
        local: LocalDateTime = FIRST,
        link: String = LINK,
    ) = editReminder.edit(ID, link, local.toLocalDate(), local.toLocalTime(), FormChoices(repeat))

    private suspend fun rule() = reminders.findRule(ID)

    private suspend fun reminder() = requireNotNull(reminders.find(ID))

    @Test
    fun creating_with_a_weekly_repeat_stores_the_rule_anchored_on_the_first_occurrence() =
        runBlocking {
            create(RecurrenceChoice.WEEKLY)

            val rule = requireNotNull(rule())
            assertThat(rule.frequency).isEqualTo(Frequency.WEEKLY)
            assertThat(rule.anchorLocalDate).isEqualTo(FIRST.toLocalDate())
            assertThat(rule.anchorLocalTime).isEqualTo(FIRST.toLocalTime())
            assertThat(reminders.observeDetail(ID).first()?.frequency).isEqualTo(Frequency.WEEKLY)
            assertThat(
                reminders
                    .observeAgenda()
                    .first()
                    .single()
                    .frequency,
            ).isEqualTo(Frequency.WEEKLY)
        }

    @Test
    fun creating_without_a_repeat_stores_no_rule() =
        runBlocking {
            create(RecurrenceChoice.NONE)

            assertThat(reminders.readRules()).isEmpty()
            assertThat(reminders.observeDetail(ID).first()?.frequency).isNull()
        }

    @Test
    fun picking_a_repeat_on_a_one_off_reminder_creates_its_rule() =
        runBlocking {
            create(RecurrenceChoice.NONE)

            edit(RecurrenceChoice.DAILY)

            assertThat(rule()?.frequency).isEqualTo(Frequency.DAILY)
            assertThat(reminder().effectiveLocal).isEqualTo(FIRST)
        }

    @Test
    fun editing_only_the_link_keeps_the_rule_and_the_postponed_occurrence() =
        runBlocking {
            create(RecurrenceChoice.WEEKLY)
            val before = rule()
            reminders.postpone(ID, LATER, zone)

            edit(RecurrenceChoice.WEEKLY, local = LATER, link = OTHER_LINK)

            assertThat(rule()).isEqualTo(before)
            assertThat(reminder().effectiveLocal).isEqualTo(LATER)
            assertThat(reminder().isPostponed).isTrue()
        }

    @Test
    fun changing_the_date_of_a_repeating_reminder_anchors_the_rule_on_the_new_occurrence() =
        runBlocking {
            create(RecurrenceChoice.WEEKLY)
            val before = requireNotNull(rule())
            reminders.postpone(ID, LATER, zone)

            edit(RecurrenceChoice.WEEKLY, local = LATER.plusDays(1))

            val after = requireNotNull(rule())
            assertThat(after.id).isEqualTo(before.id)
            assertThat(after.anchorLocalDate).isEqualTo(LATER.plusDays(1).toLocalDate())
            assertThat(reminder().isPostponed).isFalse()
        }

    @Test
    fun changing_the_frequency_updates_the_same_rule() =
        runBlocking {
            create(RecurrenceChoice.WEEKLY)
            val before = requireNotNull(rule())

            edit(RecurrenceChoice.DAILY)

            assertThat(rule()?.id).isEqualTo(before.id)
            assertThat(rule()?.frequency).isEqualTo(Frequency.DAILY)
        }

    @Test
    fun picking_do_not_repeat_removes_the_rule() =
        runBlocking {
            create(RecurrenceChoice.DAILY)

            edit(RecurrenceChoice.NONE)

            assertThat(reminders.readRules()).isEmpty()
            assertThat(reminder().ruleId).isNull()
        }

    @Test
    fun a_failed_rule_write_keeps_the_link_and_the_schedule() =
        runBlocking {
            create(RecurrenceChoice.NONE)
            database.openHelper.writableDatabase.execSQL(
                "CREATE TRIGGER reject_rule BEFORE INSERT ON recurrence_rules " +
                    "BEGIN SELECT RAISE(ABORT, 'refused'); END",
            )

            val result = edit(RecurrenceChoice.DAILY, local = LATER, link = OTHER_LINK)

            assertThat(result).isEqualTo(EditReminderResult.StorageFailed)
            assertThat(reminder().effectiveLocal).isEqualTo(FIRST)
            assertThat(requireNotNull(database.itemDao().find(ID)).url).isEqualTo(LINK)
        }

    private companion object {
        const val ID = "item"
        const val LINK = "https://open.spotify.com/track/1"
        const val OTHER_LINK = "https://open.spotify.com/track/2"
        val FIRST: LocalDateTime = LocalDateTime.of(LocalDate.parse("2026-11-20"), LocalTime.parse("18:30"))
        val LATER: LocalDateTime = FIRST.plusDays(3)
    }
}

private const val RECURRENCE_FORMS_TEST_SDK = 34
