// SPDX-License-Identifier: AGPL-3.0-or-later

package io.github.creativedean.riffs.backup

import io.github.creativedean.riffs.items.ContentType
import io.github.creativedean.riffs.items.ItemEntity
import io.github.creativedean.riffs.items.ItemStatus
import io.github.creativedean.riffs.items.TextLimit
import io.github.creativedean.riffs.reminders.RecurrenceRuleEntity
import io.github.creativedean.riffs.reminders.RecurrenceRuleTypeConverters
import io.github.creativedean.riffs.reminders.ReminderEntity
import java.net.URI
import java.time.Clock
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.ResolverStyle

/**
 * Validates a decoded document against the backup contract (docs/api.md §2 and §4). The document is
 * checked in layers: shape first, then identifiers, references and the semantic state. Nothing is
 * written until every layer passes.
 */
internal object BackupValidator {
    fun validate(
        document: BackupDocument,
        clock: Clock,
    ): ValidationResult {
        val error = BackupShape.check(document) ?: BackupState.checkIdentifiers(document)
        if (error != null) return ValidationResult.Invalid(error)
        val items = document.items.map(BackupShape::toItemEntity)
        val reminders = document.reminders.map(BackupShape::toReminderEntity)
        val rules = document.recurrenceRules.map(BackupShape::toRuleEntity)
        return BackupState
            .check(items, reminders, rules, clock.instant())
            ?.let(ValidationResult::Invalid)
            ?: ValidationResult.Valid(items, reminders, rules)
    }
}

internal sealed interface ValidationResult {
    data class Valid(
        val items: List<ItemEntity>,
        val reminders: List<ReminderEntity>,
        val rules: List<RecurrenceRuleEntity>,
    ) : ValidationResult

    data class Invalid(
        val error: ImportError,
    ) : ValidationResult
}

private object BackupShape {
    private const val MIN_INTERVAL = 1
    private const val MAX_INTERVAL = 99
    private const val MIN_DAY_OF_MONTH = 1
    private const val MAX_DAY_OF_MONTH = 31
    private val ITEM_STATUSES = setOf("active", "completed")
    private val FREQUENCIES = setOf("daily", "weekly")
    private val ADVANCE_POLICIES = setOf("fixed")
    private val THEMES = setOf("system", "light", "dark")
    private val DATE_FORMATS = setOf("system", "dmy")
    private val RULE_CONVERTERS = RecurrenceRuleTypeConverters()

    fun check(document: BackupDocument): ImportError? =
        documentShapeError(document)
            ?: document.items.firstNotNullOfOrNull(::itemShapeError)
            ?: document.reminders.firstNotNullOfOrNull(::reminderShapeError)
            ?: document.recurrenceRules.firstNotNullOfOrNull(::ruleShapeError)
            ?: preferencesShapeError(document.preferences)

    fun toItemEntity(item: BackupItem): ItemEntity =
        ItemEntity(
            id = item.id,
            url = item.url,
            status = ItemStatus.fromStored(item.status),
            createdAt = requireNotNull(BackupValues.instant(item.createdAt)) { "createdAt" },
            updatedAt = requireNotNull(BackupValues.instant(item.updatedAt)) { "updatedAt" },
            title = item.title,
            contentType = item.contentType?.let(ContentType::fromStored),
            notes = item.notes,
        )

    fun toReminderEntity(reminder: BackupReminder): ReminderEntity =
        ReminderEntity(
            itemId = reminder.itemId,
            ruleId = reminder.ruleId,
            effectiveLocal =
                reminder.effectiveLocal?.let {
                    requireNotNull(BackupValues.localDateTime(it)) { "effectiveLocal" }
                },
            zoneId = ZoneId.of(reminder.zoneId),
            isPostponed = reminder.isPostponed,
            lastCompletedAt =
                reminder.lastCompletedAt?.let {
                    requireNotNull(BackupValues.instant(it)) { "lastCompletedAt" }
                },
            createdAt = requireNotNull(BackupValues.instant(reminder.createdAt)) { "createdAt" },
            updatedAt = requireNotNull(BackupValues.instant(reminder.updatedAt)) { "updatedAt" },
        )

    fun toRuleEntity(rule: BackupRecurrenceRule): RecurrenceRuleEntity =
        RecurrenceRuleEntity(
            id = rule.id,
            frequency = RULE_CONVERTERS.toFrequency(rule.frequency),
            interval = rule.interval,
            anchorLocalDate = requireNotNull(BackupValues.localDate(rule.anchorLocalDate)) { "anchorLocalDate" },
            anchorLocalTime = requireNotNull(BackupValues.localTime(rule.anchorLocalTime)) { "anchorLocalTime" },
            anchorDayOfMonth = rule.anchorDayOfMonth,
            advancePolicy = RULE_CONVERTERS.toAdvancePolicy(rule.advancePolicy),
            createdAt = requireNotNull(BackupValues.instant(rule.createdAt)) { "createdAt" },
            updatedAt = requireNotNull(BackupValues.instant(rule.updatedAt)) { "updatedAt" },
        )

