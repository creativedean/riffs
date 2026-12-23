// SPDX-License-Identifier: AGPL-3.0-or-later

package io.github.creativedean.riffs.schedule

import android.content.Intent
import kotlinx.coroutines.CancellationException
import java.time.DateTimeException
import java.time.LocalDateTime

/** What a fired alarm asks for: the item and the local key of the occurrence it was set for. */
internal data class AlarmRequest(
    val itemId: String,
    val occurrence: LocalDateTime,
) {
    companion object {
        /**
         * The request an alarm intent carries, or null when an extra is missing, blank or not a local
         * date-time. The receiver is not exported, but the extras are checked like any other input.
         */
        fun from(intent: Intent): AlarmRequest? {
            val itemId = intent.getStringExtra(EXTRA_ITEM_ID)?.takeIf { it.isNotBlank() }
            val occurrence = intent.getStringExtra(EXTRA_OCCURRENCE)?.let(::parseOccurrence)
            return if (itemId != null && occurrence != null) AlarmRequest(itemId, occurrence) else null
        }

        private fun parseOccurrence(raw: String): LocalDateTime? =
            try {
                LocalDateTime.parse(raw)
            } catch (_: DateTimeException) {
                null
            }
    }
}

/**
 * Runs the alarm for [request] and then calls [finish], whatever happened: the broadcast must always
 * be released. A failure to present must not crash the process (the next alarm was settled before the
 * post); cancellation is never swallowed.
 */
internal suspend fun Alarms.deliver(
    request: AlarmRequest,
    finish: () -> Unit,
) {
    try {
        fire(request.itemId, request.occurrence)
    } catch (cancelled: CancellationException) {
        throw cancelled
    } catch (_: Exception) {
        // Nothing to report to: the alarm has fired and the schedule was settled first.
    } finally {
        finish()
    }
}
