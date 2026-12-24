// SPDX-License-Identifier: AGPL-3.0-or-later

package io.github.creativedean.riffs.schedule

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.net.Uri
import io.github.creativedean.riffs.TimeZoneSource
import java.time.LocalDateTime

internal const val EXTRA_ITEM_ID = "io.github.creativedean.riffs.extra.ITEM_ID"
internal const val EXTRA_OCCURRENCE = "io.github.creativedean.riffs.extra.OCCURRENCE"

/**
 * The `AlarmManager` adapter of [Scheduler] (ADR 0006): an inexact `setAndAllowWhileIdle` alarm on
 * `RTC_WAKEUP`, so no exact-alarm permission is needed and delivery is approximate.
 *
 * One item is one [PendingIntent]: the item id is the intent's data, so two items never share one
 * and the same item always resolves to the same one, which makes a second `schedule` replace the
 * first. The occurrence's local key travels in the extras, and the instant is derived here, in the
 * zone [zones] reports at the moment of scheduling (ADR 0007). A refused alarm leaves nothing behind
 * for the item, so the intent is never left carrying an occurrence the platform did not accept.
 */
internal class AndroidAlarmScheduler(
    private val context: Context,
    private val zones: TimeZoneSource,
) : Scheduler {
    private val alarmManager = context.getSystemService(AlarmManager::class.java)

    override fun schedule(
        itemId: String,
        occurrenceLocal: LocalDateTime,
    ) {
        val trigger = occurrenceLocal.atZone(zones.current()).toInstant().toEpochMilli()
        val operation =
            PendingIntent.getBroadcast(
                context,
                0,
                intentFor(
                    itemId,
                ).putExtra(EXTRA_ITEM_ID, itemId).putExtra(EXTRA_OCCURRENCE, occurrenceLocal.toString()),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
        try {
            alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, trigger, operation)
        } catch (refused: SecurityException) {
            fail(itemId, refused)
        } catch (overLimit: IllegalStateException) {
            fail(itemId, overLimit)
        }
    }

    private fun fail(
        itemId: String,
        cause: Exception,
    ): Nothing {
        cancel(itemId)
        throw ScheduleFailure(cause)
    }

    override fun cancel(itemId: String) {
        val existing =
            PendingIntent.getBroadcast(
                context,
                0,
                intentFor(itemId),
                PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE,
            ) ?: return
        alarmManager.cancel(existing)
        existing.cancel()
    }

    private fun intentFor(itemId: String) =
        Intent(
            context,
            AlarmReceiver::class.java,
        ).setData(
            Uri
                .Builder()
                .scheme("riffs")
                .authority("alarm")
                .appendPath(itemId)
                .build(),
        )
}
