// SPDX-License-Identifier: AGPL-3.0-or-later

package io.github.creativedean.riffs.schedule

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import io.github.creativedean.riffs.RiffsApplication
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import java.time.DateTimeException
import java.time.LocalDateTime

/**
 * Receives the alarm set by [AndroidAlarmScheduler]. It is not exported: only the `PendingIntent`
 * the application handed to the system reaches it, and the extras are still checked like any other
 * input. The work is `suspend`, so [Alarms.fire] moves it to the IO dispatcher while the broadcast stays open.
 */
internal class AlarmReceiver : BroadcastReceiver() {
    override fun onReceive(
        context: Context,
        intent: Intent,
    ) {
        val itemId = intent.getStringExtra(EXTRA_ITEM_ID)?.takeIf { it.isNotBlank() } ?: return
        val occurrence = intent.getStringExtra(EXTRA_OCCURRENCE)?.let(::parseOccurrence) ?: return
        val alarms = (context.applicationContext as RiffsApplication).container.alarms
        val result = goAsync()
        scope.launch {
            try {
                alarms.fire(itemId, occurrence)
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                // The next alarm was settled before the post; a failure here must not crash the process.
            } finally {
                result.finish()
            }
        }
    }

    private fun parseOccurrence(raw: String): LocalDateTime? =
        try {
            LocalDateTime.parse(raw)
        } catch (_: DateTimeException) {
            null
        }

    private companion object {
        val scope = CoroutineScope(SupervisorJob())
    }
}
