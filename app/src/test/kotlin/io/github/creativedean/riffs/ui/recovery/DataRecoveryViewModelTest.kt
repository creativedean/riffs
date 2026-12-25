// SPDX-License-Identifier: AGPL-3.0-or-later

package io.github.creativedean.riffs.ui.recovery

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.google.common.truth.Truth.assertThat
import io.github.creativedean.riffs.database.LocalData
import io.github.creativedean.riffs.database.RiffsDatabase
import io.github.creativedean.riffs.items.ItemEntity
import io.github.creativedean.riffs.items.ItemStatus
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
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
import java.time.Instant
import kotlin.coroutines.CoroutineContext

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [RECOVERY_TEST_SDK])
class DataRecoveryViewModelTest {
    private val context: Context = ApplicationProvider.getApplicationContext()
    private val file: File = context.getDatabasePath(RiffsDatabase.FILE_NAME)
    private val dispatcher = UnconfinedTestDispatcher()
    private val io = HoldableDispatcher()
    private val data = LocalData(context, io)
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

    private fun viewModel() =
        DataRecoveryViewModel(
            data = data,
            onDeleted = { deletions++ },
            onRecovered = {
                recoveries++
                afterRecovery()
            },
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
        File(file, "kept").apply { requireNotNull(parentFile).mkdirs() }.writeText("kept")
        val viewModel = viewModel()
        viewModel.requestDelete()

        viewModel.confirmDelete()

        assertThat(viewModel.uiState.value).isEqualTo(DataRecoveryUiState.Damaged())
        assertThat(deletions).isEqualTo(0)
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
    fun confirming_while_the_recheck_is_still_running_removes_nothing() {
        val behind = damagedViewModel()
        behind.requestDelete()
        recoverOnAnotherScreenAndSave()

        io.hold()
        behind.recheck()
        behind.confirmDelete()
        io.release()

        assertThat(savedUrls()).containsExactly(URL)
        assertThat(behind.uiState.value).isEqualTo(DataRecoveryUiState.Ready)
        assertThat(deletions).isEqualTo(1)
    }

    private fun recoverOnAnotherScreenAndSave() {
        val other = viewModel()
        other.requestDelete()
        other.confirmDelete()
        runBlocking {
            data.database.itemDao().insert(
                ItemEntity(
                    "00000000-0000-4000-8000-000000000001",
                    URL,
                    ItemStatus.ACTIVE,
                    Instant.EPOCH,
                    Instant.EPOCH,
                ),
            )
        }
    }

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
        val GARBAGE = ByteArray(8_192) { 0x5A }
    }
}

private const val RECOVERY_TEST_SDK = 35
