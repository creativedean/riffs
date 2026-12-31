// SPDX-License-Identifier: AGPL-3.0-or-later

package io.github.creativedean.riffs.backup

import android.net.Uri
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.google.common.truth.Truth.assertThat
import io.github.creativedean.riffs.IdGenerator
import io.github.creativedean.riffs.capture.Capture
import io.github.creativedean.riffs.capture.CaptureResult
import io.github.creativedean.riffs.capture.CreateReminder
import io.github.creativedean.riffs.capture.CreateReminderResult
import io.github.creativedean.riffs.capture.EditReminder
import io.github.creativedean.riffs.capture.EditReminderResult
import io.github.creativedean.riffs.database.RiffsDatabase
import io.github.creativedean.riffs.items.ContentType
import io.github.creativedean.riffs.items.ItemDetails
import io.github.creativedean.riffs.items.Items
import io.github.creativedean.riffs.recurrence.AdvancePolicy
import io.github.creativedean.riffs.recurrence.Frequency
import io.github.creativedean.riffs.recurrence.RecurrenceRule
import io.github.creativedean.riffs.reminders.FirstReminderSchedule
import io.github.creativedean.riffs.reminders.RecurrenceRuleEntity
import io.github.creativedean.riffs.reminders.Reminders
import io.github.creativedean.riffs.reminders.findRule
import io.github.creativedean.riffs.reminders.readRules
import io.github.creativedean.riffs.schedule.RecordingSync
import io.github.creativedean.riffs.schedule.ScheduleRebuilder
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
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

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [BACKUP_TEST_SDK])
class BackupImportTest {
    private lateinit var database: RiffsDatabase
    private lateinit var items: Items
    private lateinit var reminders: Reminders

    @Before
    fun setUp() {
        database =
            Room
                .inMemoryDatabaseBuilder(
                    ApplicationProvider.getApplicationContext(),
                    RiffsDatabase::class.java,
                ).build()
        items = Items(database, CLOCK, IdGenerator { ITEM_ID })
        reminders = Reminders(database, items, CLOCK, IdGenerator { RULE_ID })
    }

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun export_then_import_round_trips_the_items_and_reminders() =
        runBlocking {
            reminders.createWithItem(URL, FIRST_LOCAL, ZONE_ID, details = DETAILS)
            val exported = RecordingFileGateway()
            Backup(database, items, reminders, CLOCK, exported).export(DESTINATION_LOCATION)
            Items(database, CLOCK, IdGenerator { ITEM_ID_2 }).insert(SECOND_URL)

            val reschedule = RecordingSchedule()
            val result = importFrom(requireNotNull(exported.written), reschedule)

            assertThat(result).isEqualTo(ImportResult.Success)
            val restored = items.readAll().single()
            assertThat(restored.id).isEqualTo(ITEM_ID)
            assertThat(restored.url).isEqualTo(URL)
            assertThat(ItemDetails(restored.title, restored.contentType, restored.notes)).isEqualTo(DETAILS)
            val reminder = reminders.readAll().single()
            assertThat(reminder.itemId).isEqualTo(ITEM_ID)
            assertThat(reminder.effectiveLocal).isEqualTo(FIRST_LOCAL)
            assertThat(reminder.zoneId).isEqualTo(ZONE_ID)
            assertThat(reschedule.calls).isEqualTo(1)
        }

    @Test
    fun import_replaces_the_existing_state_with_the_document() {
        runBlocking {
            reminders.createWithItem(SECOND_URL, FIRST_LOCAL, ZONE_ID)

            val result = importFrom(BackupCodec.encode(validDocument()).toByteArray())

            assertThat(result).isEqualTo(ImportResult.Success)
            assertThat(items.readAll().map { it.id }).containsExactly(ITEM_ID)
            assertThat(reminders.readAll().map { it.itemId }).containsExactly(ITEM_ID)
        }
    }

