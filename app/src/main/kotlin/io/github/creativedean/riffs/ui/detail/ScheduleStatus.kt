// SPDX-License-Identifier: AGPL-3.0-or-later

package io.github.creativedean.riffs.ui.detail

import kotlinx.coroutines.flow.Flow

/** What the detail needs from the alarm schedule: whether it was refused, and a way to try again. */
internal interface ScheduleStatus {
    /** True while the last attempt to schedule [itemId] was refused. */
    fun failed(itemId: String): Flow<Boolean>

    /** Schedules [itemId] again; true when the alarm now matches the reminder. */
    suspend fun retry(itemId: String): Boolean
}

/** The three platform-facing seams the detail drives: opening the link, deleting, and the alarm. */
internal class DetailPorts(
    val opener: ContentOpener,
    val deleter: ReminderDeleter,
    val schedule: ScheduleStatus,
)
