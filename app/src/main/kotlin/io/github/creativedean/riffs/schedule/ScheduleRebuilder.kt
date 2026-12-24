// SPDX-License-Identifier: AGPL-3.0-or-later

package io.github.creativedean.riffs.schedule

/**
 * Narrow scheduling seam used by the backup import: it rebuilds every alarm from the restored data
 * and throws when the platform refuses one (docs/ARCHITECTURE.md, `schedule`).
 */
internal fun interface ScheduleRebuilder {
    suspend fun rescheduleAll()
}
