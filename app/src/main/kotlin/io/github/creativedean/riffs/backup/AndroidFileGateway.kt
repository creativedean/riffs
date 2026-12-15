// SPDX-License-Identifier: AGPL-3.0-or-later

package io.github.creativedean.riffs.backup

import android.content.Context
import android.net.Uri
import java.io.File
import java.io.IOException

/**
 * Storage Access Framework adapter for [FileGateway]. It writes a temporary file, copies it to the
 * chosen URI and deletes the temporary file; when a temporary file is unavailable it writes
 * directly and reads the bytes back before claiming success (docs/api.md §4).
 */
internal class AndroidFileGateway(
    private val context: Context,
    private val temporaryDirectory: File,
) : FileGateway {
    override fun read(
        source: Uri,
        limit: Int,
    ): ReadOutcome =
        try {
            context.contentResolver.openInputStream(source)?.use { it.readBounded(limit) }
                ?: ReadOutcome.Failed
        } catch (_: IOException) {
            ReadOutcome.Failed
        } catch (_: SecurityException) {
            ReadOutcome.Failed
        }

    override fun write(
        destination: Uri,
        bytes: ByteArray,
    ): WriteOutcome {
        val temporary = createTemporaryFile()
        return when (temporary) {
            null -> writeDirect(destination, bytes)
            else -> copyThroughTemporary(temporary, destination, bytes)
        }
    }

    override fun delete(destination: Uri): Boolean =
        runCatching { context.contentResolver.delete(destination, null, null) > 0 }.getOrDefault(false)

    private fun copyThroughTemporary(
        temporary: File,
        destination: Uri,
        bytes: ByteArray,
    ): WriteOutcome =
        try {
            temporary.writeBytes(bytes)
            copy(temporary, destination)
            WriteOutcome.WRITTEN
        } catch (_: IOException) {
            delete(destination)
            WriteOutcome.COPY_FAILED
        } finally {
            temporary.delete()
        }

    private fun copy(
        temporary: File,
        destination: Uri,
    ) {
        val output =
            context.contentResolver.openOutputStream(destination, WRITE_TRUNCATE)
                ?: throw IOException("no output stream")
        output.use { stream -> temporary.inputStream().use { it.copyTo(stream) } }
    }

    private fun writeDirect(
        destination: Uri,
        bytes: ByteArray,
    ): WriteOutcome {
        val output = context.contentResolver.openOutputStream(destination, WRITE_TRUNCATE)
        return if (output == null) {
            WriteOutcome.DIRECT_WRITE_FAILED
        } else {
            try {
                output.use { it.write(bytes) }
                if (verify(destination, bytes)) WriteOutcome.WRITTEN else WriteOutcome.DIRECT_WRITE_FAILED
            } catch (_: IOException) {
                WriteOutcome.DIRECT_WRITE_FAILED
            }
        }
    }

    private fun verify(
        destination: Uri,
        bytes: ByteArray,
    ): Boolean =
        runCatching {
            context.contentResolver
                .openInputStream(destination)
                ?.use { it.readBytes() }
                ?.contentEquals(bytes) ?: false
        }.getOrDefault(false)

    private fun createTemporaryFile(): File? =
        runCatching { File.createTempFile(TEMPORARY_PREFIX, TEMPORARY_SUFFIX, temporaryDirectory) }.getOrNull()

    private companion object {
        const val TEMPORARY_PREFIX = "riffs-backup-"
        const val TEMPORARY_SUFFIX = ".json"
        const val WRITE_TRUNCATE = "wt"
    }
}
