// SPDX-License-Identifier: AGPL-3.0-or-later

package io.github.creativedean.riffs.schedule

import java.time.LocalDateTime

/** The platform refused or could not register an alarm; the reminder it was for is untouched. */
internal class ScheduleFailure(
    cause: Throwable,
) : Exception(cause)

/**
 * The seam over the platform alarm (docs/ARCHITECTURE.md, `schedule`). It keeps at most one alarm
 * per item and identifies it by the occurrence's local key, never by an instant, so a time-zone
 * change does not invalidate it. Delivery is approximate (ADR 0004, ADR 0006).
 */
internal interface Scheduler {
    /** Replaces the item's alarm with one for [occurrenceLocal]; throws [ScheduleFailure] if refused. */
    fun schedule(
        itemId: String,
        occurrenceLocal: LocalDateTime,
    )

    /** Removes the item's alarm, if any. */
    fun cancel(itemId: String)
}
