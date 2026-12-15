// SPDX-License-Identifier: AGPL-3.0-or-later

package io.github.creativedean.riffs.backup

import android.content.Context
import android.net.Uri
import java.io.File
import java.io.OutputStream

/**
 * Storage Access Framework adapter for [FileGateway]. It writes a temporary file, copies it to the
 * chosen URI and deletes the temporary file; when a temporary file is unavailable it writes
 * directly and reads the bytes back before claiming success (docs/api.md §4). A failed temporary
 * write leaves the destination untouched; platform failures such as a revoked permission are
 * mapped to a failed outcome instead of escaping.
 */
internal class AndroidFileGateway(
    private val context: Context,
    private val temporaryDirectory: File,
    private val writeTemporary: (File, ByteArray) -> Unit = { file, bytes -> file.writeBytes(bytes) },
) : FileGateway {
    override fun read(source: Uri): ByteArray? =
        try {
            context.contentResolver.openInputStream(source)?.use { it.readBytes() }
        } catch (_: Exception) {
            null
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
        try {
            context.contentResolver.delete(destination, null, null) > 0
        } catch (_: Exception) {
            false
        }

    private fun copyThroughTemporary(
        temporary: File,
        destination: Uri,
        bytes: ByteArray,
    ): WriteOutcome =
        try {
            if (stageTemporary(temporary, bytes)) {
                copyToDestination(temporary, destination)
            } else {
                WriteOutcome.COPY_FAILED
            }
        } finally {
            discard(temporary)
        }

    private fun stageTemporary(
        temporary: File,
        bytes: ByteArray,
    ): Boolean =
        try {
            writeTemporary(temporary, bytes)
            true
        } catch (_: Exception) {
            false
        }

    private fun copyToDestination(
        temporary: File,
        destination: Uri,
    ): WriteOutcome {
        val output = openDestination(destination) ?: return WriteOutcome.COPY_FAILED
        return try {
            output.use { stream -> temporary.inputStream().use { it.copyTo(stream) } }
            WriteOutcome.WRITTEN
        } catch (_: Exception) {
            delete(destination)
            WriteOutcome.COPY_FAILED
        }
    }

    private fun openDestination(destination: Uri): OutputStream? =
        try {
            context.contentResolver.openOutputStream(destination, WRITE_TRUNCATE)
        } catch (_: Exception) {
            null
        }

    private fun discard(temporary: File) {
        try {
            temporary.delete()
        } catch (_: Exception) {
            return
        }
    }

    private fun writeDirect(
        destination: Uri,
        bytes: ByteArray,
    ): WriteOutcome =
        try {
            val output = context.contentResolver.openOutputStream(destination, WRITE_TRUNCATE)
            if (output == null) {
                WriteOutcome.DIRECT_WRITE_FAILED
            } else {
                output.use { it.write(bytes) }
                if (verify(destination, bytes)) WriteOutcome.WRITTEN else WriteOutcome.DIRECT_WRITE_FAILED
            }
        } catch (_: Exception) {
            WriteOutcome.DIRECT_WRITE_FAILED
        }

    private fun verify(
        destination: Uri,
        bytes: ByteArray,
    ): Boolean =
        try {
            context.contentResolver
                .openInputStream(destination)
                ?.use { it.readBytes() }
                ?.contentEquals(bytes) ?: false
        } catch (_: Exception) {
            false
        }

    private fun createTemporaryFile(): File? =
        try {
            File.createTempFile(TEMPORARY_PREFIX, TEMPORARY_SUFFIX, temporaryDirectory)
        } catch (_: Exception) {
            null
        }

    private companion object {
        const val TEMPORARY_PREFIX = "riffs-backup-"
        const val TEMPORARY_SUFFIX = ".json"
        const val WRITE_TRUNCATE = "wt"
    }
}
