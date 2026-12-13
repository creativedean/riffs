// SPDX-License-Identifier: AGPL-3.0-or-later

package io.github.creativedean.riffs.reminders

import java.time.Clock
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime

/** A validation failure. The [code] is the stable key of the matching string in `ui-copy.md`. */
internal sealed class ScheduleError(
    val code: String,
) {
    data object DateRequired : ScheduleError("date_required")

    data object TimeInvalid : ScheduleError("time_invalid")

    data object PastDate : ScheduleError("past_date")
}

internal sealed interface ScheduleResult {
    data class Valid(
        val local: LocalDateTime,
    ) : ScheduleResult

    data class Rejected(
        val error: ScheduleError,
    ) : ScheduleResult
}

/**
 * Checks the date and time picked for a first reminder against the device clock and zone
 * (PRD FR-SCH-001): a past moment is refused, and today only counts while its time has not passed.
 */
internal class FirstReminderSchedule(
    private val clock: Clock,
) {
    /** A missing [date] is reported before a missing [time], the order of the fields on screen. */
    fun validate(
        date: LocalDate?,
        time: LocalTime?,
    ): ScheduleResult {
        val error =
            when {
                date == null -> ScheduleError.DateRequired
                time == null -> ScheduleError.TimeInvalid
                LocalDateTime.of(date, time).isBefore(now()) -> ScheduleError.PastDate
                else -> return ScheduleResult.Valid(LocalDateTime.of(date, time))
            }
        return ScheduleResult.Rejected(error)
    }

    /** Today at [defaultTime] when it has not passed, otherwise tomorrow (`ux-specification.md`, SCR-002). */
    fun initial(defaultTime: LocalTime): LocalDateTime {
        val now = now()
        val today = LocalDateTime.of(now.toLocalDate(), defaultTime)
        return if (today.isBefore(now)) today.plusDays(1) else today
    }

    private fun now(): LocalDateTime = LocalDateTime.now(clock)
}