    @Test
    fun import_commits_the_restored_data_before_rescheduling() {
        runBlocking {
            seedExisting()
            var committedItemIds: List<String>? = null
            val reschedule =
                RecordingSchedule {
                    committedItemIds = items.readAll().map { it.id }
                }

            val result = importFrom(BackupCodec.encode(validDocument()).toByteArray(), reschedule)

            assertThat(result).isEqualTo(ImportResult.Success)
            assertThat(committedItemIds).containsExactly(ITEM_ID)
        }
    }

    @Test
    fun a_reschedule_failure_keeps_the_restored_data_and_reports_schedule_error() {
        runBlocking {
            seedExisting()
            val reschedule = RecordingSchedule { throw IllegalStateException("no scheduler") }

            val result = importFrom(BackupCodec.encode(validDocument()).toByteArray(), reschedule)

            assertThat(result).isEqualTo(ImportResult.RestoredWithoutSchedule(ImportError.SCHEDULE_ERROR))
            assertThat(reschedule.calls).isEqualTo(1)
            assertThat(items.readAll().map { it.id }).containsExactly(ITEM_ID)
        }
    }

    @Test
    fun unknown_fields_are_ignored_on_import() =
        runBlocking {
            val result = importFrom(documentWithUnknownFields())

            assertThat(result).isEqualTo(ImportResult.Success)
            assertThat(items.readAll().single().url).isEqualTo(URL)
            assertThat(reminders.readAll().single().effectiveLocal).isEqualTo(FIRST_LOCAL)
        }

    @Test
    fun invalid_json_is_rejected_and_leaves_the_data_intact() =
        runBlocking {
            assertRejected("{ this is not json".toByteArray(), ImportError.INVALID_JSON)
        }

    @Test
    fun malformed_utf8_is_rejected_as_invalid_json() =
        runBlocking {
            val bytes = byteArrayOf(0x7B, 0x22, 0xC3.toByte(), 0x22, 0x7D)

            assertRejected(bytes, ImportError.INVALID_JSON)
        }

    @Test
    fun an_unsupported_schema_version_is_rejected_and_leaves_the_data_intact() =
        runBlocking {
            val bytes = BackupCodec.encode(validDocument().copy(schemaVersion = 2)).toByteArray()

            assertRejected(bytes, ImportError.UNSUPPORTED_SCHEMA_VERSION)
        }

    @Test
    fun duplicate_item_ids_are_rejected() =
        runBlocking {
            val duplicate = validDocument().copy(items = validDocument().items + validDocument().items)

            assertRejected(BackupCodec.encode(duplicate).toByteArray(), ImportError.DUPLICATE_ID)
        }

    @Test
    fun a_dangling_reminder_reference_is_rejected() =
        runBlocking {
            val reminder = validDocument().reminders.single().copy(itemId = ITEM_ID_2)
            val dangling = validDocument().copy(reminders = listOf(reminder))

            assertRejected(BackupCodec.encode(dangling).toByteArray(), ImportError.DANGLING_REFERENCE)
        }

    @Test
    fun an_active_item_without_an_effective_occurrence_is_rejected() =
        runBlocking {
            val reminder = validDocument().reminders.single().copy(effectiveLocal = null)
            val invalid = validDocument().copy(reminders = listOf(reminder))

            assertRejected(BackupCodec.encode(invalid).toByteArray(), ImportError.INVALID_STATE)
        }

    @Test
    fun a_completed_item_with_an_effective_occurrence_is_rejected() =
        runBlocking {
            val item = validDocument().items.single().copy(status = "completed")
            val invalid = validDocument().copy(items = listOf(item))

            assertRejected(BackupCodec.encode(invalid).toByteArray(), ImportError.INVALID_STATE)
        }

    @Test
    fun an_item_without_a_reminder_is_rejected() =
        runBlocking {
            val invalid = validDocument().copy(reminders = emptyList())

            assertRejected(BackupCodec.encode(invalid).toByteArray(), ImportError.INVALID_STATE)
        }

