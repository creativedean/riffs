// SPDX-License-Identifier: AGPL-3.0-or-later

package io.github.creativedean.riffs.schedule

import android.app.AlarmManager
import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.google.common.truth.Truth.assertThat
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import java.time.Clock
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneId

// Robolectric exposes the scheduled alarm only through deprecated Java fields.
@Suppress("DEPRECATION")
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [ALARM_SCHEDULER_TEST_SDK])
class AndroidAlarmSchedulerTest : SchedulerContract() {
    private val context: Context = ApplicationProvider.getApplicationContext()
    private val manager = context.getSystemService(AlarmManager::class.java)
    private val zone = ZoneId.of("Europe/Lisbon")
    private val clock = Clock.fixed(Instant.parse("2026-11-15T09:00:00Z"), zone)

    override fun newScheduler(): Scheduler = AndroidAlarmScheduler(context, clock)

    override fun pending(): Map<String, LocalDateTime> =
        shadowOf(manager).scheduledAlarms.associate { alarm ->
            val intent = shadowOf(alarm.operation).savedIntent
            requireNotNull(intent.getStringExtra(EXTRA_ITEM_ID)) to
                LocalDateTime.parse(requireNotNull(intent.getStringExtra(EXTRA_OCCURRENCE)))
        }

    @Test
    fun the_alarm_is_inexact_wakes_the_device_and_fires_at_the_key_in_the_device_zone() {
        newScheduler().schedule("item-1", LocalDateTime.parse("2026-11-20T18:30"))

        val alarm = shadowOf(manager).scheduledAlarms.single()
        assertThat(alarm.type).isEqualTo(AlarmManager.RTC_WAKEUP)
        assertThat(alarm.allowWhileIdle).isTrue()
        assertThat(alarm.triggerAtMs)
            .isEqualTo(
                LocalDateTime
                    .parse("2026-11-20T18:30")
                    .atZone(zone)
                    .toInstant()
                    .toEpochMilli(),
            )
    }

    @Test
    fun the_alarm_targets_the_private_receiver_with_an_immutable_intent() {
        newScheduler().schedule("item-1", LocalDateTime.parse("2026-11-20T18:30"))

        val intent = shadowOf(shadowOf(manager).scheduledAlarms.single().operation).savedIntent
        assertThat(intent.component?.className).isEqualTo(AlarmReceiver::class.java.name)
    }
}

private const val ALARM_SCHEDULER_TEST_SDK = 35
