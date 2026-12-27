// SPDX-License-Identifier: AGPL-3.0-or-later

package io.github.creativedean.riffs

import android.app.AlarmManager
import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.lifecycle.Lifecycle
import androidx.test.core.app.ApplicationProvider
import com.google.common.truth.Truth.assertThat
import kotlinx.coroutines.runBlocking
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import java.time.LocalDateTime
import java.time.ZoneId

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [MAIN_TEST_SDK])
internal class MainActivityTest {
    @get:Rule
    val compose = createAndroidComposeRule<MainActivity>()

    @Test
    fun coming_back_after_the_notification_permission_changed_rebuilds_the_alarms() {
        val container = (compose.activity.application as RiffsApplication).container
        runBlocking {
            container.reminders.createWithItem(
                "https://open.spotify.com/track/1",
                LocalDateTime.parse("2099-01-01T09:00"),
                ZoneId.systemDefault(),
            )
        }
        val alarms = shadowOf(compose.activity.getSystemService(AlarmManager::class.java))

        shadowOf(compose.activity.getSystemService(NotificationManager::class.java)).setNotificationsEnabled(false)

        compose.activityRule.scenario.moveToState(Lifecycle.State.CREATED)
        compose.activityRule.scenario.moveToState(Lifecycle.State.RESUMED)

        compose.waitUntil { alarms.scheduledAlarms.size == 1 }
    }

    private fun text(id: Int): String = compose.activity.getString(id)

    @Test
    fun the_launcher_starts_the_main_activity() {
        val context: Context = ApplicationProvider.getApplicationContext()
        val launcher =
            Intent(Intent.ACTION_MAIN)
                .addCategory(Intent.CATEGORY_LAUNCHER)
                .setPackage(context.packageName)

        val resolved = context.packageManager.resolveActivity(launcher, 0)

        assertThat(resolved?.activityInfo?.name).isEqualTo(MainActivity::class.java.name)
    }

    @Test
    fun a_first_launch_shows_the_empty_list_and_can_open_and_leave_the_create_form() {
        compose.awaitText(text(R.string.empty_title))

        compose.onNodeWithText(text(R.string.save_first)).performClick()
        compose.awaitText(text(R.string.field_link))

        compose.onNodeWithText(text(R.string.cancel)).performClick()
        compose.awaitText(text(R.string.empty_title))
    }
}

private const val MAIN_TEST_SDK = 35
