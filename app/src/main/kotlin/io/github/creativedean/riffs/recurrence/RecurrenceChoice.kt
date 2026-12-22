// SPDX-License-Identifier: AGPL-3.0-or-later

package io.github.creativedean.riffs.recurrence

import java.time.LocalDate
import java.time.LocalTime

/** What the user can pick in the MVP (SCR-004). Monthly and custom intervals are P1 and are not listed. */
internal enum class RecurrenceChoice {
    None,
    Daily,
    Weekly,
    ;

    /** The rule anchored on the first occurrence, or null for "Do not repeat". */
    fun toRule(
        anchorLocalDate: LocalDate,
        anchorLocalTime: LocalTime,
    ): RecurrenceRule? =
        when (this) {
            None -> null
            Daily -> RecurrenceRule(Frequency.Daily, 1, anchorLocalDate, anchorLocalTime)
            Weekly -> RecurrenceRule(Frequency.Weekly, 1, anchorLocalDate, anchorLocalTime)
        }

    companion object {
        fun of(rule: RecurrenceRule?): RecurrenceChoice =
            when (rule?.frequency) {
                null -> None
                Frequency.Daily -> Daily
                Frequency.Weekly -> Weekly
            }
    }
}
