// SPDX-License-Identifier: AGPL-3.0-or-later

package io.github.creativedean.riffs.ui.settings

import android.content.Intent
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.google.common.truth.Truth.assertThat
import io.github.creativedean.riffs.AppContainer
import io.github.creativedean.riffs.R
import io.github.creativedean.riffs.UuidV4
import io.github.creativedean.riffs.awaitText
import io.github.creativedean.riffs.backup.AndroidFileGateway
import io.github.creativedean.riffs.database.RiffsDatabase
import io.github.creativedean.riffs.notification.RecordingNotifier
import io.github.creativedean.riffs.schedule.AlarmPorts
import io.github.creativedean.riffs.schedule.InMemoryScheduler
import io.github.creativedean.riffs.ui.RiffsApp
import io.github.creativedean.riffs.ui.detail.OpenOutcome
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import java.time.Clock
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter

/** First launch, settings and about as the user reaches them, down to what Android is asked to open. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [FLOW_TEST_SDK])
class SettingsFlowTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private val context = ApplicationProvider.getApplicationContext<android.content.Context>()
    private val zone = ZoneId.of("Europe/Lisbon")
    private val notifier = RecordingNotifier()
    private val database = Room.inMemoryDatabaseBuilder(context, RiffsDatabase::class.java).build()
    private val container =
        AppContainer(
            database = database,
            clock = Clock.fixed(Instant.parse("2026-11-15T12:00:00Z"), zone),
            ids = UuidV4,
            contentOpener = { OpenOutcome.OPENED },
            fileGateway = AndroidFileGateway(context, context.cacheDir),
            alarmPorts = AlarmPorts(InMemoryScheduler(), notifier),
        )

    @After
    fun tearDown() {
        database.close()
    }

    private fun text(id: Int): String = context.getString(id)

    private fun tap(
        id: Int,
        scroll: Boolean = true,
    ) = compose.onNodeWithText(text(id)).apply { if (scroll) performScrollTo() }.performClick()

    private fun tab(id: Int) = compose.onNode(hasText(text(id)) and hasClickAction())

    private fun openSettings() {
        compose.setContent { RiffsApp(container) }
        tab(R.string.nav_settings).performClick()
        compose.awaitText(text(R.string.data_local))
    }

    private fun started(): Intent = shadowOf(compose.activity).nextStartedActivityForResult.intent

    @Test
    fun the_first_launch_welcomes_and_offers_to_save_the_first_song() {
        compose.setContent { RiffsApp(container) }
        compose.awaitText(text(R.string.welcome_title))
        compose.onNodeWithText(text(R.string.empty_title)).assertExists()
        compose.onNodeWithText(text(R.string.empty_body)).assertExists()
        tab(R.string.nav_reminders).assertIsSelected()

        compose.onNodeWithText(text(R.string.save_first)).performClick()

        compose.awaitText(text(R.string.field_link))
    }

    @Test
    fun export_opens_the_system_picker_for_a_new_json_file() {
        runBlocking {
            container.reminders.createWithItem("https://example.com/a", LocalDateTime.parse("2026-11-20T18:30"), zone)
        }
        openSettings()

        tap(R.string.export_data)
        compose.waitUntil { shadowOf(compose.activity).peekNextStartedActivityForResult() != null }

        val intent = started()
        assertThat(intent.action).isEqualTo(Intent.ACTION_CREATE_DOCUMENT)
        assertThat(intent.type).isEqualTo("application/json")
        assertThat(intent.getStringExtra(Intent.EXTRA_TITLE)).isEqualTo("riffs-2026-11-15-1200.json")
    }

    @Test
    fun import_opens_the_system_picker_for_json_and_plain_text() {
        openSettings()

        tap(R.string.import_data)

        val intent = started()
        assertThat(intent.action).isEqualTo(Intent.ACTION_OPEN_DOCUMENT)
        assertThat(intent.getStringArrayExtra(Intent.EXTRA_MIME_TYPES))
            .asList()
            .containsExactly("application/json", "text/plain")
    }

    @Test
    fun the_permission_entry_shows_the_status_and_opens_the_system_settings() {
        notifier.enabled = false
        runBlocking { container.preferences.update { it.copy(notificationsRequested = true) } }
        openSettings()
        compose.awaitText(text(R.string.notification_status_off))

        tap(R.string.open_settings)

        assertThat(shadowOf(compose.activity).nextStartedActivity.action)
            .isEqualTo(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
    }

    @Test
    fun the_notifications_section_shows_the_public_text_next_to_the_lock_screen_note() {
        openSettings()

        compose.onNodeWithText(text(R.string.notification_lock_note)).assertExists()
        compose.onNodeWithText(text(R.string.notification_public)).assertExists()
    }

    @Test
    fun a_permission_that_was_never_requested_is_not_set() {
        notifier.enabled = false
        openSettings()

        compose.awaitText(text(R.string.notification_status_unset))
        compose.onNodeWithText(text(R.string.notification_status_off)).assertDoesNotExist()
    }

    @Test
    @Config(sdk = [SDK_WITHOUT_THE_PERMISSION])
    fun where_there_is_no_permission_to_request_notifications_are_just_off() {
        notifier.enabled = false
        openSettings()

        compose.awaitText(text(R.string.notification_status_off))
    }

    @Test
    fun declining_the_rationale_leaves_the_permission_not_set() {
        notifier.enabled = false
        saveFirstReminder()

        tap(R.string.not_now, scroll = false)
        compose.awaitText(text(R.string.label_saved))
        compose.runOnUiThread { compose.activity.onBackPressedDispatcher.onBackPressed() }
        tab(R.string.nav_settings).performClick()

        compose.awaitText(text(R.string.notification_status_unset))
    }

    @Test
    fun a_request_the_user_refused_is_off_and_no_longer_not_set() {
        notifier.enabled = false
        saveFirstReminder()

        tap(R.string.continue_action, scroll = false)
        compose.waitUntil { shadowOf(compose.activity).lastRequestedPermission != null }
        val request = shadowOf(compose.activity).lastRequestedPermission
        compose.runOnUiThread {
            compose.activity.activityResultRegistry.dispatchResult(request.requestCode, false)
        }
        compose.awaitText(text(R.string.label_saved))
        compose.runOnUiThread { compose.activity.onBackPressedDispatcher.onBackPressed() }
        tab(R.string.nav_settings).performClick()

        compose.awaitText(text(R.string.notification_status_off))
    }

    @Test
    fun the_backup_entry_says_there_is_none_and_then_when_the_last_one_was_made() {
        openSettings()
        compose.awaitText(text(R.string.backup_empty))

        runBlocking { container.preferences.update { it.copy(lastBackupAt = Instant.parse("2026-11-14T18:05:00Z")) } }

        val pattern = DateTimeFormatter.ofPattern("d MMM yyyy, HH:mm")
        val whenText = pattern.format(LocalDateTime.parse("2026-11-14T18:05"))
        compose.awaitText(context.getString(R.string.last_backup, whenText))
        compose.onNodeWithText(text(R.string.backup_empty)).assertDoesNotExist()
    }

    private fun saveFirstReminder() {
        compose.setContent { RiffsApp(container) }
        compose.awaitText(text(R.string.save_first))
        compose.onNodeWithText(text(R.string.save_first)).performClick()
        compose.awaitText(text(R.string.field_link))
        compose.onNodeWithText(text(R.string.field_link)).performTextInput("https://open.spotify.com/track/1")
        compose.onNodeWithText(text(R.string.save)).performClick()
        compose.awaitText(text(R.string.notification_rationale_title))
    }

    @Test
    fun about_shows_the_installed_version_and_back_returns_to_settings() {
        val version = context.packageManager.getPackageInfo(context.packageName, 0).versionName
        openSettings()

        tap(R.string.label_about)
        compose.awaitText(text(R.string.about_title))
        compose.onNodeWithText("${text(R.string.label_version)} $version").assertExists()
        listOf(R.string.about_1, R.string.about_2, R.string.about_3).forEach {
            compose.onNodeWithText(text(it)).assertExists()
        }
        tap(R.string.action_back)

        compose.awaitText(text(R.string.data_local))
    }
}

private const val FLOW_TEST_SDK = 35
private const val SDK_WITHOUT_THE_PERMISSION = 32
