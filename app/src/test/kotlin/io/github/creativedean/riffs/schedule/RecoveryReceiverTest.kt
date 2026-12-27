// SPDX-License-Identifier: AGPL-3.0-or-later

package io.github.creativedean.riffs.schedule

import android.app.AlarmManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Looper
import androidx.test.core.app.ApplicationProvider
import com.google.common.truth.Truth.assertThat
import io.github.creativedean.riffs.RiffsApplication
import kotlinx.coroutines.runBlocking
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import java.time.LocalDateTime
import java.time.ZoneId

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [RECEIVER_TEST_SDK])
class RecoveryReceiverTest {
    private val context: Context = ApplicationProvider.getApplicationContext()
    private val alarmManager = shadowOf(context.getSystemService(AlarmManager::class.java))

    @Test
    fun the_manifest_delivers_every_recovery_event_to_a_receiver_that_is_not_exported() {
        ACTIONS.forEach { action ->
            val receivers =
                context.packageManager.queryBroadcastReceivers(Intent(action).setPackage(context.packageName), 0)

            assertThat(receivers.map { it.activityInfo.name }).containsExactly(RecoveryReceiver::class.java.name)
        }
        val info = context.packageManager.getReceiverInfo(ComponentName(context, RecoveryReceiver::class.java), 0)
        assertThat(info.exported).isFalse()
        val permissions =
            context.packageManager
                .getPackageInfo(context.packageName, PackageManager.GET_PERMISSIONS)
                .requestedPermissions
        assertThat(permissions).asList().contains("android.permission.RECEIVE_BOOT_COMPLETED")
    }

    @Test
    fun a_reboot_gives_the_stored_reminder_its_alarm() {
        val container = (context as RiffsApplication).container
        runBlocking {
            container.reminders.createWithItem(
                "https://open.spotify.com/track/1",
                LocalDateTime.parse("2099-01-01T09:00"),
                ZoneId.systemDefault(),
            )
        }

        context.sendBroadcast(Intent(Intent.ACTION_BOOT_COMPLETED).setPackage(context.packageName))

        val deadline = System.nanoTime() + TIMEOUT_NANOS
        while (alarmManager.scheduledAlarms.isEmpty() && System.nanoTime() < deadline) {
            shadowOf(Looper.getMainLooper()).idle()
            Thread.yield()
        }
        assertThat(alarmManager.scheduledAlarms).hasSize(1)
        container.database.close()
    }

    private companion object {
        val ACTIONS =
            listOf(
                Intent.ACTION_BOOT_COMPLETED,
                Intent.ACTION_MY_PACKAGE_REPLACED,
                Intent.ACTION_TIME_CHANGED,
                Intent.ACTION_TIMEZONE_CHANGED,
            )
        const val TIMEOUT_NANOS = 5_000_000_000L
    }
}

private const val RECEIVER_TEST_SDK = 35
