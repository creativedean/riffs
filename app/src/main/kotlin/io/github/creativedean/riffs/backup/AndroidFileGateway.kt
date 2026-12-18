// SPDX-License-Identifier: AGPL-3.0-or-later

package io.github.creativedean.riffs.backup

import android.content.Context
import android.net.Uri
import kotlinx.coroutines.CancellationException
import java.io.File
import java.io.OutputStream

/**
 * Storage Access Framework adapter for [FileGateway]. It writes a temporary file, copies it to the
 * chosen URI and deletes the temporary file; when a temporary file is unavailable it writes
 * directly and reads the bytes back before claiming success (docs/api.md §4). A failed temporary
 * write or a destination that cannot be opened leaves the existing destination untouched; only a
 * failure after the destination is opened reports it as touched. Platform failures such as a
 * revoked permission are mapped to a failed outcome instead of escaping.
 */
internal class AndroidFileGateway(
    private val context: Context,
    private val temporaryDirectory: File,
    private val writeTemporary: (File, ByteArray) -> Unit = { file, bytes -> file.writeBytes(bytes) },
) : FileGateway {
    override fun read(
        source: FileLocation,
        limit: Int,
    ): ReadOutcome =
        try {
            context.contentResolver.openInputStream(source.toUri())?.use { it.readBounded(limit) }
                ?: ReadOutcome.Failed
        } catch (cancellation: CancellationException) {
            throw cancellation
        } catch (_: Exception) {
            ReadOutcome.Failed
        }

    override fun write(
        destination: FileLocation,
        bytes: ByteArray,
    ): WriteOutcome {
        val temporary = createTemporaryFile()
        return when (temporary) {
            null -> writeDirect(destination, bytes)
            else -> copyThroughTemporary(temporary, destination, bytes)
        }
    }

    override fun delete(destination: FileLocation): Boolean =
        try {
            context.contentResolver.delete(destination.toUri(), null, null) > 0
        } catch (cancellation: CancellationException) {
            throw cancellation
        } catch (_: Exception) {
            false
        }

    private fun copyThroughTemporary(
        temporary: File,
        destination: FileLocation,
        bytes: ByteArray,
    ): WriteOutcome =
        try {
            if (stageTemporary(temporary, bytes)) {
                copyToDestination(temporary, destination)
            } else {
                WriteOutcome.Failed(destinationTouched = false)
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
        } catch (cancellation: CancellationException) {
            throw cancellation
        } catch (_: Exception) {
            false
        }

    private fun copyToDestination(
        temporary: File,
        destination: FileLocation,
    ): WriteOutcome {
        val output = openDestination(destination) ?: return WriteOutcome.Failed(destinationTouched = false)
        return try {
            output.use { stream -> temporary.inputStream().use { it.copyTo(stream) } }
            WriteOutcome.Written
        } catch (cancellation: CancellationException) {
            throw cancellation
        } catch (_: Exception) {
            WriteOutcome.Failed(destinationTouched = true)
        }
    }

    private fun openDestination(destination: FileLocation): OutputStream? =
        try {
            context.contentResolver.openOutputStream(destination.toUri(), WRITE_TRUNCATE)
        } catch (cancellation: CancellationException) {
            throw cancellation
        } catch (_: Exception) {
            null
        }

    private fun discard(temporary: File) {
        try {
            temporary.delete()
        } catch (cancellation: CancellationException) {
            throw cancellation
        } catch (_: Exception) {
            return
        }
    }

    private fun writeDirect(
        destination: FileLocation,
        bytes: ByteArray,
    ): WriteOutcome {
        val output = openDestination(destination) ?: return WriteOutcome.Failed(destinationTouched = false)
        return try {
            output.use { it.write(bytes) }
            if (verify(destination, bytes)) WriteOutcome.Written else WriteOutcome.Failed(destinationTouched = true)
        } catch (cancellation: CancellationException) {
            throw cancellation
        } catch (_: Exception) {
            WriteOutcome.Failed(destinationTouched = true)
        }
    }

    private fun verify(
        destination: FileLocation,
        bytes: ByteArray,
    ): Boolean =
        try {
            context.contentResolver
                .openInputStream(destination.toUri())
                ?.use { it.readBytes() }
                ?.contentEquals(bytes) ?: false
        } catch (cancellation: CancellationException) {
            throw cancellation
        } catch (_: Exception) {
            false
        }

    private fun createTemporaryFile(): File? =
        try {
            File.createTempFile(TEMPORARY_PREFIX, TEMPORARY_SUFFIX, temporaryDirectory)
        } catch (cancellation: CancellationException) {
            throw cancellation
        } catch (_: Exception) {
            null
        }

    private companion object {
        const val TEMPORARY_PREFIX = "riffs-backup-"
        const val TEMPORARY_SUFFIX = ".json"
        const val WRITE_TRUNCATE = "wt"
    }
}

private fun FileLocation.toUri(): Uri = Uri.parse(value)
