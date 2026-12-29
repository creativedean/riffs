// SPDX-License-Identifier: AGPL-3.0-or-later

package io.github.creativedean.riffs.ui.recovery

import android.content.Context
import android.content.ContextWrapper
import android.database.sqlite.SQLiteDiskIOException
import android.database.sqlite.SQLiteFullException
import androidx.test.core.app.ApplicationProvider
import com.google.common.truth.Truth.assertThat
import io.github.creativedean.riffs.IdGenerator
import io.github.creativedean.riffs.backup.AndroidOldSchemaReader
import io.github.creativedean.riffs.backup.FileGateway
import io.github.creativedean.riffs.backup.FileLocation
import io.github.creativedean.riffs.backup.MigrationBackup
import io.github.creativedean.riffs.backup.OldSchemaReader
import io.github.creativedean.riffs.backup.ReadOutcome
import io.github.creativedean.riffs.backup.WriteOutcome
import io.github.creativedean.riffs.database.LocalData
import io.github.creativedean.riffs.database.OpenFailures
import io.github.creativedean.riffs.database.RiffsDatabase
import io.github.creativedean.riffs.items.ItemEntity
import io.github.creativedean.riffs.items.ItemStatus
import io.github.creativedean.riffs.items.Items
import io.github.creativedean.riffs.reminders.Reminders
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File
import java.time.Clock
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneId
import kotlin.coroutines.CoroutineContext

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [RECOVERY_TEST_SDK])
class DataRecoveryViewModelTest {
    private val context: Context = ApplicationProvider.getApplicationContext()
    private val file: File = context.getDatabasePath(RiffsDatabase.FILE_NAME)
    private val dispatcher = UnconfinedTestDispatcher()
    private val io = HoldableDispatcher()
    private val failures = OpenFailures()
    private val data = LocalData(context, io, failures::database)
    private val gateway = MemoryGateway()
    private val clock = Clock.fixed(Instant.parse("2026-11-15T10:00:00Z"), ZoneId.of("Europe/Lisbon"))
    private var deletions = 0
    private var recoveries = 0
    private var afterRecovery: suspend () -> Unit = {}

    @Before
    fun setUp() {
        Dispatchers.setMain(dispatcher)
    }

    @After
    fun tearDown() {
        data.database.close()
        Dispatchers.resetMain()
    }

    private fun viewModel(
        localData: LocalData = data,
        backup: MigrationBackup = migrationBackup(),
    ) = DataRecoveryViewModel(
        data = localData,
        migrationBackup = backup,
        onDeleted = { deletions++ },
        onRecovered = {
            recoveries++
            afterRecovery()
        },
        dispatcher = io,
    )

    private fun migrationBackup(
        reader: OldSchemaReader = AndroidOldSchemaReader(),
        path: String = file.path,
    ) = MigrationBackup(path, clock, gateway, reader)

    private fun pendingData(
        pending: () -> Boolean,
        onMigrating: () -> Unit = {},
    ): LocalData =
        LocalData(
            context,
            io,
            openDatabase = { RiffsDatabase.open(it) },
            openMigrating = {
                onMigrating()
                RiffsDatabase.open(it)
            },
            destructivePending = pending,
        )

    private fun damagedViewModel(): DataRecoveryViewModel {
        requireNotNull(file.parentFile).mkdirs()
        file.writeBytes(GARBAGE)
        return viewModel()
    }

    @Test
    fun a_readable_database_is_ready() {
        assertThat(viewModel().uiState.value).isEqualTo(DataRecoveryUiState.Ready)
    }

    @Test
    fun confirming_without_having_asked_to_delete_removes_nothing() {
        val viewModel = damagedViewModel()

        viewModel.confirmDelete()

        assertThat(file.readBytes()).isEqualTo(GARBAGE)
        assertThat(deletions).isEqualTo(0)
    }

    @Test
    fun asking_to_delete_only_opens_the_confirmation() {
        val viewModel = damagedViewModel()

        viewModel.requestDelete()

        assertThat(viewModel.uiState.value).isEqualTo(DataRecoveryUiState.Damaged(confirmingDelete = true))
        assertThat(file.readBytes()).isEqualTo(GARBAGE)
    }

    @Test
    fun keeping_the_data_closes_the_confirmation_and_a_later_confirm_removes_nothing() {
        val viewModel = damagedViewModel()
        viewModel.requestDelete()

        viewModel.keepData()
        viewModel.confirmDelete()

        assertThat(viewModel.uiState.value).isEqualTo(DataRecoveryUiState.Damaged())
        assertThat(file.readBytes()).isEqualTo(GARBAGE)
    }

