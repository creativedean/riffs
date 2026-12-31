// SPDX-License-Identifier: AGPL-3.0-or-later

package io.github.creativedean.riffs.capture

import io.github.creativedean.riffs.items.ItemDetails
import io.github.creativedean.riffs.recurrence.RecurrenceChoice
import io.github.creativedean.riffs.reminders.FirstReminderSchedule
import io.github.creativedean.riffs.reminders.ScheduleError
import io.github.creativedean.riffs.reminders.ScheduleResult
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime

/** The outcome of checking the link, date and time of the create and edit forms; nothing is stored. */
internal sealed interface FormCheck {
    data class Valid(
        val link: CaptureResult.Accepted,
        val local: LocalDateTime,
    ) : FormCheck

    data class NeedsDomainConfirmation(
        val url: String,
        val host: String,
    ) : FormCheck

    data class Rejected(
        val link: UrlError?,
        val schedule: ScheduleError?,
    ) : FormCheck
}

/** What the user decided besides the link and the date: repeat, warnings accepted and optional fields. */
internal data class FormChoices(
    val repeat: RecurrenceChoice = RecurrenceChoice.NONE,
    val unknownDomain: Boolean = false,
    val duplicate: Boolean = false,
    val details: ItemDetails = ItemDetails(),
)

/** What the user typed in the create and edit forms. */
internal data class FormInput(
    val rawLink: String,
    val date: LocalDate?,
    val time: LocalTime?,
    val allowUnknownDomain: Boolean,
)

/**
 * Validates the link and the schedule the way both forms do: the link errors and the schedule errors
 * are reported together, and the unknown-host confirmation is asked only once the rest is valid.
 * [unchanged] is the schedule already stored: keeping it is always valid, so an overdue reminder can
 * still have its link edited, while any other past moment is refused.
 */
internal fun checkForm(
    capture: Capture,
    schedule: FirstReminderSchedule,
    input: FormInput,
    unchanged: LocalDateTime? = null,
): FormCheck {
    val (rawLink, date, time, allowUnknownDomain) = input
    val captured = if (rawLink.isBlank()) null else capture.validate(rawLink, allowUnknownDomain)
    val kept = unchanged?.takeIf { date != null && time != null && LocalDateTime.of(date, time) == it }
    val scheduled = if (kept != null) ScheduleResult.Valid(kept) else schedule.validate(date, time)
    return when (scheduled) {
        is ScheduleResult.Rejected -> {
            FormCheck.Rejected(linkError(captured), scheduled.error)
        }

        is ScheduleResult.Valid -> {
            when (captured) {
                null -> {
                    FormCheck.Rejected(UrlError.LinkRequired, schedule = null)
                }

                is CaptureResult.Rejected -> {
                    FormCheck.Rejected(captured.error, schedule = null)
                }

                is CaptureResult.NeedsDomainConfirmation -> {
                    FormCheck.NeedsDomainConfirmation(captured.url, captured.host)
                }

                is CaptureResult.Accepted -> {
                    FormCheck.Valid(captured, scheduled.local)
                }
            }
        }
    }
}

private fun linkError(captured: CaptureResult?): UrlError? =
    when (captured) {
        null -> UrlError.LinkRequired
        is CaptureResult.Rejected -> captured.error
        is CaptureResult.Accepted, is CaptureResult.NeedsDomainConfirmation -> null
    }
