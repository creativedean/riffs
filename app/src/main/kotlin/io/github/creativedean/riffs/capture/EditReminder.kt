// SPDX-License-Identifier: AGPL-3.0-or-later

package io.github.creativedean.riffs.capture

import io.github.creativedean.riffs.database.StorageFailure
import io.github.creativedean.riffs.items.ItemDraft
import io.github.creativedean.riffs.items.ItemStatus
import io.github.creativedean.riffs.reminders.FirstReminderSchedule
import io.github.creativedean.riffs.reminders.Reminders
import io.github.creativedean.riffs.reminders.ScheduleError
import io.github.creativedean.riffs.schedule.AlarmSync
import io.github.creativedean.riffs.schedule.SyncResult
import kotlinx.coroutines.flow.first
import java.time.Clock
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime

internal sealed interface EditReminderResult {
    /** The link and the schedule are replaced; the screen returns to the updated detail. */
    data class Saved(
        val navigationWarning: Boolean,
        /** The platform refused the new alarm: the edit is kept, but no notification is scheduled. */
        val scheduleFailed: Boolean = false,
    ) : EditReminderResult

    /** Nothing is stored; the screen shows [host] and asks again with `allowUnknownDomain = true`. */
    data class NeedsDomainConfirmation(
        val url: String,
        val host: String,
    ) : EditReminderResult

    /** Nothing is stored; the screen warns that [existingItemId] has an equivalent link and lets the user go on. */
    data class DuplicateFound(
        val existingItemId: String,
    ) : EditReminderResult

    /** Nothing is stored; the form keeps what was typed and shows the errors that are not null. */
    data class Rejected(
        val link: UrlError?,
        val schedule: ScheduleError?,
    ) : EditReminderResult

    /** Nothing is stored; a completed item has no schedule to edit (docs/ARCHITECTURE.md, `reminders`). */
    data object NotEditable : EditReminderResult

    /** The item was deleted meanwhile; there is nothing to edit. */
    data object NotFound : EditReminderResult

    /** The write failed; the previous link and schedule are kept. */
    data object StorageFailed : EditReminderResult
}

/**
 * The save action of the edit screen (SCR-007): the same checks as the create form, then one
 * transaction that replaces the content and the schedule of the existing reminder, never adding one.
 */
internal class EditReminder(
    private val capture: Capture,
    private val schedule: FirstReminderSchedule,
    private val reminders: Reminders,
    private val clock: Clock,
    private val alarms: AlarmSync,
) {
    private val duplicates = Duplicates(capture, reminders)

    suspend fun edit(
        itemId: String,
        rawLink: String,
        date: LocalDate?,
        time: LocalTime?,
        choices: FormChoices = FormChoices(),
    ): EditReminderResult {
        val current = reminders.observeDetail(itemId).first()
        return when {
            current == null -> {
                EditReminderResult.NotFound
            }

            current.status == ItemStatus.COMPLETED -> {
                EditReminderResult.NotEditable
            }

            else -> {
                submit(
                    itemId,
                    FormInput(rawLink, date, time, choices.unknownDomain),
                    current.effectiveLocal,
                    choices,
                )
            }
        }
    }

    private suspend fun submit(
        itemId: String,
        input: FormInput,
        effectiveLocal: LocalDateTime?,
        choices: FormChoices,
    ): EditReminderResult =
        when (val checked = checkForm(capture, schedule, input, effectiveLocal)) {
            is FormCheck.Rejected -> {
                EditReminderResult.Rejected(checked.link, checked.schedule)
            }

            is FormCheck.NeedsDomainConfirmation -> {
                duplicate(itemId, checked.url, choices.duplicate)
                    ?: EditReminderResult.NeedsDomainConfirmation(checked.url, checked.host)
            }

            is FormCheck.Valid -> {
                duplicate(itemId, checked.link.url, choices.duplicate) ?: store(itemId, checked, choices)
            }
        }

    /** The item itself never counts, so keeping the link, even with another case, saves without a warning. */
    private suspend fun duplicate(
        itemId: String,
        url: String,
        allowed: Boolean,
    ): EditReminderResult.DuplicateFound? =
        if (allowed) {
            null
        } else {
            duplicates
                .find(
                    url,
                    excludingItemId = itemId,
                )?.let { EditReminderResult.DuplicateFound(it) }
        }

    /** True when [rawLink] is a home, feed, search or results page: a non-blocking notice, never an error. */
    fun hasNavigationWarning(rawLink: String): Boolean =
        (capture.validate(rawLink, allowUnknownDomain = true) as? CaptureResult.Accepted)?.navigationWarning == true

    private suspend fun store(
        itemId: String,
        valid: FormCheck.Valid,
        choices: FormChoices,
    ): EditReminderResult =
        try {
            val rule = choices.repeat.toRule(valid.local.toLocalDate(), valid.local.toLocalTime())
            val draft = ItemDraft(valid.link.url, choices.details.trimmed())
            if (reminders.edit(itemId, draft, valid.local, clock.zone, rule)) {
                EditReminderResult.Saved(
                    valid.link.navigationWarning,
                    scheduleFailed = alarms.sync(itemId) == SyncResult.Failed,
                )
            } else {
                EditReminderResult.NotFound
            }
        } catch (_: StorageFailure) {
            EditReminderResult.StorageFailed
        }
}