    @Test
    fun a_confirmed_delete_replaces_the_file_and_is_ready() {
        val viewModel = damagedViewModel()
        viewModel.requestDelete()

        viewModel.confirmDelete()

        assertThat(viewModel.uiState.value).isEqualTo(DataRecoveryUiState.Ready)
        assertThat(file.readBytes()).isNotEqualTo(GARBAGE)
        assertThat(deletions).isEqualTo(1)
    }

    @Test
    fun a_failed_delete_stays_on_the_recovery_screen() {
        requireNotNull(file.parentFile).mkdirs()
        file.writeBytes(GARBAGE)
        val stuck =
            object : ContextWrapper(context) {
                override fun deleteDatabase(name: String?): Boolean = false
            }
        val stuckData = LocalData(stuck, io)
        val viewModel =
            DataRecoveryViewModel(
                stuckData,
                migrationBackup = migrationBackup(),
                onDeleted = { deletions++ },
                onRecovered = {},
            )
        viewModel.requestDelete()

        viewModel.confirmDelete()

        assertThat(viewModel.uiState.value).isEqualTo(DataRecoveryUiState.Damaged())
        assertThat(deletions).isEqualTo(0)
        stuckData.database.close()
    }

    @Test
    fun a_temporary_failure_offers_no_deletion() {
        failures.current = SQLiteFullException()
        val viewModel = viewModel()

        viewModel.requestDelete()
        viewModel.confirmDelete()
        viewModel.keepData()

        assertThat(viewModel.uiState.value).isEqualTo(DataRecoveryUiState.Unavailable)
        assertThat(deletions).isEqualTo(0)
    }

    @Test
    fun retry_after_a_temporary_failure_reads_the_data_again() {
        failures.current = SQLiteFullException()
        val viewModel = viewModel()

        viewModel.retry()
        assertThat(viewModel.uiState.value).isEqualTo(DataRecoveryUiState.Unavailable)
        failures.current = null
        viewModel.retry()

        assertThat(viewModel.uiState.value).isEqualTo(DataRecoveryUiState.Ready)
        assertThat(recoveries).isEqualTo(1)
    }

    @Test
    fun data_found_readable_on_resume_after_a_temporary_failure_is_recovered() {
        failures.current = SQLiteFullException()
        val viewModel = viewModel()
        failures.current = null

        viewModel.recheck()

        assertThat(viewModel.uiState.value).isEqualTo(DataRecoveryUiState.Ready)
        assertThat(recoveries).isEqualTo(1)
    }

    @Test
    fun a_confirmation_left_open_removes_nothing_once_the_failure_is_temporary() {
        val viewModel = damagedViewModel()
        viewModel.requestDelete()
        failures.current = SQLiteDiskIOException()

        viewModel.confirmDelete()

        assertThat(viewModel.uiState.value).isEqualTo(DataRecoveryUiState.Unavailable)
        assertThat(file.readBytes()).isEqualTo(GARBAGE)
        assertThat(deletions).isEqualTo(0)
    }

    @Test
    fun rechecking_closes_a_confirmation_once_the_failure_is_temporary() {
        val viewModel = damagedViewModel()
        viewModel.requestDelete()
        failures.current = SQLiteDiskIOException()

        viewModel.recheck()

        assertThat(viewModel.uiState.value).isEqualTo(DataRecoveryUiState.Unavailable)
    }

    @Test
    fun rechecking_shows_the_damage_a_temporary_failure_hid() {
        failures.current = SQLiteDiskIOException()
        val viewModel = damagedViewModel()
        failures.current = null

        viewModel.recheck()

        assertThat(viewModel.uiState.value).isEqualTo(DataRecoveryUiState.Damaged())
    }

    @Test
    fun retry_deletes_nothing_and_stays_while_the_file_is_unreadable() {
        val viewModel = damagedViewModel()

        viewModel.retry()

        assertThat(viewModel.uiState.value).isEqualTo(DataRecoveryUiState.Damaged())
        assertThat(file.readBytes()).isEqualTo(GARBAGE)
        assertThat(recoveries).isEqualTo(0)
    }

    @Test
    fun retry_is_ready_once_the_file_can_be_read_again() {
        val viewModel = damagedViewModel()
        file.delete()

        viewModel.retry()

        assertThat(viewModel.uiState.value).isEqualTo(DataRecoveryUiState.Ready)
        assertThat(recoveries).isEqualTo(1)
    }