    @Test
    fun an_updated_at_before_created_at_is_rejected() =
        runBlocking {
            val item =
                validDocument().items.single().copy(
                    createdAt = "2026-11-15T09:00:00Z",
                    updatedAt = "2026-11-15T08:00:00Z",
                )
            val invalid = validDocument().copy(items = listOf(item))

            assertRejected(BackupCodec.encode(invalid).toByteArray(), ImportError.INVALID_STATE)
        }

    @Test
    fun a_reminder_updated_before_created_is_rejected() =
        runBlocking {
            val reminder =
                validDocument().reminders.single().copy(
                    createdAt = "2026-11-15T09:00:00Z",
                    updatedAt = "2026-11-15T08:00:00Z",
                )
            val invalid = validDocument().copy(reminders = listOf(reminder))

            assertRejected(BackupCodec.encode(invalid).toByteArray(), ImportError.INVALID_STATE)
        }

    @Test
    fun an_uppercase_uuid_is_rejected() =
        runBlocking {
            val item =
                validDocument().items.single().copy(
                    id = "00000000-0000-4000-8000-00000000000A",
                )
            val invalid = validDocument().copy(items = listOf(item))

            assertRejected(BackupCodec.encode(invalid).toByteArray(), ImportError.INVALID_DOCUMENT)
        }

    @Test
    fun a_fixed_offset_zone_id_is_rejected() =
        runBlocking {
            val reminder = validDocument().reminders.single().copy(zoneId = "+01:00")
            val invalid = validDocument().copy(reminders = listOf(reminder))

            assertRejected(BackupCodec.encode(invalid).toByteArray(), ImportError.INVALID_DOCUMENT)
        }

    @Test
    fun a_url_above_the_sixty_four_kib_limit_is_rejected() =
        runBlocking {
            val item = validDocument().items.single().copy(url = "https://example.com/" + "a".repeat(70_000))
            val invalid = validDocument().copy(items = listOf(item))

            assertRejected(BackupCodec.encode(invalid).toByteArray(), ImportError.INVALID_DOCUMENT)
        }

    @Test
    fun a_url_that_is_not_absolute_http_is_rejected() =
        runBlocking {
            val item = validDocument().items.single().copy(url = "ftp://example.com/album")
            val invalid = validDocument().copy(items = listOf(item))

            assertRejected(BackupCodec.encode(invalid).toByteArray(), ImportError.INVALID_DOCUMENT)
        }

    @Test
    fun an_uppercase_scheme_is_accepted_and_preserved() =
        runBlocking {
            val item = validDocument().items.single().copy(url = "HTTPS://example.com/album")
            val document = validDocument().copy(items = listOf(item))

            val result = importFrom(BackupCodec.encode(document).toByteArray())

            assertThat(result).isEqualTo(ImportResult.Success)
            assertThat(items.readAll().single().url).isEqualTo("HTTPS://example.com/album")
        }

    @Test
    fun capture_create_edit_export_and_import_preserve_an_uppercase_scheme() =
        runBlocking {
            val createdUrl = "HTTPS://Open.Spotify.COM/track/1"
            val editedUrl = "HTTPS://Artist.Bandcamp.COM/track/2"
            val capture = Capture()
            assertThat(capture.validate(createdUrl))
                .isEqualTo(CaptureResult.Accepted(createdUrl, navigationWarning = false))

            val create = CreateReminder(capture, FirstReminderSchedule(CLOCK), reminders, CLOCK, RecordingSync())
            assertThat(create.create(createdUrl, LocalDate.parse("2026-11-22"), LocalTime.parse("09:00")))
                .isEqualTo(CreateReminderResult.Created(ITEM_ID, navigationWarning = false, firstReminder = true))

            val edit = EditReminder(capture, FirstReminderSchedule(CLOCK), reminders, CLOCK, RecordingSync())
            assertThat(edit.edit(ITEM_ID, editedUrl, LocalDate.parse("2026-11-23"), LocalTime.parse("09:00")))
                .isEqualTo(EditReminderResult.Saved(navigationWarning = false))
            assertThat(items.readAll().single().url).isEqualTo(editedUrl)

            val exported = RecordingFileGateway()
            val export =
                Backup(database, items, reminders, CLOCK, exported).export(DESTINATION_LOCATION)
            assertThat(export).isEqualTo(ExportResult.Success)

            val result = importFrom(requireNotNull(exported.written))

            assertThat(result).isEqualTo(ImportResult.Success)
            assertThat(items.readAll().single().url).isEqualTo(editedUrl)
        }

