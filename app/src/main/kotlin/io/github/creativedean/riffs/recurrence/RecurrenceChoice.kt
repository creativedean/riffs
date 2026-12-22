// SPDX-License-Identifier: AGPL-3.0-or-later

package io.github.creativedean.riffs.recurrence

import java.time.LocalDate
import java.time.LocalTime

/** What the user can pick in the MVP (SCR-004). Monthly and custom intervals are P1 and are not listed. */
internal enum class RecurrenceChoice {
    NONE,
    DAILY,
    WEEKLY,
    ;

    /** The rule anchored on the first occurrence, or null for "Do not repeat". */
    fun toRule(
        anchorLocalDate: LocalDate,
        anchorLocalTime: LocalTime,
    ): RecurrenceRule? =
        when (this) {
            NONE -> null
            DAILY -> RecurrenceRule(Frequency.DAILY, 1, anchorLocalDate, anchorLocalTime)
            WEEKLY -> RecurrenceRule(Frequency.WEEKLY, 1, anchorLocalDate, anchorLocalTime)
        }

    companion object {
        fun of(rule: RecurrenceRule?): RecurrenceChoice =
            when (rule?.frequency) {
                null -> NONE
                Frequency.DAILY -> DAILY
                Frequency.WEEKLY -> WEEKLY
            }
    }
}
