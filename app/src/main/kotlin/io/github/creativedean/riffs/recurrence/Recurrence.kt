// SPDX-License-Identifier: AGPL-3.0-or-later

package io.github.creativedean.riffs.recurrence

import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.temporal.ChronoUnit

/**
 * Date arithmetic for daily and weekly rules (PRD FR-SCH-003 and FR-SCH-004). It reads no storage and no
 * clock: every answer comes from the rule, the reference moment and the zone it is given.
 */
internal class Recurrence {
    /** The MVP allows only an interval of one; the field exists so P1 can open it without a migration. */
    fun isValid(rule: RecurrenceRule): Boolean = rule.interval == MVP_INTERVAL

    /**
     * The first occurrence strictly after [after], in local wall-clock time, or a failure carrying
     * [InvalidRecurrenceRule] when [isValid] rejects the rule (an interval of zero or less would never end).
     * The date is counted from the anchor, never from a previous result, so an hour moved by a spring gap
     * cannot drift the following days. A non-existent hour in [zone] moves to the first valid time after the
     * gap; an ambiguous one is a single local time, so autumn yields one occurrence.
     */
    fun next(
        rule: RecurrenceRule,
        after: LocalDateTime,
        zone: ZoneId,
    ): Result<LocalDateTime> {
        if (!isValid(rule)) return Result.failure(InvalidRecurrenceRule(rule))
        val stepDays = rule.interval.toLong() * if (rule.frequency == Frequency.WEEKLY) DAYS_PER_WEEK else 1L
        val elapsed = ChronoUnit.DAYS.between(rule.anchorLocalDate, after.toLocalDate())
        // One step back covers a gap that moved today's occurrence to a later hour than `after`.
        var step = maxOf(0L, Math.floorDiv(elapsed, stepDays) - 1)
        while (true) {
            val candidate = occurrence(rule, rule.anchorLocalDate.plusDays(step * stepDays), zone)
            if (candidate.isAfter(after)) return Result.success(candidate)
            step++
        }
    }

    private fun occurrence(
        rule: RecurrenceRule,
        date: LocalDate,
        zone: ZoneId,
    ): LocalDateTime {
        val local = LocalDateTime.of(date, rule.anchorLocalTime)
        val transition = zone.rules.getTransition(local)
        return if (transition != null && transition.isGap) transition.dateTimeAfter else local
    }

    private companion object {
        const val MVP_INTERVAL = 1
        const val DAYS_PER_WEEK = 7L
    }
}
