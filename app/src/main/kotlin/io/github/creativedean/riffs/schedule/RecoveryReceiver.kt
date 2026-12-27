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

/**
 * Rebuilds the alarms after the system events that drop or misplace them (ADR 0006): a reboot, an
 * update of the application, and a change of the time or of the time zone. It is not exported; the
 * system still reaches it, and any other action is ignored.
 */
internal class RecoveryReceiver : BroadcastReceiver() {
    override fun onReceive(
        context: Context,
        intent: Intent,
    ) {
        if (intent.action !in ACTIONS) return
        val alarms = (context.applicationContext as RiffsApplication).container.alarms
        val result = goAsync()
        scope.launch { alarms.recover(result::finish) }
    }

    private companion object {
        val ACTIONS =
            setOf(
                Intent.ACTION_BOOT_COMPLETED,
                Intent.ACTION_MY_PACKAGE_REPLACED,
                Intent.ACTION_TIME_CHANGED,
                Intent.ACTION_TIMEZONE_CHANGED,
            )
        val scope = CoroutineScope(SupervisorJob())
    }
}

/**
 * Rebuilds every alarm where nobody waits for the outcome, and then calls [finish] whatever happened.
 * A refused item is remembered by [Alarms] for the detail to report; cancellation is never swallowed.
 */
internal suspend fun Alarms.recover(finish: () -> Unit = {}) {
    try {
        rescheduleAll()
    } catch (cancelled: CancellationException) {
        throw cancelled
    } catch (_: Exception) {
        // The next recovery event tries again.
    } finally {
        finish()
    }
}
