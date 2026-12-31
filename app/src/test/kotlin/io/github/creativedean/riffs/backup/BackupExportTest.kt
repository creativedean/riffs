// SPDX-License-Identifier: AGPL-3.0-or-later

package io.github.creativedean.riffs.backup

import android.content.Context
import android.net.Uri
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.google.common.truth.Truth.assertThat
import io.github.creativedean.riffs.IdGenerator
import io.github.creativedean.riffs.database.RiffsDatabase
import io.github.creativedean.riffs.items.ContentType
import io.github.creativedean.riffs.items.ItemDetails
import io.github.creativedean.riffs.items.ItemEntity
import io.github.creativedean.riffs.items.ItemStatus
import io.github.creativedean.riffs.items.Items
import io.github.creativedean.riffs.preferences.Preferences
import io.github.creativedean.riffs.recurrence.Frequency
import io.github.creativedean.riffs.recurrence.RecurrenceRule
import io.github.creativedean.riffs.reminders.Reminders
import io.github.creativedean.riffs.reminders.complete
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.After
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import java.io.File
import java.time.Clock
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [BACKUP_TEST_SDK])
class BackupExportTest {
    @get:Rule
    val temporaryFolder = TemporaryFolder()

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
        items = Items(database, CREATE_CLOCK, IdGenerator { ITEM_ID })
        reminders = Reminders(database, items, CREATE_CLOCK, IdGenerator { RULE_ID })
    }

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun export_matches_the_golden_document() =
        runBlocking {
            reminders.createWithItem(URL, FIRST_LOCAL, ZONE_ID)
            val gateway = FakeFileGateway()

            val result = backup(gateway).export(LOCATION)

            assertThat(result).isEqualTo(ExportResult.Success)
            assertThat(
                parse(requireNotNull(gateway.written)),
            ).isEqualTo(parse(golden("golden/backup-1.json").toByteArray()))
        }

    @Test
    fun export_includes_the_name_type_and_notes() =
        runBlocking {
            val details = ItemDetails("Kind of Blue", ContentType.ALBUM, "Side B first")
            reminders.createWithItem(URL, FIRST_LOCAL, ZONE_ID, details = details)
            val gateway = FakeFileGateway()

            backup(gateway).export(LOCATION)

            val item =
                parse(requireNotNull(gateway.written))
                    .jsonObject["items"]!!
                    .jsonArray
                    .single()
                    .jsonObject
            assertThat(item.getValue("title").jsonPrimitive.content).isEqualTo("Kind of Blue")
            assertThat(item.getValue("contentType").jsonPrimitive.content).isEqualTo("album")
            assertThat(item.getValue("notes").jsonPrimitive.content).isEqualTo("Side B first")
        }

    @Test
    fun export_sorts_items_reminders_and_rules_by_stable_id() =
        runBlocking {
            val itemIds = ArrayDeque(listOf(ITEM_ID_2, ITEM_ID_1))
            val ruleIds = ArrayDeque(listOf(RULE_ID_2, RULE_ID_1))
            val ordered =
                Reminders(
                    database,
                    Items(database, CREATE_CLOCK, IdGenerator { itemIds.removeFirst() }),
                    CREATE_CLOCK,
                    IdGenerator { ruleIds.removeFirst() },
                )
            val rule = RecurrenceRule(Frequency.DAILY, 1, ANCHOR_DATE, ANCHOR_TIME)
            ordered.createWithItem(URL, FIRST_LOCAL, ZONE_ID, rule)
            ordered.createWithItem(URL_2, FIRST_LOCAL, ZONE_ID, rule)
            val gateway = FakeFileGateway()

            val result = Backup(database, items, ordered, EXPORT_CLOCK, gateway).export(LOCATION)

            assertThat(result).isEqualTo(ExportResult.Success)
            val document = parse(requireNotNull(gateway.written)).jsonObject
            assertThat(
                document["items"]!!.jsonArray.map {
                    it.jsonObject
                        .getValue("id")
                        .jsonPrimitive.content
                },
            ).containsExactly(ITEM_ID_1, ITEM_ID_2)
                .inOrder()
            assertThat(
                document["reminders"]!!.jsonArray.map {
                    it.jsonObject
                        .getValue("itemId")
                        .jsonPrimitive.content
                },
            ).containsExactly(ITEM_ID_1, ITEM_ID_2)
                .inOrder()
            assertThat(
                document["recurrenceRules"]!!.jsonArray.map {
                    it.jsonObject
                        .getValue("id")
                        .jsonPrimitive.content
                },
            ).containsExactly(RULE_ID_1, RULE_ID_2)
                .inOrder()
        }

    @Test
    fun export_writes_utc_instants_and_wall_clock_without_offset() =
        runBlocking {
            reminders.createWithItem(URL, FIRST_LOCAL, ZONE_ID)
            val gateway = FakeFileGateway()

            backup(gateway).export(LOCATION)

            val document = parse(requireNotNull(gateway.written)).jsonObject
            val item = document["items"]!!.jsonArray.single().jsonObject
            val reminder = document["reminders"]!!.jsonArray.single().jsonObject
            assertThat(item.getValue("createdAt").jsonPrimitive.content).isEqualTo("2026-11-15T09:00:00Z")
            assertThat(reminder.getValue("effectiveLocal").jsonPrimitive.content).isEqualTo("2026-11-22T09:00:00")
            assertThat(reminder.getValue("zoneId").jsonPrimitive.content).isEqualTo("Europe/Lisbon")
        }

    @Test
    fun export_includes_the_completed_state_and_the_last_completion() =
        runBlocking {
            val id = reminders.createWithItem(URL, FIRST_LOCAL, ZONE_ID)
            reminders.complete(id)
            val gateway = FakeFileGateway()

            backup(gateway).export(LOCATION)

            val document = parse(requireNotNull(gateway.written)).jsonObject
            assertThat(
                document["items"]!!
                    .jsonArray
                    .single()
                    .jsonObject
                    .getValue("status")
                    .jsonPrimitive.content,
            ).isEqualTo("completed")
            val reminder = document["reminders"]!!.jsonArray.single().jsonObject
            assertThat(reminder.getValue("effectiveLocal").jsonPrimitive.content).isEqualTo("null")
            assertThat(reminder.getValue("lastCompletedAt").jsonPrimitive.content).isEqualTo("2026-11-15T09:00:00Z")
        }

    @Test
    fun export_includes_the_recurrence_rule_fields() =
        runBlocking {
            reminders.createWithItem(
                URL,
                FIRST_LOCAL,
                ZONE_ID,
                RecurrenceRule(Frequency.WEEKLY, 1, ANCHOR_DATE, ANCHOR_TIME),
            )
            val gateway = FakeFileGateway()

            backup(gateway).export(LOCATION)

            val document = parse(requireNotNull(gateway.written)).jsonObject
            val reminder = document["reminders"]!!.jsonArray.single().jsonObject
            assertThat(reminder.getValue("ruleId").jsonPrimitive.content).isEqualTo(RULE_ID)
            val rule = document["recurrenceRules"]!!.jsonArray.single().jsonObject
            assertThat(rule.getValue("id").jsonPrimitive.content).isEqualTo(RULE_ID)
            assertThat(rule.getValue("frequency").jsonPrimitive.content).isEqualTo("weekly")
            assertThat(rule.getValue("interval").jsonPrimitive.content).isEqualTo("1")
            assertThat(rule.getValue("anchorLocalDate").jsonPrimitive.content).isEqualTo("2026-11-20")
            assertThat(rule.getValue("anchorLocalTime").jsonPrimitive.content).isEqualTo("09:00:00")
            assertThat(rule.getValue("anchorDayOfMonth").jsonPrimitive.content).isEqualTo("null")
            assertThat(rule.getValue("advancePolicy").jsonPrimitive.content).isEqualTo("fixed")
            assertThat(rule.getValue("createdAt").jsonPrimitive.content).isEqualTo("2026-11-15T09:00:00Z")
            assertThat(rule.getValue("updatedAt").jsonPrimitive.content).isEqualTo("2026-11-15T09:00:00Z")
        }

    @Test
    fun export_includes_the_derived_document_scaffolding() =
        runBlocking {
            reminders.createWithItem(URL, FIRST_LOCAL, ZONE_ID)
            val gateway = FakeFileGateway()

            backup(gateway).export(LOCATION)

            val document = parse(requireNotNull(gateway.written)).jsonObject
            assertThat(document.getValue("schemaVersion").jsonPrimitive.content).isEqualTo("1")
            assertThat(document.getValue("exportedAt").jsonPrimitive.content).isEqualTo("2026-11-15T10:00:00Z")
            assertThat(document["recurrenceRules"]!!.jsonArray).isEmpty()
            val preferences = document.getValue("preferences").jsonObject
            assertThat(preferences.getValue("theme").jsonPrimitive.content).isEqualTo("system")
            assertThat(preferences.getValue("dateFormat").jsonPrimitive.content).isEqualTo("system")
            assertThat(preferences.getValue("defaultReminderTime").jsonPrimitive.content).isEqualTo("09:00:00")
            assertThat(preferences.getValue("updatedAt").jsonPrimitive.content).isEqualTo("2026-11-15T10:00:00Z")
        }

    @Test
    fun export_above_the_limit_does_not_touch_the_destination() =
        runBlocking {
            reminders.createWithItem(URL, FIRST_LOCAL, ZONE_ID)
            val gateway = FakeFileGateway()

            val result = backup(gateway, maxDocumentBytes = 10).export(LOCATION)

            assertThat(result).isEqualTo(ExportResult.TooLarge)
            assertThat(gateway.written).isNull()
        }

    @Test
    fun a_failed_copy_reports_export_error_without_a_partial_warning() =
        runBlocking {
            reminders.createWithItem(URL, FIRST_LOCAL, ZONE_ID)
            val gateway = FakeFileGateway(outcome = WriteOutcome.Failed(destinationTouched = false))

            val result = backup(gateway).export(LOCATION)

            assertThat(result).isEqualTo(ExportResult.Failure(partialFileMayRemain = false))
            assertThat(gateway.deleted).isFalse()
        }

    @Test
    fun a_failed_copy_after_the_destination_is_opened_deletes_the_partial_file() =
        runBlocking {
            reminders.createWithItem(URL, FIRST_LOCAL, ZONE_ID)
            val gateway = FakeFileGateway(outcome = WriteOutcome.Failed(destinationTouched = true))

            val result = backup(gateway).export(LOCATION)

            assertThat(result).isEqualTo(ExportResult.Failure(partialFileMayRemain = false))
            assertThat(gateway.deleted).isTrue()
        }

    @Test
    fun a_failed_direct_write_deletes_the_partial_file() =
        runBlocking {
            reminders.createWithItem(URL, FIRST_LOCAL, ZONE_ID)
            val gateway = FakeFileGateway(outcome = WriteOutcome.Failed(destinationTouched = true))

            val result = backup(gateway).export(LOCATION)

            assertThat(result).isEqualTo(ExportResult.Failure(partialFileMayRemain = false))
            assertThat(gateway.deleted).isTrue()
        }

    @Test
    fun export_does_not_write_a_document_the_import_would_reject() =
        runBlocking {
            // An item without its reminder is not a state the app creates, but the database can
            // hold it; the import rejects it as invalid_state, so the export must refuse it too
            // instead of writing a file it would later refuse.
            database.itemDao().insert(
                ItemEntity(
                    id = ITEM_ID,
                    url = URL,
                    status = ItemStatus.ACTIVE,
                    createdAt = CREATE_CLOCK.instant(),
                    updatedAt = CREATE_CLOCK.instant(),
                ),
            )
            val gateway = FakeFileGateway()

            val result = backup(gateway).export(LOCATION)

            assertThat(result).isEqualTo(ExportResult.Failure(partialFileMayRemain = false))
            assertThat(gateway.written).isNull()
        }

    @Test
    fun a_partial_file_that_cannot_be_deleted_is_reported() =
        runBlocking {
            reminders.createWithItem(URL, FIRST_LOCAL, ZONE_ID)
            val gateway =
                FakeFileGateway(outcome = WriteOutcome.Failed(destinationTouched = true), deleteSucceeds = false)

            val result = backup(gateway).export(LOCATION)

            assertThat(result).isEqualTo(ExportResult.Failure(partialFileMayRemain = true))
        }

    @Test
    fun a_revoked_permission_opening_the_direct_destination_keeps_the_existing_backup() =
        runBlocking {
            reminders.createWithItem(URL, FIRST_LOCAL, ZONE_ID)
            val context = ApplicationProvider.getApplicationContext<Context>()
            val resolver = shadowOf(context.contentResolver)
            resolver.registerOutputStreamSupplier(DESTINATION) { throw SecurityException("revoked") }
            val gateway = AndroidFileGateway(context, File(temporaryFolder.root, "missing"))

            val result = backup(gateway).export(LOCATION)

            assertThat(result).isEqualTo(ExportResult.Failure(partialFileMayRemain = false))
            @Suppress("DEPRECATION")
            assertThat(resolver.deletedUris).doesNotContain(DESTINATION)
        }

    @Test
    fun a_successful_export_records_when_the_backup_was_made() =
        runBlocking {
            reminders.createWithItem(URL, FIRST_LOCAL, ZONE_ID)

            backup(FakeFileGateway()).export(LOCATION)

            assertThat(lastBackupAt()).isEqualTo(EXPORT_CLOCK.instant())
        }

    @Test
    fun a_refused_export_records_no_backup() =
        runBlocking {
            reminders.createWithItem(URL, FIRST_LOCAL, ZONE_ID)

            backup(FakeFileGateway(), maxDocumentBytes = 10).export(LOCATION)

            assertThat(lastBackupAt()).isNull()
        }

    @Test
    fun a_backup_that_was_written_is_a_success_even_when_its_date_cannot_be_recorded() =
        runBlocking {
            reminders.createWithItem(URL, FIRST_LOCAL, ZONE_ID)
            database.openHelper.writableDatabase.execSQL("DROP TABLE preferences")

            assertThat(backup(FakeFileGateway()).export(LOCATION)).isEqualTo(ExportResult.Success)
        }

    private suspend fun lastBackupAt(): Instant? = Preferences(database).observe().first().lastBackupAt

    @Test
    fun suggested_file_name_uses_the_injected_clock_and_zone() {
        assertThat(backup(FakeFileGateway()).suggestedFileName()).isEqualTo("riffs-2026-11-15-1000.json")

        val newYork = Clock.fixed(Instant.parse("2026-11-16T03:00:00Z"), ZoneId.of("America/New_York"))
        val inNewYork = Backup(database, items, reminders, newYork, FakeFileGateway())

        assertThat(inNewYork.suggestedFileName()).isEqualTo("riffs-2026-11-15-2200.json")
    }

    @Test
    fun export_declares_the_json_type_and_the_five_mebibyte_limit() {
        assertThat(Backup.MIME_TYPE).isEqualTo("application/json")
        assertThat(Backup.MAX_DOCUMENT_BYTES).isEqualTo(5 * 1024 * 1024)
    }

    private fun backup(
        gateway: FileGateway,
        maxDocumentBytes: Int = Backup.MAX_DOCUMENT_BYTES,
    ): Backup = Backup(database, items, reminders, EXPORT_CLOCK, gateway, maxDocumentBytes)

    private fun parse(bytes: ByteArray): kotlinx.serialization.json.JsonElement =
        Json.parseToJsonElement(bytes.toString(Charsets.UTF_8))

    private fun golden(name: String): String =
        requireNotNull(javaClass.classLoader?.getResourceAsStream(name)) { "missing test resource $name" }
            .bufferedReader()
            .use { it.readText() }

    private companion object {
        const val ITEM_ID = "00000000-0000-4000-8000-000000000001"
        const val ITEM_ID_1 = "00000000-0000-4000-8000-000000000001"
        const val ITEM_ID_2 = "00000000-0000-4000-8000-000000000002"
        const val RULE_ID = "00000000-0000-4000-8000-000000000003"
        const val RULE_ID_1 = "00000000-0000-4000-8000-000000000003"
        const val RULE_ID_2 = "00000000-0000-4000-8000-000000000004"
        const val URL = "https://example.com/album"
        const val URL_2 = "https://example.com/song"
        val DESTINATION: Uri = Uri.parse("content://test/backup.json")
        val LOCATION: FileLocation = FileLocation(DESTINATION.toString())
        val FIRST_LOCAL: LocalDateTime = LocalDateTime.parse("2026-11-22T09:00")
        val ANCHOR_DATE: LocalDate = LocalDate.parse("2026-11-20")
        val ANCHOR_TIME: LocalTime = LocalTime.parse("09:00")
        val ZONE_ID: ZoneId = ZoneId.of("Europe/Lisbon")
        val CREATE_CLOCK: Clock = Clock.fixed(Instant.parse("2026-11-15T09:00:00Z"), ZONE_ID)
        val EXPORT_CLOCK: Clock = Clock.fixed(Instant.parse("2026-11-15T10:00:00Z"), ZONE_ID)
    }
}

private class FakeFileGateway(
    private val outcome: WriteOutcome = WriteOutcome.Written,
    private val deleteSucceeds: Boolean = true,
) : FileGateway {
    var written: ByteArray? = null
        private set
    var deleted: Boolean = false
        private set

    override fun read(
        source: FileLocation,
        limit: Int,
    ): ReadOutcome = ReadOutcome.Failed

    override fun write(
        destination: FileLocation,
        bytes: ByteArray,
    ): WriteOutcome {
        written = bytes
        return outcome
    }

    override fun delete(destination: FileLocation): Boolean {
        deleted = true
        return deleteSucceeds
    }
}

private const val BACKUP_TEST_SDK = 35
