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
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import com.google.common.truth.Truth.assertThat
import io.github.creativedean.riffs.MainActivity
import io.github.creativedean.riffs.R
import io.github.creativedean.riffs.awaitText
import io.github.creativedean.riffs.database.RiffsDatabase
import io.github.creativedean.riffs.share.ShareActivity
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import java.io.File

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [GATE_TEST_SDK])
class DataRecoveryGateTest {
    @get:Rule
    val compose = createEmptyComposeRule()

    private val context: Context = ApplicationProvider.getApplicationContext()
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

            tap(R.string.db_retry)
            compose.awaitText(text(R.string.db_recover_title))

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
            tap(R.string.create)
            compose.awaitText(text(R.string.field_link))
        }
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
    fun the_screen_the_user_was_on_comes_back_after_the_process_is_restarted() {
        file.delete()
        val saved = Bundle()
        val first = Robolectric.buildActivity(MainActivity::class.java).setup()
        compose.awaitText(text(R.string.empty_title))
        tap(R.string.create)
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
