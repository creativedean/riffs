// SPDX-License-Identifier: AGPL-3.0-or-later

package io.github.creativedean.riffs.schedule

/**
 * Narrow scheduling seam used by the backup import. It rebuilds every alarm from the restored
 * data; the full `Scheduler` adapter arrives with the scheduling milestone (docs/ARCHITECTURE.md).
 */
internal fun interface ScheduleRebuilder {
    suspend fun rescheduleAll()
}
