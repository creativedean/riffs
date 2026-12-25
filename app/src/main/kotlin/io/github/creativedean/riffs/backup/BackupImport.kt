// SPDX-License-Identifier: AGPL-3.0-or-later

package io.github.creativedean.riffs.backup

import androidx.room.withTransaction
import io.github.creativedean.riffs.database.RiffsDatabase
import io.github.creativedean.riffs.items.Items
import io.github.creativedean.riffs.reminders.Reminders
import io.github.creativedean.riffs.schedule.ScheduleRebuilder
import kotlinx.coroutines.CancellationException
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.intOrNull
import java.nio.ByteBuffer
import java.nio.charset.CharacterCodingException
import java.nio.charset.CodingErrorAction
import java.time.Clock

/**
 * Restores a version 1 backup with the replace-only policy (docs/api.md §4). The document is read
 * and validated before a single row is touched; the replacement runs in one transaction that
 * commits before the alarms are rebuilt, so a failed rebuild keeps the restored data.
 */
internal class BackupImport(
    private val database: RiffsDatabase,
    private val items: Items,
    private val reminders: Reminders,
    private val clock: Clock,
    private val fileGateway: FileGateway,
    private val schedule: ScheduleRebuilder,
) {
    suspend fun import(source: FileLocation): ImportResult =
        when (val read = read(source)) {
            is ReadResult.Failure -> ImportResult.Rejected(read.error)
            is ReadResult.Success -> replace(read.document)
        }

    /** Why [source] would be refused, without touching the data; asked before the user confirms. */
    fun check(source: FileLocation): ImportError? =
        when (val read = read(source)) {
            is ReadResult.Failure -> {
                read.error
            }

            is ReadResult.Success -> {
                (
                    BackupValidator.validate(
                        read.document,
                        clock,
                    ) as? ValidationResult.Invalid
                )?.error
            }
        }

    private fun read(source: FileLocation): ReadResult =
        when (val outcome = fileGateway.read(source, Backup.MAX_DOCUMENT_BYTES)) {
            ReadOutcome.Failed -> ReadResult.Failure(ImportError.IO_ERROR)
            ReadOutcome.TooLarge -> ReadResult.Failure(ImportError.FILE_TOO_LARGE)
            is ReadOutcome.Content -> decode(outcome.bytes)
        }

    private fun decode(bytes: ByteArray): ReadResult {
        val text = strictUtf8(bytes) ?: return ReadResult.Failure(ImportError.INVALID_JSON)
        return when (val root = rootObject(text)) {
            is RootResult.Malformed -> ReadResult.Failure(ImportError.INVALID_JSON)
            is RootResult.NotAnObject -> ReadResult.Failure(ImportError.INVALID_DOCUMENT)
            is RootResult.Document -> decodeDocument(text, root.value)
        }
    }

    private fun strictUtf8(bytes: ByteArray): String? =
        try {
            Charsets.UTF_8
                .newDecoder()
                .onMalformedInput(CodingErrorAction.REPORT)
                .onUnmappableCharacter(CodingErrorAction.REPORT)
                .decode(ByteBuffer.wrap(bytes))
                .toString()
        } catch (_: CharacterCodingException) {
            null
        }

    private fun decodeDocument(
        text: String,
        root: JsonObject,
    ): ReadResult =
        if (schemaVersion(root) != BackupCodec.SCHEMA_VERSION) {
            ReadResult.Failure(ImportError.UNSUPPORTED_SCHEMA_VERSION)
        } else {
            decodeKnownVersion(text)
        }

    private fun decodeKnownVersion(text: String): ReadResult =
        try {
            ReadResult.Success(BackupCodec.decode(text))
        } catch (_: IllegalArgumentException) {
            ReadResult.Failure(ImportError.INVALID_DOCUMENT)
        }

    private fun rootObject(text: String): RootResult =
        try {
            when (val element = Json.parseToJsonElement(text)) {
                is JsonObject -> RootResult.Document(element)
                else -> RootResult.NotAnObject
            }
        } catch (_: IllegalArgumentException) {
            RootResult.Malformed
        }

    private fun schemaVersion(root: JsonObject): Int? =
        (root["schemaVersion"] as? JsonPrimitive)?.takeIf { !it.isString }?.intOrNull

    private suspend fun replace(document: BackupDocument): ImportResult =
        when (val validation = BackupValidator.validate(document, clock)) {
            is ValidationResult.Invalid -> {
                ImportResult.Rejected(validation.error)
            }

            is ValidationResult.Valid -> {
                database.withTransaction {
                    items.restoreAll(validation.items)
                    reminders.restoreAll(validation.reminders, validation.rules)
                }
                reschedule()
            }
        }

    private suspend fun reschedule(): ImportResult =
        try {
            schedule.rescheduleAll()
            ImportResult.Success
        } catch (cancellation: CancellationException) {
            throw cancellation
        } catch (_: Exception) {
            ImportResult.RestoredWithoutSchedule(ImportError.SCHEDULE_ERROR)
        }
}

private sealed interface RootResult {
    data class Document(
        val value: JsonObject,
    ) : RootResult

    data object NotAnObject : RootResult

    data object Malformed : RootResult
}

private sealed interface ReadResult {
    data class Success(
        val document: BackupDocument,
    ) : ReadResult

    data class Failure(
        val error: ImportError,
    ) : ReadResult
}