    @Test
    fun damage_reported_while_the_application_is_open_shows_the_recovery_screen() {
        val viewModel = viewModel()

        data.database.damaged.value = true

        assertThat(viewModel.uiState.value).isEqualTo(DataRecoveryUiState.Damaged())
    }

    @Test
    fun damage_found_while_recovering_is_not_hidden_by_the_retry() {
        val viewModel = damagedViewModel()
        file.delete()
        val rebuilding = CompletableDeferred<Unit>()
        afterRecovery = {
            data.database.damaged.value = true
            rebuilding.await()
        }

        viewModel.retry()
        rebuilding.complete(Unit)

        assertThat(viewModel.uiState.value).isEqualTo(DataRecoveryUiState.Damaged())
    }

    @Test
    fun a_confirmation_left_open_cannot_delete_what_another_screen_recovered() {
        val behind = damagedViewModel()
        behind.requestDelete()
        recoverOnAnotherScreenAndSave()

        behind.confirmDelete()

        assertThat(savedUrls()).containsExactly(URL)
        assertThat(behind.uiState.value).isEqualTo(DataRecoveryUiState.Ready)
        assertThat(deletions).isEqualTo(1)
    }

    @Test
    fun confirming_before_the_screen_has_caught_up_with_a_recovery_removes_nothing() {
        val behind = damagedViewModel()
        behind.requestDelete()
        val other = viewModel()
        other.requestDelete()
        val unreadable = data.database

        io.hold()
        other.confirmDelete()
        while (data.database === unreadable) io.runNext()
        val recovered = data.database
        behind.confirmDelete()
        io.release()

        assertThat(data.database).isSameInstanceAs(recovered)
        assertThat(behind.uiState.value).isEqualTo(DataRecoveryUiState.Ready)
        assertThat(deletions).isEqualTo(1)
    }

    @Test
    fun retry_on_a_screen_left_behind_does_not_close_what_another_screen_recovered() {
        val behind = damagedViewModel()
        val other = viewModel()
        file.delete()
        other.retry()
        val recovered = data.database

        behind.retry()

        runBlocking { recovered.itemDao().insert(item()) }
        assertThat(savedUrls()).containsExactly(URL)
    }

    @Test
    fun a_screen_in_recovery_is_ready_as_soon_as_another_recovers_the_data() {
        val behind = damagedViewModel()

        recoverOnAnotherScreenAndSave()

        assertThat(behind.uiState.value).isEqualTo(DataRecoveryUiState.Ready)
    }

    @Test
    fun opening_waits_while_the_instance_is_being_replaced() {
        val viewModel = damagedViewModel()
        io.hold()
        viewModel.retry()

        MainScope().launch { data.open() }

        assertThat(io.pending).isEqualTo(1)
        io.release()
    }

    @Test
    fun a_pending_destructive_migration_waits_for_a_backup_and_a_confirmation() {
        seedOldFile()
        var pending = true
        val local = pendingData({ pending }) { pending = false }
        val viewModel = viewModel(local, migrationBackup())
        try {
            assertThat(viewModel.uiState.value).isEqualTo(DataRecoveryUiState.MigrationRequired())

            viewModel.requestMigrate()
            viewModel.confirmMigration()
            assertThat(viewModel.uiState.value).isEqualTo(DataRecoveryUiState.MigrationRequired())
            assertThat(pending).isTrue()

            viewModel.onExportDestination(DESTINATION)
            assertThat(viewModel.uiState.value)
                .isEqualTo(
                    DataRecoveryUiState.MigrationRequired(
                        exported = true,
                        message = MigrationMessage.EXPORT_SUCCESS,
                    ),
                )
            assertThat(pending).isTrue()

            viewModel.requestMigrate()
            assertThat(viewModel.uiState.value)
                .isEqualTo(
                    DataRecoveryUiState.MigrationRequired(
                        exported = true,
                        confirming = true,
                        message = MigrationMessage.EXPORT_SUCCESS,
                    ),
                )
            viewModel.confirmMigration()

            assertThat(viewModel.uiState.value).isEqualTo(DataRecoveryUiState.Ready)
            assertThat(pending).isFalse()
            assertThat(recoveries).isEqualTo(1)
            assertThat(savedUrls(local)).containsExactly(URL)
        } finally {
            local.database.close()
        }
    }

