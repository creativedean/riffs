// SPDX-License-Identifier: AGPL-3.0-or-later

package io.github.creativedean.riffs.ui.recovery

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.google.common.truth.Truth.assertThat
import io.github.creativedean.riffs.database.LocalData
import io.github.creativedean.riffs.database.RiffsDatabase
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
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

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [RECOVERY_TEST_SDK])
class DataRecoveryViewModelTest {
    private val context: Context = ApplicationProvider.getApplicationContext()
    private val file: File = context.getDatabasePath(RiffsDatabase.FILE_NAME)
    private val dispatcher = UnconfinedTestDispatcher()
    private val data = LocalData(context, dispatcher)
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
    fun a_screen_left_behind_cannot_delete_the_data_another_one_already_recovered() {
        val behind = damagedViewModel()
        behind.requestDelete()
        val other = viewModel()
        other.requestDelete()
        other.confirmDelete()

        behind.recheck()
        behind.confirmDelete()

        assertThat(behind.uiState.value).isEqualTo(DataRecoveryUiState.Ready)
        assertThat(deletions).isEqualTo(1)
    }

    @Test
    fun rechecking_an_unreadable_file_keeps_the_screen_and_the_file() {
        val viewModel = damagedViewModel()
        viewModel.requestDelete()

        viewModel.recheck()

        assertThat(viewModel.uiState.value).isEqualTo(DataRecoveryUiState.Damaged(confirmingDelete = true))
        assertThat(file.readBytes()).isEqualTo(GARBAGE)
    }

    private companion object {
        val GARBAGE = ByteArray(8_192) { 0x5A }
    }
}

private const val RECOVERY_TEST_SDK = 35
