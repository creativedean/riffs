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

    private fun tap(id: Int) = compose.onNodeWithText(text(id)).performScrollTo().performClick()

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
        openSettings()
        compose.onNodeWithText(text(R.string.notification_status_off)).assertExists()

        tap(R.string.open_settings)

        assertThat(shadowOf(compose.activity).nextStartedActivity.action)
            .isEqualTo(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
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
