// SPDX-License-Identifier: AGPL-3.0-or-later

package io.github.creativedean.riffs.ui.recovery

import android.app.Notification
import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.junit4.v2.createEmptyComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.lifecycle.Lifecycle
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import com.google.common.truth.Truth.assertThat
import io.github.creativedean.riffs.MainActivity
import io.github.creativedean.riffs.R
import io.github.creativedean.riffs.RiffsApplication
import io.github.creativedean.riffs.awaitText
import io.github.creativedean.riffs.database.RiffsDatabase
import io.github.creativedean.riffs.notification.openReminderIntent
import io.github.creativedean.riffs.share.ShareActivity
import kotlinx.coroutines.runBlocking
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import java.io.File
import java.time.LocalDate
import java.time.LocalTime

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [GATE_TEST_SDK])
class DataRecoveryGateTest {
    @get:Rule
    val compose = createEmptyComposeRule()

    private val context: Context = ApplicationProvider.getApplicationContext()
    private val application = context as RiffsApplication
    private val file: File = context.getDatabasePath(RiffsDatabase.FILE_NAME)

    @Before
    fun damageTheFile() {
        requireNotNull(file.parentFile).mkdirs()
        file.writeBytes(GARBAGE)
    }

    private fun text(id: Int): String = context.getString(id)

    private fun tap(id: Int) = compose.onNodeWithText(text(id)).performClick()

    private fun tapInDialog(id: Int) {
        // The dialog's buttons are composed a frame after its text.
        compose.waitForIdle()
        compose.onNode(hasText(text(id)) and hasAnyAncestor(isDialog())).performClick()
    }

    @Test
    fun a_damaged_file_blocks_the_application_and_is_deleted_only_after_the_second_confirmation() {
        val notifications = context.getSystemService(NotificationManager::class.java)
        notifications.notify(1, Notification.Builder(context, "reminders").build())
        ActivityScenario.launch(MainActivity::class.java).use {
            compose.awaitText(text(R.string.db_recover_title))
            compose.onNodeWithText(text(R.string.empty_title)).assertDoesNotExist()

            tap(R.string.db_delete_confirm)
            compose.awaitText(text(R.string.db_delete_body))
            assertThat(file.readBytes()).isEqualTo(GARBAGE)

            tapInDialog(R.string.db_delete_keep)
            compose.onNodeWithText(text(R.string.db_delete_body)).assertDoesNotExist()
            assertThat(file.readBytes()).isEqualTo(GARBAGE)

            tap(R.string.db_delete_confirm)
            compose.awaitText(text(R.string.db_delete_body))
            tapInDialog(R.string.db_delete_confirm)
            compose.awaitText(text(R.string.empty_title))

            assertThat(shadowOf(notifications).size()).isEqualTo(0)
            tap(R.string.save_first)
            compose.awaitText(text(R.string.field_link))
        }
    }

    @Test
    fun a_file_that_cannot_be_opened_is_not_called_damaged_and_offers_only_retry() {
        file.delete()
        // A directory in the database's place: SQLite cannot open it, and nothing says it is corrupt.
        val kept = File(file, "kept").apply { requireNotNull(parentFile).mkdirs() }
        kept.writeText("kept")

        ActivityScenario.launch(MainActivity::class.java).use {
            compose.awaitText(text(R.string.db_unavailable_body))
            compose.onNodeWithText(text(R.string.db_recover_body)).assertDoesNotExist()
            compose.onNodeWithText(text(R.string.db_delete_confirm)).assertDoesNotExist()
            assertThat(kept.exists()).isTrue()

            file.deleteRecursively()
            tap(R.string.db_retry)

            compose.awaitText(text(R.string.empty_title))
        }
    }

    @Test
    fun retry_on_the_screen_reads_the_data_again_once_the_file_can_be_read() {
        ActivityScenario.launch(MainActivity::class.java).use {
            compose.awaitText(text(R.string.db_recover_title))
            file.delete()

            tap(R.string.db_retry)

            compose.awaitText(text(R.string.empty_title))
        }
    }

    @Test
    fun a_stopped_window_shows_the_data_of_the_instance_that_replaced_its_own() {
        file.delete()
        val localData = application.localData
        ActivityScenario.launch(MainActivity::class.java).use { scenario ->
            compose.awaitText(text(R.string.empty_title))
            scenario.moveToState(Lifecycle.State.CREATED)
            // What the other window does after SQLite reports the damage: delete, then use the new instance.
            localData.database.damaged.value = true
            runBlocking {
                localData.delete()
                application.container.createReminder.create(
                    "https://open.spotify.com/track/1",
                    LocalDate.now().plusDays(1),
                    LocalTime.NOON,
                )
            }

            scenario.moveToState(Lifecycle.State.RESUMED)

            compose.waitForIdle()
            compose.onNodeWithText(text(R.string.empty_title)).assertDoesNotExist()
        }
    }

    @Test
    fun a_notification_for_a_deleted_reminder_opens_the_first_launch_screen() {
        val intent = openReminderIntent(context, "00000000-0000-4000-8000-000000000001")

        ActivityScenario.launch<MainActivity>(intent).use {
            deleteFromTheRecoveryScreen()

            compose.awaitText(text(R.string.empty_title))
        }
    }

    @Test
    fun a_screen_saved_before_the_data_was_deleted_is_not_restored() {
        file.delete()
        val saved = Bundle()
        val first = Robolectric.buildActivity(MainActivity::class.java).setup()
        compose.awaitText(text(R.string.empty_title))
        tap(R.string.save_first)
        compose.awaitText(text(R.string.field_link))
        first
            .saveInstanceState(saved)
            .pause()
            .stop()
            .destroy()
        application.localData.database.damaged.value = true

        Robolectric.buildActivity(MainActivity::class.java).setup(saved)
        deleteFromTheRecoveryScreen()

        compose.awaitText(text(R.string.empty_title))
    }

    private fun deleteFromTheRecoveryScreen() {
        compose.awaitText(text(R.string.db_recover_title))
        tap(R.string.db_delete_confirm)
        compose.awaitText(text(R.string.db_delete_body))
        tapInDialog(R.string.db_delete_confirm)
    }

    @Test
    fun sharing_a_link_over_a_damaged_file_shows_the_recovery_screen() {
        val share =
            Intent(context, ShareActivity::class.java)
                .setAction(Intent.ACTION_SEND)
                .setType("text/plain")
                .putExtra(Intent.EXTRA_TEXT, "https://open.spotify.com/track/1")

        ActivityScenario.launch<ShareActivity>(share).use {
            compose.awaitText(text(R.string.db_recover_title))

            assertThat(file.readBytes()).isEqualTo(GARBAGE)
        }
    }

    @Test
    fun the_screen_the_user_was_on_comes_back_in_a_new_activity_without_its_view_models() {
        file.delete()
        val saved = Bundle()
        val first = Robolectric.buildActivity(MainActivity::class.java).setup()
        compose.awaitText(text(R.string.empty_title))
        tap(R.string.save_first)
        compose.awaitText(text(R.string.field_link))
        first
            .saveInstanceState(saved)
            .pause()
            .stop()
            .destroy()

        // A new controller has no retained view model, so the gate opens the data again first.
        Robolectric.buildActivity(MainActivity::class.java).setup(saved)

        compose.awaitText(text(R.string.field_link))
    }

    private companion object {
        val GARBAGE = ByteArray(8_192) { 0x5A }
    }
}

private const val GATE_TEST_SDK = 35
