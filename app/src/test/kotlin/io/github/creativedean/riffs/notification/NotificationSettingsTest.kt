// SPDX-License-Identifier: AGPL-3.0-or-later

package io.github.creativedean.riffs.notification

import android.app.Application
import android.provider.Settings
import androidx.test.core.app.ApplicationProvider
import com.google.common.truth.Truth.assertThat
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [SETTINGS_TEST_SDK])
class NotificationSettingsTest {
    private val application: Application = ApplicationProvider.getApplicationContext()

    @Test
    fun open_settings_goes_to_the_notification_settings_of_this_application_only() {
        openNotificationSettings(application)

        val started = requireNotNull(shadowOf(application).nextStartedActivity)
        assertThat(started.action).isEqualTo(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
        assertThat(started.getStringExtra(Settings.EXTRA_APP_PACKAGE)).isEqualTo(application.packageName)
    }
}

private const val SETTINGS_TEST_SDK = 35
