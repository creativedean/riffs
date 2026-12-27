// SPDX-License-Identifier: AGPL-3.0-or-later

package io.github.creativedean.riffs.reminders

import io.github.creativedean.riffs.IdGenerator
import io.github.creativedean.riffs.database.RiffsDatabase
import io.github.creativedean.riffs.recurrence.AdvancePolicy
import io.github.creativedean.riffs.recurrence.Recurrence
import io.github.creativedean.riffs.recurrence.RecurrenceRule
import java.time.Clock
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneId

/**
 * Writes and reads the `recurrence_rules` table for [Reminders]. Every multi-row operation runs
 * inside the caller's transaction; the rule is always written and removed with its reminder.
 */
internal class RecurrenceRules(
    private val database: RiffsDatabase,
    private val clock: Clock,
    private val ids: IdGenerator,
) {
    private val recurrence = Recurrence()

    fun isValid(rule: RecurrenceRule): Boolean = recurrence.isValid(rule)

    /** The forms can only build supported rules, so any other one is a programming error. */
    fun requireSupported(rule: RecurrenceRule?) {
        require(rule == null || isValid(rule)) { "Unsupported recurrence interval" }
    }

    suspend fun create(
        rule: RecurrenceRule,
        now: Instant,
    ): RecurrenceRuleEntity =
        RecurrenceRuleEntity(
            id = ids.newId(),
            frequency = rule.frequency,
            interval = rule.interval,
            anchorLocalDate = rule.anchorLocalDate,
            anchorLocalTime = rule.anchorLocalTime,
            anchorDayOfMonth = null,
            advancePolicy = AdvancePolicy.FIXED,
            createdAt = now,
            updatedAt = now,
        ).also { database.recurrenceRuleDao().insert(it) }

    /**
     * Creates the rule of an active reminder or replaces it in place, keeping its identifier and
     * creation instant. False when the reminder is missing or completed, or the MVP rejects the rule.
     */
    suspend fun save(
        itemId: String,
        rule: RecurrenceRule,
    ): Boolean =
        database.guardedTransaction {
            val current = if (isValid(rule)) database.reminderDao().find(itemId) else null
            if (current == null || current.effectiveLocal == null) {
                false
            } else {
                val now = clock.instant()
                val existing = current.ruleId?.let { database.recurrenceRuleDao().find(it) }
                val saved =
                    if (existing != null) {
                        existing.with(rule, now).also { database.recurrenceRuleDao().update(it) }
                    } else {
                        RecurrenceRuleEntity(
                            id = current.ruleId ?: ids.newId(),
                            frequency = rule.frequency,
                            interval = rule.interval,
                            anchorLocalDate = rule.anchorLocalDate,
                            anchorLocalTime = rule.anchorLocalTime,
                            anchorDayOfMonth = null,
                            advancePolicy = AdvancePolicy.FIXED,
                            createdAt = now,
                            updatedAt = now,
                        ).also { database.recurrenceRuleDao().insert(it) }
                    }
                database.reminderDao().update(current.copy(ruleId = saved.id, updatedAt = now))
                true
            }
        }

    /** Deletes the rule of a reminder and clears the link; false when there was no rule to remove. */
    suspend fun remove(itemId: String): Boolean =
        database.guardedTransaction {
            val current = database.reminderDao().find(itemId)
            val ruleId = current?.ruleId
            if (current == null || ruleId == null) {
                false
            } else {
                val deleted = database.recurrenceRuleDao().delete(ruleId) > 0
                database.reminderDao().update(current.copy(ruleId = null, updatedAt = clock.instant()))
                deleted
            }
        }

    suspend fun find(itemId: String): RecurrenceRuleEntity? =
        database.guardedTransaction {
            database
                .reminderDao()
                .find(itemId)
                ?.ruleId
                ?.let { database.recurrenceRuleDao().find(it) }
        }

    suspend fun readAll(): List<RecurrenceRuleEntity> = database.recurrenceRuleDao().readAll()

    suspend fun delete(ruleId: String): Int = database.recurrenceRuleDao().delete(ruleId)

    suspend fun restoreAll(rules: List<RecurrenceRuleEntity>) {
        database.recurrenceRuleDao().deleteAll()
        if (rules.isNotEmpty()) database.recurrenceRuleDao().insertAll(rules)
    }
}

/** The first regular occurrence that is still ahead of [now], in [zone] wall-clock time. */
internal fun Recurrence.firstAhead(
    rule: RecurrenceRuleEntity,
    now: Instant,
    zone: ZoneId,
): LocalDateTime {
    val series = rule.toSeries()
    var next = next(series, LocalDateTime.ofInstant(now, zone), zone).getOrThrow()
    // In the repeated autumn hour a later local time can be an instant that has already gone by.
    while (!next.atZone(zone).toInstant().isAfter(now)) {
        next = next(series, next, zone).getOrThrow()
    }
    return next
}

/** The latest regular occurrence already reached at [now]; null while the first one is still ahead. */
internal fun Recurrence.lastReached(
    rule: RecurrenceRuleEntity,
    now: Instant,
    zone: ZoneId,
): LocalDateTime? = regularAt(rule.toSeries(), firstAhead(rule, now, zone).minusNanos(1), zone)

private fun RecurrenceRuleEntity.toSeries() = RecurrenceRule(frequency, interval, anchorLocalDate, anchorLocalTime)

private fun RecurrenceRuleEntity.with(
    rule: RecurrenceRule,
    now: Instant,
): RecurrenceRuleEntity =
    copy(
        frequency = rule.frequency,
        interval = rule.interval,
        anchorLocalDate = rule.anchorLocalDate,
        anchorLocalTime = rule.anchorLocalTime,
        anchorDayOfMonth = null,
        advancePolicy = AdvancePolicy.FIXED,
        updatedAt = now,
    )

internal suspend fun Reminders.saveRule(
    itemId: String,
    rule: RecurrenceRule,
): Boolean = rules.save(itemId, rule)

internal suspend fun Reminders.removeRule(itemId: String): Boolean = rules.remove(itemId)

internal suspend fun Reminders.findRule(itemId: String): RecurrenceRuleEntity? = rules.find(itemId)

internal suspend fun Reminders.readRules(): List<RecurrenceRuleEntity> = rules.readAll()