    @Test
    fun a_url_without_a_host_is_rejected() =
        runBlocking {
            seedExisting()
            listOf("http:foo", "https:///album").forEach { url ->
                val item = validDocument().items.single().copy(url = url)
                val invalid = validDocument().copy(items = listOf(item))

                val result = importFrom(BackupCodec.encode(invalid).toByteArray())

                assertThat(result).isEqualTo(ImportResult.Rejected(ImportError.INVALID_DOCUMENT))
                assertExistingUnchanged()
            }
        }

    @Test
    fun the_url_limit_counts_utf8_bytes_not_characters() =
        runBlocking {
            val url = "https://example.com/" + "ã".repeat(33_000)
            val item = validDocument().items.single().copy(url = url)
            val invalid = validDocument().copy(items = listOf(item))

            assertRejected(BackupCodec.encode(invalid).toByteArray(), ImportError.INVALID_DOCUMENT)
        }

    @Test
    fun a_url_outside_the_capture_allow_list_is_accepted() =
        runBlocking {
            val item = validDocument().items.single().copy(url = "https://untrusted.example/album")
            val document = validDocument().copy(items = listOf(item))

            val result = importFrom(BackupCodec.encode(document).toByteArray())

            assertThat(result).isEqualTo(ImportResult.Success)
            assertThat(items.readAll().single().url).isEqualTo("https://untrusted.example/album")
        }

    @Test
    fun a_document_above_the_limit_is_rejected_before_parsing() =
        runBlocking {
            seedExisting()

            val result = importFrom(ByteArray(Backup.MAX_DOCUMENT_BYTES + 1))

            assertThat(result).isEqualTo(ImportResult.Rejected(ImportError.FILE_TOO_LARGE))
            assertExistingUnchanged()
        }

    @Test
    fun an_unreadable_file_reports_io_error() =
        runBlocking {
            seedExisting()

            val result =
                BackupImport(database, items, reminders, CLOCK, SourceFileGateway(null), RecordingSchedule())
                    .import(SOURCE_LOCATION)

            assertThat(result).isEqualTo(ImportResult.Rejected(ImportError.IO_ERROR))
            assertExistingUnchanged()
        }

    @Test
    fun import_restores_a_recurrence_rule_and_the_reminder_link() =
        runBlocking<Unit> {
            val document = recurringDocument()

            val result = importFrom(BackupCodec.encode(document).toByteArray())

            assertThat(result).isEqualTo(ImportResult.Success)
            assertThat(requireNotNull(reminders.find(ITEM_ID)).ruleId).isEqualTo(RULE_ID)
            assertThat(reminders.readRules()).containsExactly(
                RecurrenceRuleEntity(
                    id = RULE_ID,
                    frequency = Frequency.WEEKLY,
                    interval = 1,
                    anchorLocalDate = LocalDate.parse("2026-11-20"),
                    anchorLocalTime = LocalTime.parse("09:00"),
                    anchorDayOfMonth = null,
                    advancePolicy = AdvancePolicy.FIXED,
                    createdAt = Instant.parse("2026-11-15T09:00:00Z"),
                    updatedAt = Instant.parse("2026-11-15T09:00:00Z"),
                ),
            )
        }

