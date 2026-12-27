// SPDX-License-Identifier: AGPL-3.0-or-later

package io.github.creativedean.riffs.capture

import io.github.creativedean.riffs.database.StorageFailure
import io.github.creativedean.riffs.recurrence.RecurrenceChoice
import io.github.creativedean.riffs.reminders.FirstReminderSchedule
import io.github.creativedean.riffs.reminders.Reminders
import io.github.creativedean.riffs.reminders.ScheduleError
import io.github.creativedean.riffs.schedule.AlarmSync
import io.github.creativedean.riffs.schedule.SyncResult
import java.time.Clock
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime

internal sealed interface CreateReminderResult {
    /** The item and its reminder are stored; the screen opens the detail of [itemId]. */
    data class Created(
        val itemId: String,
        val navigationWarning: Boolean,
        /** The platform refused the alarm: the reminder is kept, but no notification is scheduled. */
        val scheduleFailed: Boolean = false,
        /** The list was empty before: the moment to explain notifications and ask for them (D-020). */
        val firstReminder: Boolean = false,
    ) : CreateReminderResult

    /** Nothing is stored; the screen shows [host] and asks again with `allowUnknownDomain = true`. */
    data class NeedsDomainConfirmation(
        val url: String,
        val host: String,
    ) : CreateReminderResult

    /** Nothing is stored; the screen warns that [existingItemId] has an equivalent link and lets the user go on. */
    data class DuplicateFound(
        val existingItemId: String,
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
 * confirmation only once the rest is valid, then stores the item, its reminder and the repeat rule.
 */
internal class CreateReminder(
    private val capture: Capture,
    private val schedule: FirstReminderSchedule,
    private val reminders: Reminders,
    private val clock: Clock,
    private val alarms: AlarmSync,
) {
    private val duplicates = Duplicates(capture, reminders)

    suspend fun create(
        rawLink: String,
        date: LocalDate?,
        time: LocalTime?,
        choices: FormChoices = FormChoices(),
    ): CreateReminderResult {
        // A duplicate is reported before the unknown host is choices, so "save anyway" asks nothing twice.
        return when (
            val checked =
                checkForm(
                    capture,
                    schedule,
                    FormInput(rawLink, date, time, choices.unknownDomain),
                )
        ) {
            is FormCheck.Rejected -> {
                CreateReminderResult.Rejected(checked.link, checked.schedule)
            }

            is FormCheck.NeedsDomainConfirmation -> {
                duplicate(checked.url, choices.duplicate)
                    ?: CreateReminderResult.NeedsDomainConfirmation(checked.url, checked.host)
            }

            is FormCheck.Valid -> {
                duplicate(checked.link.url, choices.duplicate) ?: store(checked.link, checked.local, choices.repeat)
            }
        }
    }

    private suspend fun duplicate(
        url: String,
        allowed: Boolean,
    ): CreateReminderResult.DuplicateFound? =
        if (allowed) null else duplicates.find(url)?.let { CreateReminderResult.DuplicateFound(it) }

    /** True when [rawLink] is a home, feed, search or results page: a non-blocking notice, never an error. */
    fun hasNavigationWarning(rawLink: String): Boolean =
        (capture.validate(rawLink, allowUnknownDomain = true) as? CaptureResult.Accepted)?.navigationWarning == true

    private suspend fun store(
        accepted: CaptureResult.Accepted,
        first: LocalDateTime,
        repeat: RecurrenceChoice,
    ): CreateReminderResult =
        try {
            val firstReminder = reminders.savedLinks().isEmpty()
            val itemId =
                reminders.createWithItem(
                    accepted.url,
                    first,
                    clock.zone,
                    repeat.toRule(first.toLocalDate(), first.toLocalTime()),
                )
            CreateReminderResult.Created(
                itemId,
                accepted.navigationWarning,
                scheduleFailed = alarms.sync(itemId) == SyncResult.Failed,
                firstReminder = firstReminder,
            )
        } catch (_: StorageFailure) {
            CreateReminderResult.StorageFailed
        }
}
