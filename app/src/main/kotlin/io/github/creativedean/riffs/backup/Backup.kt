// SPDX-License-Identifier: AGPL-3.0-or-later

package io.github.creativedean.riffs.backup

import android.net.Uri
import io.github.creativedean.riffs.items.ItemEntity
import io.github.creativedean.riffs.items.Items
import io.github.creativedean.riffs.reminders.ReminderEntity
import io.github.creativedean.riffs.reminders.Reminders
import java.time.Clock
import java.time.Instant
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter

/**
 * Exports the source entities as the versioned JSON backup (docs/api.md §4). The document is built,
 * sized and validated before the destination is touched, so a failed export never claims success.
 */
internal class Backup(
    private val items: Items,
    private val reminders: Reminders,
    private val clock: Clock,
    private val fileGateway: FileGateway,
    private val maxDocumentBytes: Int = MAX_DOCUMENT_BYTES,
) {
    fun suggestedFileName(): String {
        val local = LocalDateTime.ofInstant(clock.instant(), clock.zone)
        return "riffs-${FILE_NAME.format(local)}.json"
    }

    suspend fun export(destination: Uri): ExportResult {
        val text = BackupCodec.encode(buildDocument(clock.instant()))
        val bytes = text.toByteArray(Charsets.UTF_8)
        return when {
            bytes.size > maxDocumentBytes -> ExportResult.TooLarge
            !isValid(text) -> ExportResult.Failure(partialFileMayRemain = false)
            else -> write(destination, bytes)
        }
    }

    private suspend fun buildDocument(now: Instant): BackupDocument =
        BackupDocument(
            schemaVersion = BackupCodec.SCHEMA_VERSION,
            exportedAt = BackupCodec.instant(now),
            items = items.readAll().map { it.toBackupItem() },
            reminders = reminders.readAll().map { it.toBackupReminder() },
            recurrenceRules = emptyList(),
            preferences = defaultPreferences(now),
        )

    private fun write(
        destination: Uri,
        bytes: ByteArray,
    ): ExportResult =
        when (fileGateway.write(destination, bytes)) {
            WriteOutcome.WRITTEN -> {
                ExportResult.Success
            }

            WriteOutcome.COPY_FAILED -> {
                ExportResult.Failure(partialFileMayRemain = false)
            }

            WriteOutcome.DIRECT_WRITE_FAILED -> {
                ExportResult.Failure(
                    partialFileMayRemain = !fileGateway.delete(destination),
                )
            }
        }

    private fun isValid(text: String): Boolean = runCatching { BackupCodec.decode(text) }.isSuccess

    private fun defaultPreferences(now: Instant): BackupPreferences =
        BackupPreferences(
            theme = "system",
            dateFormat = "system",
            defaultReminderTime = "09:00:00",
            updatedAt = BackupCodec.instant(now),
        )

    companion object {
        const val MIME_TYPE = "application/json"
        const val MAX_DOCUMENT_BYTES = 5 * 1024 * 1024

        private val FILE_NAME: DateTimeFormatter = DateTimeFormatter.ofPattern("uuuu-MM-dd-HHmm")
    }
}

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
        title = null,
        contentType = null,
        notes = null,
        status = status.stored,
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