    @Test
    fun import_replaces_existing_rules_with_the_document() =
        runBlocking {
            reminders.createWithItem(
                SECOND_URL,
                FIRST_LOCAL,
                ZONE_ID,
                RecurrenceRule(Frequency.DAILY, 1, LocalDate.parse("2026-11-22"), LocalTime.parse("09:00")),
            )

            val result = importFrom(BackupCodec.encode(validDocument()).toByteArray())

            assertThat(result).isEqualTo(ImportResult.Success)
            assertThat(reminders.readRules()).isEmpty()
            assertThat(requireNotNull(reminders.find(ITEM_ID)).ruleId).isNull()
        }

    @Test
    fun export_then_import_round_trips_the_recurrence_rule() =
        runBlocking {
            reminders.createWithItem(
                URL,
                FIRST_LOCAL,
                ZONE_ID,
                RecurrenceRule(Frequency.DAILY, 1, LocalDate.parse("2026-11-20"), LocalTime.parse("09:00")),
            )
            val exported = RecordingFileGateway()
            Backup(database, items, reminders, CLOCK, exported).export(DESTINATION_LOCATION)
            reminders.delete(ITEM_ID)

            val result = importFrom(requireNotNull(exported.written))

            assertThat(result).isEqualTo(ImportResult.Success)
            val reminder = reminders.readAll().single()
            assertThat(reminder.ruleId).isEqualTo(RULE_ID)
            assertThat(requireNotNull(reminders.findRule(ITEM_ID)).frequency).isEqualTo(Frequency.DAILY)
        }

    @Test
    fun a_reminder_referencing_a_missing_rule_is_rejected() =
        runBlocking {
            val reminder = validReminder().copy(ruleId = RULE_ID)
            val invalid = validDocument().copy(reminders = listOf(reminder))

            assertRejected(BackupCodec.encode(invalid).toByteArray(), ImportError.DANGLING_REFERENCE)
        }

    @Test
    fun duplicate_rule_ids_are_rejected() =
        runBlocking {
            val rule = validRule()
            val invalid = validDocument().copy(recurrenceRules = listOf(rule, rule))

            assertRejected(BackupCodec.encode(invalid).toByteArray(), ImportError.DUPLICATE_ID)
        }

    @Test
    fun a_rule_without_a_reminder_is_rejected() =
        runBlocking {
            val invalid = validDocument().copy(recurrenceRules = listOf(validRule()))

            assertRejected(BackupCodec.encode(invalid).toByteArray(), ImportError.INVALID_STATE)
        }

    @Test
    fun a_rule_shared_by_two_reminders_is_rejected() =
        runBlocking {
            val secondItemId = "00000000-0000-4000-8000-000000000004"
            val item = validItem().copy(id = secondItemId)
            val reminder =
                validReminder().copy(
                    itemId = secondItemId,
                    ruleId = RULE_ID,
                )
            val invalid =
                validDocument().copy(
                    items = validDocument().items + item,
                    reminders = listOf(validReminder().copy(ruleId = RULE_ID), reminder),
                    recurrenceRules = listOf(validRule()),
                )

            assertRejected(BackupCodec.encode(invalid).toByteArray(), ImportError.INVALID_STATE)
        }

    @Test
    fun a_completed_reminder_with_a_rule_is_rejected() =
        runBlocking {
            val item = validItem().copy(status = "completed")
            val reminder =
                validReminder().copy(
                    ruleId = RULE_ID,
                    effectiveLocal = null,
                    lastCompletedAt = "2026-11-15T09:30:00Z",
                )
            val invalid =
                validDocument().copy(
                    items = listOf(item),
                    reminders = listOf(reminder),
                    recurrenceRules = listOf(validRule()),
                )

            assertRejected(BackupCodec.encode(invalid).toByteArray(), ImportError.INVALID_STATE)
        }

