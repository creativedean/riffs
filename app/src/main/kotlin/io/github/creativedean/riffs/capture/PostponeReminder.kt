// SPDX-License-Identifier: AGPL-3.0-or-later

package io.github.creativedean.riffs.capture

import io.github.creativedean.riffs.database.StorageFailure
import io.github.creativedean.riffs.reminders.FirstReminderSchedule
import io.github.creativedean.riffs.reminders.Reminders
import io.github.creativedean.riffs.reminders.ScheduleError
import io.github.creativedean.riffs.reminders.ScheduleResult
import io.github.creativedean.riffs.schedule.AlarmSync
import io.github.creativedean.riffs.schedule.SyncResult
import java.time.Clock
import java.time.LocalDate
import java.time.LocalTime

internal sealed interface PostponeResult {
    /** The effective occurrence moved; [scheduleFailed] when the platform refused the new alarm. */
    data class Postponed(
        val scheduleFailed: Boolean = false,
    ) : PostponeResult

    /** The date is missing or already past (`past_date`); nothing is stored. */
    data class Rejected(
        val error: ScheduleError,
    ) : PostponeResult

    /** The item was deleted meanwhile, or is completed; there is no occurrence to move. */
    data object NotFound : PostponeResult

    /** The write failed; the previous date is kept. */
    data object StorageFailed : PostponeResult
}

/** The postpone action (SCR-006, FR-OCC-001): moves only the effective occurrence, never the rule. */
internal class PostponeReminder(
    private val schedule: FirstReminderSchedule,
    private val reminders: Reminders,
    private val clock: Clock,
    private val alarms: AlarmSync,
) {
    suspend fun postpone(
        itemId: String,
        date: LocalDate?,
        time: LocalTime?,
    ): PostponeResult =
        when (val checked = schedule.validate(date, time)) {
            is ScheduleResult.Rejected -> PostponeResult.Rejected(checked.error)
            is ScheduleResult.Valid -> store(itemId, checked)
        }

    private suspend fun store(
        itemId: String,
        valid: ScheduleResult.Valid,
    ): PostponeResult =
        try {
            if (reminders.postpone(itemId, valid.local, clock.zone)) {
                PostponeResult.Postponed(scheduleFailed = alarms.sync(itemId) == SyncResult.Failed)
            } else {
                PostponeResult.NotFound
            }
        } catch (_: StorageFailure) {
            PostponeResult.StorageFailed
        }
}
