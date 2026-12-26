// SPDX-License-Identifier: AGPL-3.0-or-later

package io.github.creativedean.riffs.ui.settings

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.google.common.truth.Truth.assertThat
import io.github.creativedean.riffs.UuidV4
import io.github.creativedean.riffs.backup.Backup
import io.github.creativedean.riffs.backup.BackupImport
import io.github.creativedean.riffs.backup.FileGateway
import io.github.creativedean.riffs.backup.FileLocation
import io.github.creativedean.riffs.backup.ReadOutcome
import io.github.creativedean.riffs.backup.WriteOutcome
import io.github.creativedean.riffs.database.RiffsDatabase
import io.github.creativedean.riffs.items.Items
import io.github.creativedean.riffs.preferences.Preferences
import io.github.creativedean.riffs.reminders.Reminders
import io.github.creativedean.riffs.schedule.ScheduleRebuilder
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import kotlinx.coroutines.withTimeout
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.time.Clock
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneId

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [SETTINGS_TEST_SDK])
class SettingsViewModelTest {
    private val zone = ZoneId.of("Europe/Lisbon")
    private val clock = Clock.fixed(Instant.parse("2026-11-15T12:00:00Z"), zone)
    private val database =
        Room.inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext(), RiffsDatabase::class.java).build()
    private val items = Items(database, clock, UuidV4)
    private val reminders = Reminders(database, items, clock, UuidV4)
    private val files = MemoryFiles()
    private var schedule = ScheduleRebuilder {}

    @Before
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
    }

    @After
    fun tearDown() {
        database.close()
        Dispatchers.resetMain()
    }

    private fun viewModel(maxDocumentBytes: Int = Backup.MAX_DOCUMENT_BYTES) =
        SettingsViewModel(
            backup = Backup(database, items, reminders, clock, files, maxDocumentBytes),
            backupImport = BackupImport(database, items, reminders, clock, files) { schedule.rescheduleAll() },
            preferences = Preferences(database),
            clock = clock,
            dispatcher = UnconfinedTestDispatcher(),
        )

    private fun seed(url: String) =
        runBlocking { reminders.createWithItem(url, LocalDateTime.parse("2026-11-20T18:30"), zone) }

    private fun urls() = runBlocking { items.readAll().map { it.url } }

    private fun SettingsViewModel.await(condition: (SettingsUiState) -> Boolean): SettingsUiState =
        runBlocking { withTimeout(AWAIT_MS) { uiState.first(condition) } }

    private fun SettingsViewModel.awaitMessage() = await { it.message != null }.message

    /** A backup of one reminder for [url], left in [files]; the database is then given another one. */
    private fun backupOf(url: String) {
        seed(url)
        val model = viewModel()
        model.onExportDestination(FILE)
        model.awaitMessage()
        val id = runBlocking { items.readAll().single().id }
        runBlocking { reminders.delete(id) }
        seed(OTHER)
    }

    @Test
    fun export_with_nothing_saved_says_so_without_asking_for_a_destination() {
        val model = viewModel()

        model.requestExport()

        assertThat(model.awaitMessage()).isEqualTo(SettingsMessage.EXPORT_NO_DATA)
        assertThat(model.uiState.value.exportFileName).isNull()
    }

    @Test
    fun export_asks_for_a_destination_with_the_suggested_name_and_writes_the_chosen_one() {
        seed(URL)
        val model = viewModel()

        model.requestExport()
        val name = model.await { it.exportFileName != null }.exportFileName
        model.onExportDestinationAsked()
        model.onExportDestination(FILE)

        assertThat(name).isEqualTo("riffs-2026-11-15-1200.json")
        assertThat(model.awaitMessage()).isEqualTo(SettingsMessage.EXPORT_SUCCESS)
        assertThat(files.content?.decodeToString()).contains(URL)
    }

    @Test
    fun data_too_large_for_one_file_is_refused_before_a_destination_is_asked_for() {
        seed(URL)
        val model = viewModel(maxDocumentBytes = 10)

        model.requestExport()

        assertThat(model.awaitMessage()).isEqualTo(SettingsMessage.EXPORT_TOO_LARGE)
        assertThat(model.uiState.value.exportFileName).isNull()
    }

    @Test
    fun leaving_the_picker_without_a_destination_says_nothing_was_saved() {
        val model = viewModel()

        model.onExportDestination(null)

        assertThat(model.awaitMessage()).isEqualTo(SettingsMessage.EXPORT_CANCELLED)
        assertThat(files.content).isNull()
    }

    @Test
    fun a_failed_write_is_an_export_error_and_warns_when_a_partial_file_may_remain() {
        seed(URL)
        files.writeFails = true
        val model = viewModel()

        model.onExportDestination(FILE)
        assertThat(model.awaitMessage()).isEqualTo(SettingsMessage.EXPORT_ERROR)

        files.deleteFails = true
        model.onExportDestination(FILE)
        assertThat(model.await { it.message == SettingsMessage.EXPORT_PARTIAL }.working).isNull()
    }

    @Test
    fun a_valid_backup_waits_for_confirmation_and_then_replaces_the_data() {
        backupOf(URL)
        val model = viewModel()

        model.onImportSource(FILE)
        model.await { it.importSource != null }
        assertThat(urls()).containsExactly(OTHER)
        model.confirmImport()

        assertThat(model.awaitMessage()).isEqualTo(SettingsMessage.IMPORT_SUCCESS)
        assertThat(urls()).containsExactly(URL)
    }

    @Test
    fun an_import_keeps_what_this_device_recorded_about_itself() {
        backupOf(URL)
        runBlocking { Preferences(database).update { it.copy(notificationsRequested = true) } }
        val before = runBlocking { Preferences(database).observe().first() }
        val model = viewModel()

        model.onImportSource(FILE)
        model.await { it.importSource != null }
        model.confirmImport()

        assertThat(model.awaitMessage()).isEqualTo(SettingsMessage.IMPORT_SUCCESS)
        assertThat(runBlocking { Preferences(database).observe().first() }).isEqualTo(before)
    }

    @Test
    fun cancelling_the_confirmation_keeps_the_data() {
        backupOf(URL)
        val model = viewModel()

        model.onImportSource(FILE)
        model.await { it.importSource != null }
        model.cancelImport()

        assertThat(model.uiState.value.importSource).isNull()
        assertThat(urls()).containsExactly(OTHER)
    }

    @Test
    fun an_invalid_file_is_refused_without_asking_for_confirmation() {
        seed(URL)
        files.content = "not a backup".toByteArray()
        val model = viewModel()

        model.onImportSource(FILE)

        assertThat(model.awaitMessage()).isEqualTo(SettingsMessage.IMPORT_ERROR)
        assertThat(model.uiState.value.importSource).isNull()
        assertThat(urls()).containsExactly(URL)
    }

    @Test
    fun a_file_above_the_limit_says_it_is_too_large() {
        files.content = ByteArray(Backup.MAX_DOCUMENT_BYTES + 1)
        val model = viewModel()

        model.onImportSource(FILE)

        assertThat(model.awaitMessage()).isEqualTo(SettingsMessage.IMPORT_TOO_LARGE)
    }

    @Test
    fun a_failed_reschedule_says_the_data_was_imported() {
        backupOf(URL)
        schedule = ScheduleRebuilder { error("refused") }
        val model = viewModel()

        model.onImportSource(FILE)
        model.await { it.importSource != null }
        model.confirmImport()

        assertThat(model.awaitMessage()).isEqualTo(SettingsMessage.IMPORT_RESCHEDULE_ERROR)
        assertThat(urls()).containsExactly(URL)
    }

    @Test
    fun the_last_backup_is_none_until_an_export_succeeds_and_then_its_local_time() {
        seed(URL)
        val model = viewModel()
        assertThat(model.await { it.records != null }.records?.lastBackup).isNull()

        model.onExportDestination(FILE)

        assertThat(model.await { it.records?.lastBackup != null }.records?.lastBackup)
            .isEqualTo(LocalDateTime.parse("2026-11-15T12:00"))
    }

    @Test
    fun a_requested_notification_permission_is_reported() {
        runBlocking { Preferences(database).update { it.copy(notificationsRequested = true) } }

        val state = viewModel().await { it.records != null }

        assertThat(state.records?.notificationsRequested).isTrue()
    }

    private class MemoryFiles : FileGateway {
        var content: ByteArray? = null
        var writeFails = false
        var deleteFails = false

        override fun read(
            source: FileLocation,
            limit: Int,
        ): ReadOutcome {
            val bytes = content ?: return ReadOutcome.Failed
            return if (bytes.size > limit) ReadOutcome.TooLarge else ReadOutcome.Content(bytes)
        }

        override fun write(
            destination: FileLocation,
            bytes: ByteArray,
        ): WriteOutcome {
            if (writeFails) return WriteOutcome.Failed(destinationTouched = true)
            content = bytes
            return WriteOutcome.Written
        }

        override fun delete(destination: FileLocation): Boolean = !deleteFails
    }

    private companion object {
        const val URL = "https://open.spotify.com/track/1"
        const val OTHER = "https://open.spotify.com/track/2"
        const val AWAIT_MS = 5_000L
        val FILE = FileLocation("content://backup")
    }
}

private const val SETTINGS_TEST_SDK = 35