    @Test
    fun a_failed_backup_keeps_the_old_schema_and_shows_export_error() {
        seedOldFile()
        val local = pendingData({ true })
        val viewModel =
            viewModel(local, migrationBackup(reader = OldSchemaReader { _, _ -> null }))
        try {
            assertThat(viewModel.uiState.value).isEqualTo(DataRecoveryUiState.MigrationRequired())

            viewModel.onExportDestination(DESTINATION)
            assertThat(viewModel.uiState.value)
                .isEqualTo(
                    DataRecoveryUiState.MigrationRequired(message = MigrationMessage.EXPORT_ERROR),
                )
            viewModel.requestMigrate()
            viewModel.confirmMigration()

            assertThat(viewModel.uiState.value)
                .isEqualTo(
                    DataRecoveryUiState.MigrationRequired(message = MigrationMessage.EXPORT_ERROR),
                )
            assertThat(savedUrls(local)).containsExactly(URL)
            assertThat(gateway.written).isNull()
        } finally {
            local.database.close()
        }
    }

    @Test
    fun cancelling_the_backup_picker_keeps_the_old_schema() {
        seedOldFile()
        val local = pendingData({ true })
        val viewModel = viewModel(local, migrationBackup())
        try {
            viewModel.onExportDestination(null)

            assertThat(viewModel.uiState.value)
                .isEqualTo(
                    DataRecoveryUiState.MigrationRequired(message = MigrationMessage.EXPORT_CANCELLED),
                )
            assertThat(savedUrls(local)).containsExactly(URL)
        } finally {
            local.database.close()
        }
    }

    @Test
    fun keeping_the_data_closes_the_migration_confirmation_without_running_it() {
        seedOldFile()
        val local = pendingData({ true })
        val viewModel = viewModel(local, migrationBackup())
        try {
            viewModel.onExportDestination(DESTINATION)
            viewModel.requestMigrate()

            viewModel.keepData()
            viewModel.confirmMigration()

            assertThat(viewModel.uiState.value)
                .isEqualTo(
                    DataRecoveryUiState.MigrationRequired(
                        exported = true,
                        message = MigrationMessage.EXPORT_SUCCESS,
                    ),
                )
            assertThat(savedUrls(local)).containsExactly(URL)
        } finally {
            local.database.close()
        }
    }

    private fun seedOldFile() {
        val database = RiffsDatabase.open(context)
        val items = Items(database, clock, IdGenerator { "00000000-0000-4000-8000-000000000001" })
        val reminders = Reminders(database, items, clock, IdGenerator { "00000000-0000-4000-8000-000000000002" })
        runBlocking {
            reminders.createWithItem(URL, LocalDateTime.parse("2026-11-20T09:00"), ZoneId.of("Europe/Lisbon"))
        }
        database.close()
    }

    private fun savedUrls(local: LocalData): List<String> =
        runBlocking {
            local.database
                .itemDao()
                .readLinks()
                .map { it.url }
        }

    private fun recoverOnAnotherScreenAndSave() {
        val other = viewModel()
        other.requestDelete()
        other.confirmDelete()
        runBlocking { data.database.itemDao().insert(item()) }
    }

    private fun item() =
        ItemEntity("00000000-0000-4000-8000-000000000001", URL, ItemStatus.ACTIVE, Instant.EPOCH, Instant.EPOCH)

    private fun savedUrls(): List<String> =
        runBlocking {
            data.database
                .itemDao()
                .readLinks()
                .map { it.url }
        }

    @Test
    fun rechecking_an_unreadable_file_keeps_the_screen_and_the_file() {
        val viewModel = damagedViewModel()
        viewModel.requestDelete()

        viewModel.recheck()

        assertThat(viewModel.uiState.value).isEqualTo(DataRecoveryUiState.Damaged(confirmingDelete = true))
        assertThat(file.readBytes()).isEqualTo(GARBAGE)
    }

    /** Runs inline, except while held: then the I/O waits, as it does on a busy device. */
    private class HoldableDispatcher : CoroutineDispatcher() {
        private val waiting = ArrayDeque<Runnable>()
        private var held = false

        override fun dispatch(
            context: CoroutineContext,
            block: Runnable,
        ) {
            if (held) waiting.add(block) else block.run()
        }

        val pending: Int get() = waiting.size

        fun runNext() = waiting.removeFirst().run()

        fun hold() {
            held = true
        }

        fun release() {
            held = false
            while (waiting.isNotEmpty()) waiting.removeFirst().run()
        }
    }

    private companion object {
        const val URL = "https://example.com/a"
        val DESTINATION = FileLocation("memory://backup.json")
        val GARBAGE = ByteArray(8_192) { 0x5A }
    }
}

private class MemoryGateway : FileGateway {
    var written: ByteArray? = null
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
        return WriteOutcome.Written
    }

    override fun delete(destination: FileLocation): Boolean = true
}

private const val RECOVERY_TEST_SDK = 35
