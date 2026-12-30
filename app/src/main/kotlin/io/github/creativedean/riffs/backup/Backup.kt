// SPDX-License-Identifier: AGPL-3.0-or-later

package io.github.creativedean.riffs.backup

import androidx.room.withTransaction
import io.github.creativedean.riffs.database.RiffsDatabase
import io.github.creativedean.riffs.database.StorageFailure
import io.github.creativedean.riffs.items.ItemEntity
import io.github.creativedean.riffs.items.Items
import io.github.creativedean.riffs.preferences.Preferences
import io.github.creativedean.riffs.reminders.RecurrenceRuleEntity
import io.github.creativedean.riffs.reminders.ReminderEntity
import io.github.creativedean.riffs.reminders.Reminders
import io.github.creativedean.riffs.reminders.readRules
import java.time.Clock
import java.time.Instant
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter

/**
 * Exports the source entities as the versioned JSON backup (docs/api.md §4). The document is built,
 * sized and validated before the destination is touched, so a failed export never claims success.
 */
internal class Backup(
    private val database: RiffsDatabase,
    private val items: Items,
    private val reminders: Reminders,
    private val clock: Clock,
    private val fileGateway: FileGateway,
    private val maxDocumentBytes: Int = MAX_DOCUMENT_BYTES,
) {
    // Not a seam: the same database, so it needs no constructor parameter of its own.
    private val preferences = Preferences(database)

    fun suggestedFileName(): String = backupFileName(clock)

    suspend fun export(destination: FileLocation): ExportResult {
        val now = clock.instant()
        val document = readSnapshot(now)
        val result = writeBackupDocument(document, destination, fileGateway, maxDocumentBytes, clock)
        if (result == ExportResult.Success) recordBackup(now)
        return result
    }

    /** The file is already written, so failing to note its date does not make the export fail. */
    private suspend fun recordBackup(at: Instant) {
        try {
            preferences.update { it.copy(lastBackupAt = at) }
        } catch (_: StorageFailure) {
            // Settings keeps showing the previous date.
        }
    }

    /** Asked before the user picks a destination, so no file is created for data that cannot be exported. */
    suspend fun readiness(): ExportReadiness {
        val document = readSnapshot(clock.instant())
        return when {
            document.items.isEmpty() -> {
                ExportReadiness.NO_DATA
            }

            else -> {
                when (refusal(document, BackupCodec.encode(document).toByteArray(Charsets.UTF_8))) {
                    null -> ExportReadiness.READY
                    ExportResult.TooLarge -> ExportReadiness.TOO_LARGE
                    else -> ExportReadiness.INVALID
                }
            }
        }
    }

    private fun refusal(
        document: BackupDocument,
        bytes: ByteArray,
    ): ExportResult? =
        when {
            bytes.size > maxDocumentBytes -> ExportResult.TooLarge
            document.isValidBackup(clock) -> null
            else -> ExportResult.Failure(partialFileMayRemain = false)
        }

    /**
     * Reads every table in one Room transaction, so the exported set is one consistent snapshot and
     * an item cannot be exported without the reminder and rule that were written with it.
     */
    private suspend fun readSnapshot(now: Instant): BackupDocument =
        database.withTransaction {
            BackupDocument(
                schemaVersion = BackupCodec.SCHEMA_VERSION,
                exportedAt = BackupCodec.instant(now),
                items = items.readAll().map { it.toBackupItem() },
                reminders = reminders.readAll().map { it.toBackupReminder() },
                recurrenceRules = reminders.readRules().map { it.toBackupRule() },
                preferences = defaultPreferences(now),
            )
        }

    companion object {
        const val MIME_TYPE = "application/json"
        const val MAX_DOCUMENT_BYTES = 5 * 1024 * 1024
    }
}

internal fun backupFileName(clock: Clock): String {
    val local = LocalDateTime.ofInstant(clock.instant(), clock.zone)
    return "riffs-${FILE_NAME.format(local)}.json"
}

private val FILE_NAME: DateTimeFormatter = DateTimeFormatter.ofPattern("uuuu-MM-dd-HHmm")

/**
 * Encodes, sizes, validates and writes one document, so every export — the normal one and the one
 * taken before a destructive migration — refuses the same invalid or oversized files.
 */
internal fun writeBackupDocument(
    document: BackupDocument,
    destination: FileLocation,
    fileGateway: FileGateway,
    maxDocumentBytes: Int,
    clock: Clock,
): ExportResult {
    val bytes = BackupCodec.encode(document).toByteArray(Charsets.UTF_8)
    return when {
        bytes.size > maxDocumentBytes -> ExportResult.TooLarge
        !document.isValidBackup(clock) -> ExportResult.Failure(partialFileMayRemain = false)
        else -> writeDocument(destination, bytes, fileGateway)
    }
}

private fun writeDocument(
    destination: FileLocation,
    bytes: ByteArray,
    fileGateway: FileGateway,
): ExportResult =
    when (val outcome = fileGateway.write(destination, bytes)) {
        WriteOutcome.Written -> {
            ExportResult.Success
        }

        is WriteOutcome.Failed -> {
            ExportResult.Failure(
                partialFileMayRemain = outcome.destinationTouched && !fileGateway.delete(destination),
            )
        }
    }

/**
 * Runs the same validator the import uses, so the export never writes a document the app would
 * refuse to restore (docs/api.md §4).
 */
private fun BackupDocument.isValidBackup(clock: Clock): Boolean =
    BackupValidator.validate(this, clock) is ValidationResult.Valid

internal fun defaultPreferences(now: Instant): BackupPreferences =
    BackupPreferences(
        theme = "system",
        dateFormat = "system",
        defaultReminderTime = "09:00:00",
        updatedAt = BackupCodec.instant(now),
    )

internal enum class ExportReadiness { READY, NO_DATA, TOO_LARGE, INVALID }

internal sealed interface ExportResult {
    data object Success : ExportResult

    data object TooLarge : ExportResult

    data class Failure(
        val partialFileMayRemain: Boolean,
    ) : ExportResult
}

private fun ItemEntity.toBackupItem(): BackupItem =
    BackupItem(
        id = id,
        url = url,
        title = title,
        contentType = contentType?.stored,
        notes = notes,
        status = status.stored,
        createdAt = BackupCodec.instant(createdAt),
        updatedAt = BackupCodec.instant(updatedAt),
    )

private fun RecurrenceRuleEntity.toBackupRule(): BackupRecurrenceRule =
    BackupRecurrenceRule(
        id = id,
        frequency = frequency.stored,
        interval = interval,
        anchorLocalDate = BackupCodec.localDate(anchorLocalDate),
        anchorLocalTime = BackupCodec.localTime(anchorLocalTime),
        anchorDayOfMonth = anchorDayOfMonth,
        advancePolicy = advancePolicy.stored,
        createdAt = BackupCodec.instant(createdAt),
        updatedAt = BackupCodec.instant(updatedAt),
    )

private fun ReminderEntity.toBackupReminder(): BackupReminder =
    BackupReminder(
        itemId = itemId,
        ruleId = ruleId,
        effectiveLocal = effectiveLocal?.let(BackupCodec::localDateTime),
        zoneId = zoneId.id,
        isPostponed = isPostponed,
        lastCompletedAt = lastCompletedAt?.let(BackupCodec::instant),
        createdAt = BackupCodec.instant(createdAt),
        updatedAt = BackupCodec.instant(updatedAt),
    )
