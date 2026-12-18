// SPDX-License-Identifier: AGPL-3.0-or-later

package io.github.creativedean.riffs.backup

import io.github.creativedean.riffs.items.ItemEntity
import io.github.creativedean.riffs.items.ItemStatus
import io.github.creativedean.riffs.reminders.ReminderEntity
import java.net.URI
import java.time.Clock
import java.time.Instant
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
        return BackupState
            .check(items, reminders, clock.instant())
            ?.let(ValidationResult::Invalid)
            ?: ValidationResult.Valid(items, reminders)
    }
}

internal sealed interface ValidationResult {
    data class Valid(
        val items: List<ItemEntity>,
        val reminders: List<ReminderEntity>,
    ) : ValidationResult

    data class Invalid(
        val error: ImportError,
    ) : ValidationResult
}

private object BackupShape {
    private val ITEM_STATUSES = setOf("active", "completed")
    private val CONTENT_TYPES = setOf("music", "album", "playlist", "other")
    private val THEMES = setOf("system", "light", "dark")
    private val DATE_FORMATS = setOf("system", "dmy")

    fun check(document: BackupDocument): ImportError? =
        documentShapeError(document)
            ?: document.items.firstNotNullOfOrNull(::itemShapeError)
            ?: document.reminders.firstNotNullOfOrNull(::reminderShapeError)
            ?: preferencesShapeError(document.preferences)

    fun toItemEntity(item: BackupItem): ItemEntity =
        ItemEntity(
            id = item.id,
            url = item.url,
            status = ItemStatus.fromStored(item.status),
            createdAt = requireNotNull(BackupValues.instant(item.createdAt)) { "createdAt" },
            updatedAt = requireNotNull(BackupValues.instant(item.updatedAt)) { "updatedAt" },
        )

    fun toReminderEntity(reminder: BackupReminder): ReminderEntity =
        ReminderEntity(
            itemId = reminder.itemId,
            ruleId = null,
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

    private fun documentShapeError(document: BackupDocument): ImportError? =
        when {
            BackupValues.instant(document.exportedAt) == null -> ImportError.INVALID_DOCUMENT
            document.recurrenceRules.isNotEmpty() -> ImportError.INVALID_DOCUMENT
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

            item.contentType != null && item.contentType !in CONTENT_TYPES -> {
                ImportError.INVALID_DOCUMENT
            }

            item.title != null || item.contentType != null || item.notes != null -> {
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

            reminder.ruleId != null -> {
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
    fun checkIdentifiers(document: BackupDocument): ImportError? =
        when {
            document.items
                .map { it.id }
                .toSet()
                .size != document.items.size -> ImportError.DUPLICATE_ID

            document.reminders
                .map { it.itemId }
                .toSet()
                .size != document.reminders.size -> ImportError.DUPLICATE_ID

            else -> null
        }

    fun check(
        items: List<ItemEntity>,
        reminders: List<ReminderEntity>,
        now: Instant,
    ): ImportError? {
        val itemsById = items.associateBy { it.id }
        val remindersByItem = reminders.associateBy { it.itemId }
        return when {
            reminders.any { it.itemId !in itemsById } -> ImportError.DANGLING_REFERENCE
            reminders.any { it.lastCompletedAt?.isAfter(now) == true } -> ImportError.INVALID_STATE
            items.any { it.updatedAt < it.createdAt } -> ImportError.INVALID_STATE
            reminders.any { it.updatedAt < it.createdAt } -> ImportError.INVALID_STATE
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
                ItemStatus.ACTIVE -> reminder.effectiveLocal != null
                ItemStatus.COMPLETED -> reminder.effectiveLocal == null && reminder.lastCompletedAt != null
            }
}

private object BackupValues {
    private const val MAX_URL_BYTES = 65_536

    private val UUID_PATTERN =
        Regex("^[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}$")
    private val IANA_ZONES: Set<String> = ZoneId.getAvailableZoneIds()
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

    fun isZoneId(value: String): Boolean = value in IANA_ZONES

    fun instant(value: String): Instant? = runCatching { Instant.parse(value) }.getOrNull()

    fun localDateTime(value: String): LocalDateTime? =
        runCatching { LocalDateTime.parse(value, LOCAL_DATE_TIME) }.getOrNull()

    fun localTime(value: String): LocalTime? = runCatching { LocalTime.parse(value, LOCAL_TIME) }.getOrNull()
}
