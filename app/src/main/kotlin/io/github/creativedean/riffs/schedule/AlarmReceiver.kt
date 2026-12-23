// SPDX-License-Identifier: AGPL-3.0-or-later

package io.github.creativedean.riffs.schedule

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import io.github.creativedean.riffs.RiffsApplication
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/**
 * Receives the alarm set by [AndroidAlarmScheduler]. It is not exported: only the `PendingIntent`
 * the application handed to the system reaches it, and the extras are still checked ([AlarmRequest]).
 * The work is `suspend`, so [deliver] moves it to the IO dispatcher while the broadcast stays open.
 */
internal class AlarmReceiver : BroadcastReceiver() {
    override fun onReceive(
        context: Context,
        intent: Intent,
    ) {
        val request = AlarmRequest.from(intent) ?: return
        val alarms = (context.applicationContext as RiffsApplication).container.alarms
        val result = goAsync()
        scope.launch { alarms.deliver(request, result::finish) }
    }

    private companion object {
        val scope = CoroutineScope(SupervisorJob())
    }
}
