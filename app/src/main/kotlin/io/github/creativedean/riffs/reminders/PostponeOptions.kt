// SPDX-License-Identifier: AGPL-3.0-or-later

package io.github.creativedean.riffs.reminders

import java.time.LocalDateTime
import java.time.LocalTime
import java.time.temporal.ChronoUnit

/** The quick choices SCR-006 offers; [laterToday] is null when it would not fall on today. */
internal data class PostponeOptions(
    val laterToday: LocalDateTime?,
    val tomorrow: LocalDateTime,
    val inSevenDays: LocalDateTime,
)

private const val LATER_TODAY_HOURS = 3L
private const val WEEK_DAYS = 7L

/**
 * Later today is [LATER_TODAY_HOURS] ahead, rounded up to the next full hour, and only offered while
 * it stays today; tomorrow and in seven days use [defaultTime] (`ux-specification.md`, SCR-006).
 */
internal fun postponeOptions(
    now: LocalDateTime,
    defaultTime: LocalTime,
): PostponeOptions {
    val ahead = now.plusHours(LATER_TODAY_HOURS)
    val hour = ahead.truncatedTo(ChronoUnit.HOURS)
    val later = if (ahead == hour) ahead else hour.plusHours(1)
    val today = now.toLocalDate()
    return PostponeOptions(
        laterToday = later.takeIf { it.toLocalDate() == today },
        tomorrow = LocalDateTime.of(today.plusDays(1), defaultTime),
        inSevenDays = LocalDateTime.of(today.plusDays(WEEK_DAYS), defaultTime),
    )
}
