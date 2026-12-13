// SPDX-License-Identifier: AGPL-3.0-or-later

package io.github.creativedean.riffs.ui.create

import android.database.SQLException
import io.github.creativedean.riffs.capture.Capture
import io.github.creativedean.riffs.capture.CaptureResult
import io.github.creativedean.riffs.capture.UrlError
import io.github.creativedean.riffs.reminders.FirstReminderSchedule
import io.github.creativedean.riffs.reminders.Reminders
import io.github.creativedean.riffs.reminders.ScheduleError
import io.github.creativedean.riffs.reminders.ScheduleResult
import java.time.Clock
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime

internal sealed interface CreateReminderResult {
    /** The item and its one-off reminder are stored; the screen opens the detail of [itemId]. */
    data class Created(
        val itemId: String,
        val navigationWarning: Boolean,
    ) : CreateReminderResult

    /** Nothing is stored; the screen shows [host] and asks again with `allowUnknownDomain = true`. */
    data class NeedsDomainConfirmation(
        val url: String,
        val host: String,
    ) : CreateReminderResult

    /** Nothing is stored; the form keeps what was typed and shows the errors that are not null. */
    data class Rejected(
        val link: UrlError?,
        val schedule: ScheduleError?,
    ) : CreateReminderResult

    /** The write failed; nothing is kept and the form keeps what was typed. */
    data object StorageFailed : CreateReminderResult
}

/**
 * The save action of the create screen: validates the link and the date, asks for the unknown-host
 * confirmation only once the rest is valid, then stores the item and its one-off reminder.
 */
internal class CreateReminder(
    private val capture: Capture,
    private val schedule: FirstReminderSchedule,
    private val reminders: Reminders,
    private val clock: Clock,
) {
    suspend fun create(
        rawLink: String,
        date: LocalDate?,
        time: LocalTime?,
        allowUnknownDomain: Boolean = false,
    ): CreateReminderResult {
        val captured = if (rawLink.isBlank()) null else capture.validate(rawLink, allowUnknownDomain)
        return when (val scheduled = schedule.validate(date, time)) {
            is ScheduleResult.Rejected -> {
                CreateReminderResult.Rejected(linkError(captured), scheduled.error)
            }

            is ScheduleResult.Valid -> {
                when (captured) {
                    null -> {
                        CreateReminderResult.Rejected(UrlError.LinkRequired, schedule = null)
                    }

                    is CaptureResult.Rejected -> {
                        CreateReminderResult.Rejected(captured.error, schedule = null)
                    }

                    is CaptureResult.NeedsDomainConfirmation -> {
                        CreateReminderResult.NeedsDomainConfirmation(captured.url, captured.host)
                    }

                    is CaptureResult.Accepted -> {
                        store(captured, scheduled.local)
                    }
                }
            }
        }
    }

    /** True when [rawLink] is a home, feed, search or results page: a non-blocking notice, never an error. */
    fun hasNavigationWarning(rawLink: String): Boolean =
        (capture.validate(rawLink, allowUnknownDomain = true) as? CaptureResult.Accepted)?.navigationWarning == true

    private fun linkError(captured: CaptureResult?): UrlError? =
        when (captured) {
            null -> UrlError.LinkRequired
            is CaptureResult.Rejected -> captured.error
            is CaptureResult.Accepted, is CaptureResult.NeedsDomainConfirmation -> null
        }

    private suspend fun store(
        accepted: CaptureResult.Accepted,
        first: LocalDateTime,
    ): CreateReminderResult =
        try {
            val itemId = reminders.createWithItem(accepted.url, first, clock.zone)
            CreateReminderResult.Created(itemId, accepted.navigationWarning)
        } catch (_: SQLException) {
            CreateReminderResult.StorageFailed
        }
}
