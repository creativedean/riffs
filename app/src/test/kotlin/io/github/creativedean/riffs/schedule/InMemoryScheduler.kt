// SPDX-License-Identifier: AGPL-3.0-or-later

package io.github.creativedean.riffs.schedule

import java.time.LocalDateTime

/** The fake behind the [Scheduler] seam: an in-memory registry, one entry per item. */
internal class InMemoryScheduler : Scheduler {
    val alarms = linkedMapOf<String, LocalDateTime>()

    /** When set, the next [schedule] throws it, as the platform would on a refused alarm. */
    var failure: ScheduleFailure? = null

    /** Items whose [schedule] is refused while the others go through. */
    val refusedItems = mutableSetOf<String>()

    override fun schedule(
        itemId: String,
        occurrenceLocal: LocalDateTime,
    ) {
        failure?.let { throw it }
        if (itemId in refusedItems) throw ScheduleFailure(IllegalStateException("refused"))
        alarms[itemId] = occurrenceLocal
    }

    override fun cancel(itemId: String) {
        alarms.remove(itemId)
    }
}
