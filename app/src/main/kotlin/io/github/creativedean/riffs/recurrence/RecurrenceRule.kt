// SPDX-License-Identifier: AGPL-3.0-or-later

package io.github.creativedean.riffs.recurrence

import java.time.LocalDate
import java.time.LocalTime

/** The repeat cadence of a rule. Monthly and custom intervals are P1 and do not exist yet. */
internal enum class Frequency { DAILY, WEEKLY }

/**
 * A recurrence rule as the calculation sees it (docs/data-model.md §2): the cadence, the interval and the
 * anchor, which is the first occurrence. The anchor date fixes the weekday of a weekly rule, and the anchor
 * time is wall-clock time, never an instant.
 */
internal data class RecurrenceRule(
    val frequency: Frequency,
    val interval: Int,
    val anchorLocalDate: LocalDate,
    val anchorLocalTime: LocalTime,
)