    private fun documentShapeError(document: BackupDocument): ImportError? =
        when {
            BackupValues.instant(document.exportedAt) == null -> ImportError.INVALID_DOCUMENT
            else -> null
        }

    private fun itemShapeError(item: BackupItem): ImportError? =
        when {
            !BackupValues.isUuid(item.id) -> {
                ImportError.INVALID_DOCUMENT
            }

            !BackupValues.isHttpUrl(item.url) -> {
                ImportError.INVALID_DOCUMENT
            }

            item.status !in ITEM_STATUSES -> {
                ImportError.INVALID_DOCUMENT
            }

            !BackupValues.isWithin(TextLimit.TITLE, item.title) ||
                !BackupValues.isWithin(TextLimit.NOTES, item.notes) -> {
                ImportError.INVALID_DOCUMENT
            }

            item.contentType != null && ContentType.entries.none { it.stored == item.contentType } -> {
                ImportError.INVALID_DOCUMENT
            }

            BackupValues.instant(item.createdAt) == null || BackupValues.instant(item.updatedAt) == null -> {
                ImportError.INVALID_DOCUMENT
            }

            else -> {
                null
            }
        }

    private fun reminderShapeError(reminder: BackupReminder): ImportError? =
        when {
            !BackupValues.isUuid(reminder.itemId) -> {
                ImportError.INVALID_DOCUMENT
            }

            reminder.ruleId != null && !BackupValues.isUuid(reminder.ruleId) -> {
                ImportError.INVALID_DOCUMENT
            }

            reminder.effectiveLocal != null && BackupValues.localDateTime(reminder.effectiveLocal) == null -> {
                ImportError.INVALID_DOCUMENT
            }

            !BackupValues.isZoneId(reminder.zoneId) -> {
                ImportError.INVALID_DOCUMENT
            }

            reminder.lastCompletedAt != null && BackupValues.instant(reminder.lastCompletedAt) == null -> {
                ImportError.INVALID_DOCUMENT
            }

            BackupValues.instant(reminder.createdAt) == null || BackupValues.instant(reminder.updatedAt) == null -> {
                ImportError.INVALID_DOCUMENT
            }

            else -> {
                null
            }
        }

    private fun ruleShapeError(rule: BackupRecurrenceRule): ImportError? =
        when {
            !BackupValues.isUuid(rule.id) -> {
                ImportError.INVALID_DOCUMENT
            }

            rule.frequency !in FREQUENCIES -> {
                ImportError.INVALID_DOCUMENT
            }

            rule.interval !in MIN_INTERVAL..MAX_INTERVAL -> {
                ImportError.INVALID_DOCUMENT
            }

            BackupValues.localDate(rule.anchorLocalDate) == null -> {
                ImportError.INVALID_DOCUMENT
            }

            BackupValues.localTime(rule.anchorLocalTime) == null -> {
                ImportError.INVALID_DOCUMENT
            }

            rule.anchorDayOfMonth != null && rule.anchorDayOfMonth !in MIN_DAY_OF_MONTH..MAX_DAY_OF_MONTH -> {
                ImportError.INVALID_DOCUMENT
            }

            rule.advancePolicy !in ADVANCE_POLICIES -> {
                ImportError.INVALID_DOCUMENT
            }

            BackupValues.instant(rule.createdAt) == null || BackupValues.instant(rule.updatedAt) == null -> {
                ImportError.INVALID_DOCUMENT
            }

            else -> {
                null
            }
        }

    private fun preferencesShapeError(preferences: BackupPreferences): ImportError? =
        when {
            preferences.theme !in THEMES -> ImportError.INVALID_DOCUMENT
            preferences.dateFormat !in DATE_FORMATS -> ImportError.INVALID_DOCUMENT
            BackupValues.localTime(preferences.defaultReminderTime) == null -> ImportError.INVALID_DOCUMENT
            BackupValues.instant(preferences.updatedAt) == null -> ImportError.INVALID_DOCUMENT
            else -> null
        }
}

private object BackupState {
    private const val MVP_INTERVAL = 1

