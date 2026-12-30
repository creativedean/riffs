// SPDX-License-Identifier: AGPL-3.0-or-later

package io.github.creativedean.riffs.backup

import kotlinx.coroutines.CancellationException
import java.time.Clock

/**
 * The backup taken before a destructive migration (docs/data-model.md §5). The database is still on
 * its old schema, so the snapshot comes from [OldSchemaReader] and the document is the same version
 * 1 contract the JSON import restores; a failed read writes nothing and keeps the migration from running.
 */
internal class MigrationBackup(
    private val databasePath: String,
    private val clock: Clock,
    private val fileGateway: FileGateway,
    private val reader: OldSchemaReader = AndroidOldSchemaReader(),
    private val maxDocumentBytes: Int = Backup.MAX_DOCUMENT_BYTES,
) {
    fun suggestedFileName(): String = backupFileName(clock)

    fun export(destination: FileLocation): ExportResult {
        val document =
            try {
                reader.read(databasePath, clock.instant())
            } catch (cancellation: CancellationException) {
                throw cancellation
            } catch (_: Exception) {
                null
            } ?: return ExportResult.Failure(partialFileMayRemain = false)
        return writeBackupDocument(document, destination, fileGateway, maxDocumentBytes, clock)
    }
}