    @Test
    fun a_rule_with_an_interval_other_than_one_is_rejected() =
        runBlocking {
            val invalid = recurringDocument(validRule().copy(interval = 2))

            assertRejected(BackupCodec.encode(invalid).toByteArray(), ImportError.INVALID_STATE)
        }

    @Test
    fun a_rule_with_an_interval_outside_the_schema_range_is_rejected() =
        runBlocking {
            listOf(0, 100).forEach { interval ->
                val invalid = recurringDocument(validRule().copy(interval = interval))

                assertRejected(BackupCodec.encode(invalid).toByteArray(), ImportError.INVALID_DOCUMENT)
            }
        }

    @Test
    fun a_rule_with_an_unknown_frequency_is_rejected() =
        runBlocking {
            val rule = validRule().copy(frequency = "monthly")
            val invalid = validDocument().copy(recurrenceRules = listOf(rule))

            assertRejected(BackupCodec.encode(invalid).toByteArray(), ImportError.INVALID_DOCUMENT)
        }

    @Test
    fun a_rule_with_an_unknown_advance_policy_is_rejected() =
        runBlocking {
            val rule = validRule().copy(advancePolicy = "after_completion")
            val invalid = validDocument().copy(recurrenceRules = listOf(rule))

            assertRejected(BackupCodec.encode(invalid).toByteArray(), ImportError.INVALID_DOCUMENT)
        }

    @Test
    fun a_rule_with_an_invalid_anchor_date_or_time_is_rejected() =
        runBlocking {
            val invalidDate = validRule().copy(anchorLocalDate = "2026-02-30")
            val invalidTime = validRule().copy(anchorLocalTime = "25:00:00")

            assertRejected(
                BackupCodec.encode(validDocument().copy(recurrenceRules = listOf(invalidDate))).toByteArray(),
                ImportError.INVALID_DOCUMENT,
            )
            assertRejected(
                BackupCodec.encode(validDocument().copy(recurrenceRules = listOf(invalidTime))).toByteArray(),
                ImportError.INVALID_DOCUMENT,
            )
        }

    @Test
    fun a_rule_with_an_uppercase_id_is_rejected() =
        runBlocking {
            val rule = validRule().copy(id = "00000000-0000-4000-8000-00000000000A")
            val invalid = recurringDocument(rule)

            assertRejected(BackupCodec.encode(invalid).toByteArray(), ImportError.INVALID_DOCUMENT)
        }

    @Test
    fun a_rule_with_an_anchor_day_of_month_is_rejected() =
        runBlocking {
            val invalid = recurringDocument(validRule().copy(anchorDayOfMonth = 15))

            assertRejected(BackupCodec.encode(invalid).toByteArray(), ImportError.INVALID_STATE)
        }

    @Test
    fun a_rule_with_an_out_of_range_anchor_day_of_month_is_rejected() =
        runBlocking {
            val invalid = recurringDocument(validRule().copy(anchorDayOfMonth = 32))

            assertRejected(BackupCodec.encode(invalid).toByteArray(), ImportError.INVALID_DOCUMENT)
        }

    @Test
    fun a_rule_updated_before_it_was_created_is_rejected() =
        runBlocking {
            val rule =
                validRule().copy(
                    createdAt = "2026-11-15T09:00:00Z",
                    updatedAt = "2026-11-15T08:00:00Z",
                )
            val invalid = recurringDocument(rule)

            assertRejected(BackupCodec.encode(invalid).toByteArray(), ImportError.INVALID_STATE)
        }