    fun checkIdentifiers(document: BackupDocument): ImportError? {
        val ruleIds = document.recurrenceRules.map { it.id }.toSet()
        return when {
            document.items
                .map { it.id }
                .toSet()
                .size != document.items.size -> ImportError.DUPLICATE_ID

            document.reminders
                .map { it.itemId }
                .toSet()
                .size != document.reminders.size -> ImportError.DUPLICATE_ID

            document.recurrenceRules
                .map { it.id }
                .toSet()
                .size != document.recurrenceRules.size -> ImportError.DUPLICATE_ID

            document.reminders.any { it.ruleId != null && it.ruleId !in ruleIds } -> ImportError.DANGLING_REFERENCE

            else -> null
        }
    }

    fun check(
        items: List<ItemEntity>,
        reminders: List<ReminderEntity>,
        rules: List<RecurrenceRuleEntity>,
        now: Instant,
    ): ImportError? {
        val itemsById = items.associateBy { it.id }
        val rulesById = rules.associateBy { it.id }
        val remindersByItem = reminders.associateBy { it.itemId }
        val ruleReferences = reminders.groupingBy { it.ruleId }.eachCount()
        return when {
            reminders.any { it.itemId !in itemsById } -> ImportError.DANGLING_REFERENCE
            reminders.any { it.ruleId != null && it.ruleId !in rulesById } -> ImportError.DANGLING_REFERENCE
            reminders.any { it.lastCompletedAt?.isAfter(now) == true } -> ImportError.INVALID_STATE
            items.any { it.updatedAt < it.createdAt } -> ImportError.INVALID_STATE
            reminders.any { it.updatedAt < it.createdAt } -> ImportError.INVALID_STATE
            rules.any { it.updatedAt < it.createdAt } -> ImportError.INVALID_STATE
            rules.any { it.interval != MVP_INTERVAL } -> ImportError.INVALID_STATE
            rules.any { it.anchorDayOfMonth != null } -> ImportError.INVALID_STATE
            rules.any { (ruleReferences[it.id] ?: 0) != 1 } -> ImportError.INVALID_STATE
            items.any { !isCoherent(it, remindersByItem[it.id]) } -> ImportError.INVALID_STATE
            else -> null
        }
    }

    private fun isCoherent(
        item: ItemEntity,
        reminder: ReminderEntity?,
    ): Boolean =
        reminder != null &&
            !(reminder.isPostponed && reminder.effectiveLocal == null) &&
            when (item.status) {
                ItemStatus.ACTIVE -> {
                    reminder.effectiveLocal != null
                }

                ItemStatus.COMPLETED -> {
                    reminder.effectiveLocal == null && reminder.lastCompletedAt != null && reminder.ruleId == null
                }
            }
}

private object BackupValues {
    private const val MAX_URL_BYTES = 65_536

    private val UUID_PATTERN =
        Regex("^[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}$")
    private val IANA_ZONES: Set<String> = ZoneId.getAvailableZoneIds()
    private val LOCAL_DATE =
        DateTimeFormatter.ofPattern("uuuu-MM-dd").withResolverStyle(ResolverStyle.STRICT)
    private val LOCAL_DATE_TIME =
        DateTimeFormatter.ofPattern("uuuu-MM-dd'T'HH:mm:ss").withResolverStyle(ResolverStyle.STRICT)
    private val LOCAL_TIME =
        DateTimeFormatter.ofPattern("HH:mm:ss").withResolverStyle(ResolverStyle.STRICT)

    fun isUuid(value: String): Boolean = UUID_PATTERN.matches(value)

    fun isHttpUrl(value: String): Boolean =
        value.toByteArray(Charsets.UTF_8).size <= MAX_URL_BYTES &&
            runCatching { URI(value) }
                .getOrNull()
                ?.let { uri ->
                    val scheme = uri.scheme
                    (scheme.equals("http", ignoreCase = true) || scheme.equals("https", ignoreCase = true)) &&
                        uri.isAbsolute &&
                        !uri.host.isNullOrEmpty()
                } == true

    fun isWithin(
        limit: TextLimit,
        text: String?,
    ): Boolean = text == null || limit.allows(text)

    fun isZoneId(value: String): Boolean = value in IANA_ZONES

    fun instant(value: String): Instant? = runCatching { Instant.parse(value) }.getOrNull()

    fun localDate(value: String): LocalDate? = runCatching { LocalDate.parse(value, LOCAL_DATE) }.getOrNull()

    fun localDateTime(value: String): LocalDateTime? =
        runCatching { LocalDateTime.parse(value, LOCAL_DATE_TIME) }.getOrNull()

    fun localTime(value: String): LocalTime? = runCatching { LocalTime.parse(value, LOCAL_TIME) }.getOrNull()
}
