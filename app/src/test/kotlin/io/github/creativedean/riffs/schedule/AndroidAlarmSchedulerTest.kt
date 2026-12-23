// SPDX-License-Identifier: AGPL-3.0-or-later

package io.github.creativedean.riffs.schedule

import android.app.AlarmManager
import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.google.common.truth.Truth.assertThat
import io.github.creativedean.riffs.TimeZoneSource
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowAlarmManager
import java.time.LocalDateTime
import java.time.ZoneId

// Robolectric exposes the scheduled alarm only through deprecated Java fields.
@Suppress("DEPRECATION")
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [ALARM_SCHEDULER_TEST_SDK])
class AndroidAlarmSchedulerTest : SchedulerContract() {
    private val context: Context = ApplicationProvider.getApplicationContext()
    private val manager = context.getSystemService(AlarmManager::class.java)
    private val lisbon = ZoneId.of("Europe/Lisbon")
    private var zone = lisbon
    private val zones = TimeZoneSource { zone }

    override fun newScheduler(): Scheduler = AndroidAlarmScheduler(context, zones)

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
                    .atZone(lisbon)
                    .toInstant()
                    .toEpochMilli(),
            )
    }

    @Test
    fun the_instant_follows_the_zone_the_device_is_in_when_the_alarm_is_scheduled() {
        val scheduler = newScheduler()
        scheduler.schedule("item-1", LocalDateTime.parse("2026-11-20T18:30"))
        zone = ZoneId.of("Asia/Tokyo")
        scheduler.schedule("item-2", LocalDateTime.parse("2026-11-20T18:30"))

        val triggers = shadowOf(manager).scheduledAlarms.associate { alarmItem(it) to it.triggerAtMs }
        assertThat(triggers["item-1"]).isEqualTo(instantAt("2026-11-20T18:30", lisbon))
        assertThat(triggers["item-2"]).isEqualTo(instantAt("2026-11-20T18:30", ZoneId.of("Asia/Tokyo")))
    }

    private fun alarmItem(alarm: ShadowAlarmManager.ScheduledAlarm): String =
        requireNotNull(shadowOf(alarm.operation).savedIntent.getStringExtra(EXTRA_ITEM_ID))

    private fun instantAt(
        local: String,
        zone: ZoneId,
    ) = LocalDateTime
        .parse(local)
        .atZone(zone)
        .toInstant()
        .toEpochMilli()
}

private const val ALARM_SCHEDULER_TEST_SDK = 35