    @Test
    fun unknown_fields_on_a_recurrence_rule_are_ignored() =
        runBlocking {
            val encoded =
                Json
                    .parseToJsonElement(BackupCodec.encode(recurringDocument()))
                    .jsonObject
            val rules =
                JsonArray(
                    encoded.getValue("recurrenceRules").jsonArray.map {
                        JsonObject(it.jsonObject + ("futureRuleField" to JsonPrimitive("ignored")))
                    },
                )
            val document = JsonObject(encoded + ("recurrenceRules" to rules)).toString().toByteArray()

            val result = importFrom(document)

            assertThat(result).isEqualTo(ImportResult.Success)
            assertThat(requireNotNull(reminders.findRule(ITEM_ID)).frequency)
                .isEqualTo(Frequency.WEEKLY)
        }

    @Test
    fun a_revoked_permission_reading_the_source_rejects_with_io_error() =
        runBlocking {
            val context = ApplicationProvider.getApplicationContext<android.content.Context>()
            val resolver = org.robolectric.Shadows.shadowOf(context.contentResolver)
            resolver.registerInputStreamSupplier(SOURCE) { throw SecurityException("revoked") }
            val gateway = AndroidFileGateway(context, context.cacheDir)

            val result =
                BackupImport(
                    database = database,
                    items = items,
                    reminders = reminders,
                    clock = CLOCK,
                    fileGateway = gateway,
                    schedule = RecordingSchedule(),
                ).import(SOURCE_LOCATION)

            assertThat(result).isEqualTo(ImportResult.Rejected(ImportError.IO_ERROR))
        }

    private suspend fun importFrom(
        bytes: ByteArray,
        reschedule: ScheduleRebuilder = RecordingSchedule(),
    ): ImportResult =
        BackupImport(
            database = database,
            items = items,
            reminders = reminders,
            clock = CLOCK,
            fileGateway = SourceFileGateway(bytes),
            schedule = reschedule,
        ).import(SOURCE_LOCATION)

    private suspend fun assertRejected(
        bytes: ByteArray,
        error: ImportError,
    ) {
        seedExisting()

        val result = importFrom(bytes)

        assertThat(result).isEqualTo(ImportResult.Rejected(error))
        assertExistingUnchanged()
    }

    private suspend fun seedExisting() {
        if (items.readAll().isEmpty()) reminders.createWithItem(SECOND_URL, FIRST_LOCAL, ZONE_ID)
    }

    private suspend fun assertExistingUnchanged() {
        assertThat(items.readAll().map { it.url }).containsExactly(SECOND_URL)
        assertThat(reminders.readAll().map { it.itemId })
            .containsExactly(items.readAll().single().id)
    }

    private fun documentWithUnknownFields(): ByteArray {
        val root = Json.parseToJsonElement(BackupCodec.encode(validDocument())).jsonObject
        val items =
            JsonArray(
                root.getValue("items").jsonArray.map {
                    JsonObject(it.jsonObject + ("futureItemField" to JsonPrimitive("ignored")))
                },
            )
        val reminders =
            JsonArray(
                root.getValue("reminders").jsonArray.map {
                    JsonObject(it.jsonObject + ("futureReminderField" to JsonPrimitive(true)))
                },
            )
        val preferences =
            JsonObject(
                root.getValue("preferences").jsonObject +
                    ("futurePreferenceField" to JsonPrimitive(7)),
            )
        val document =
            JsonObject(
                root +
                    mapOf(
                        "futureField" to JsonPrimitive("ignored"),
                        "items" to items,
                        "reminders" to reminders,
                        "preferences" to preferences,
                    ),
            )
        return document.toString().toByteArray()
    }

    private fun validDocument(): BackupDocument =
        BackupDocument(
            schemaVersion = 1,
            exportedAt = "2026-11-15T10:00:00Z",
            items = listOf(validItem()),
            reminders = listOf(validReminder()),
            recurrenceRules = emptyList(),
            preferences =
                BackupPreferences(
                    theme = "system",
                    dateFormat = "system",
                    defaultReminderTime = "09:00:00",
                    updatedAt = "2026-11-15T10:00:00Z",
                ),
        )

