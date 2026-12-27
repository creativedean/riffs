// SPDX-License-Identifier: AGPL-3.0-or-later

package io.github.creativedean.riffs.schedule

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.test.core.app.ApplicationProvider
import com.google.common.truth.Truth.assertThat
import io.github.creativedean.riffs.TimeZoneSource
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.Implementation
import org.robolectric.annotation.Implements
import java.time.LocalDateTime
import java.time.ZoneId

/** An `AlarmManager` that refuses every alarm, as the platform does when the caller may not set one. */
@Implements(AlarmManager::class)
class RefusingAlarmManager {
    @Suppress("UNUSED_PARAMETER")
    @Implementation
    fun setAndAllowWhileIdle(
        type: Int,
        triggerAtMillis: Long,
        operation: PendingIntent,
    ): Unit = throw SecurityException("refused")
}

/** An `AlarmManager` at its limit of concurrent alarms per application. */
@Implements(AlarmManager::class)
class FullAlarmManager {
    @Suppress("UNUSED_PARAMETER")
    @Implementation
    fun setAndAllowWhileIdle(
        type: Int,
        triggerAtMillis: Long,
        operation: PendingIntent,
    ): Unit = error("maximum limit of concurrent alarms")
}

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [REFUSAL_TEST_SDK], shadows = [FullAlarmManager::class])
class AndroidAlarmSchedulerLimitTest {
    @Test
    fun an_alarm_over_the_platform_limit_is_reported_as_a_schedule_failure() {
        val scheduler =
            AndroidAlarmScheduler(ApplicationProvider.getApplicationContext()) { ZoneId.of("Europe/Lisbon") }

        val outcome = runCatching { scheduler.schedule("item-1", LocalDateTime.parse("2026-11-20T18:30")) }

        assertThat(outcome.exceptionOrNull()).isInstanceOf(ScheduleFailure::class.java)
    }
}

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [REFUSAL_TEST_SDK], shadows = [RefusingAlarmManager::class])
class AndroidAlarmSchedulerRefusalTest {
    private val context: Context = ApplicationProvider.getApplicationContext()
    private val scheduler = AndroidAlarmScheduler(context, TimeZoneSource { ZoneId.of("Europe/Lisbon") })

    @Test
    fun a_refused_alarm_is_reported_as_a_schedule_failure() {
        val outcome = runCatching { scheduler.schedule(ITEM, LocalDateTime.parse("2026-11-20T18:30")) }

        assertThat(outcome.exceptionOrNull()).isInstanceOf(ScheduleFailure::class.java)
    }

    @Test
    fun a_refused_alarm_leaves_no_pending_intent_carrying_the_new_occurrence() {
        assertThat(runCatching { scheduler.schedule(ITEM, LocalDateTime.parse("2026-11-20T18:30")) }.isFailure).isTrue()

        val left =
            PendingIntent.getBroadcast(
                context,
                0,
                Intent(context, AlarmReceiver::class.java).setData(android.net.Uri.parse("riffs://alarm/$ITEM")),
                PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE,
            )
        assertThat(left).isNull()
    }

    private companion object {
        const val ITEM = "item-1"
    }
}

private const val REFUSAL_TEST_SDK = 35