    private fun validItem(): BackupItem =
        BackupItem(
            id = ITEM_ID,
            url = URL,
            title = null,
            contentType = null,
            notes = null,
            status = "active",
            createdAt = "2026-11-15T09:00:00Z",
            updatedAt = "2026-11-15T09:00:00Z",
        )

    private fun validReminder(): BackupReminder =
        BackupReminder(
            itemId = ITEM_ID,
            ruleId = null,
            effectiveLocal = "2026-11-22T09:00:00",
            zoneId = "Europe/Lisbon",
            isPostponed = false,
            lastCompletedAt = null,
            createdAt = "2026-11-15T09:00:00Z",
            updatedAt = "2026-11-15T09:00:00Z",
        )

    private fun validRule(): BackupRecurrenceRule =
        BackupRecurrenceRule(
            id = RULE_ID,
            frequency = "weekly",
            interval = 1,
            anchorLocalDate = "2026-11-20",
            anchorLocalTime = "09:00:00",
            anchorDayOfMonth = null,
            advancePolicy = "fixed",
            createdAt = "2026-11-15T09:00:00Z",
            updatedAt = "2026-11-15T09:00:00Z",
        )

    private fun recurringDocument(rule: BackupRecurrenceRule = validRule()): BackupDocument =
        validDocument().copy(
            reminders = validDocument().reminders.map { it.copy(ruleId = rule.id) },
            recurrenceRules = listOf(rule),
        )

    private companion object {
        const val ITEM_ID = "00000000-0000-4000-8000-000000000001"
        const val ITEM_ID_2 = "00000000-0000-4000-8000-000000000002"
        const val RULE_ID = "00000000-0000-4000-8000-000000000003"
        const val URL = "https://example.com/album"
        const val SECOND_URL = "https://example.com/song"
        val SOURCE: Uri = Uri.parse("content://test/backup.json")
        val DESTINATION: Uri = Uri.parse("content://test/export.json")
        val SOURCE_LOCATION: FileLocation = FileLocation(SOURCE.toString())
        val DESTINATION_LOCATION: FileLocation = FileLocation(DESTINATION.toString())
        val FIRST_LOCAL: LocalDateTime = LocalDateTime.parse("2026-11-22T09:00")
        val ZONE_ID: ZoneId = ZoneId.of("Europe/Lisbon")
        val CLOCK: Clock = Clock.fixed(Instant.parse("2026-11-15T10:00:00Z"), ZONE_ID)
    }
}

internal class SourceFileGateway(
    private val bytes: ByteArray?,
) : FileGateway {
    override fun read(
        source: FileLocation,
        limit: Int,
    ): ReadOutcome =
        when {
            bytes == null -> ReadOutcome.Failed
            bytes.size > limit -> ReadOutcome.TooLarge
            else -> ReadOutcome.Content(bytes)
        }

    override fun write(
        destination: FileLocation,
        bytes: ByteArray,
    ): WriteOutcome = WriteOutcome.Written

    override fun delete(destination: FileLocation): Boolean = true
}

internal class RecordingFileGateway : FileGateway {
    var written: ByteArray? = null
        private set

    override fun read(
        source: FileLocation,
        limit: Int,
    ): ReadOutcome = written?.let { ReadOutcome.Content(it) } ?: ReadOutcome.Failed

    override fun write(
        destination: FileLocation,
        bytes: ByteArray,
    ): WriteOutcome {
        written = bytes
        return WriteOutcome.Written
    }

    override fun delete(destination: FileLocation): Boolean = true
}

internal class RecordingSchedule(
    private val onReschedule: suspend () -> Unit = {},
) : ScheduleRebuilder {
    var calls: Int = 0
        private set

    override suspend fun rescheduleAll() {
        calls += 1
        onReschedule()
    }
}

private val DETAILS = ItemDetails("Kind of Blue", ContentType.ALBUM, "Side B\nfirst")
private const val BACKUP_TEST_SDK = 35
