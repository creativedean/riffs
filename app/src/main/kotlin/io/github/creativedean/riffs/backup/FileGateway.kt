// SPDX-License-Identifier: AGPL-3.0-or-later

package io.github.creativedean.riffs.backup

/**
 * Where a backup file lives, as the opaque text of the location the user picked. The domain never
 * parses it; the Android adapter turns it into a `content://` URI.
 */
@JvmInline
internal value class FileLocation(
    val value: String,
)

/**
 * The Storage Access Framework seam. The real adapter writes a temporary file, copies it to the
 * chosen URI and deletes the temporary file; the in-memory fake in tests drives the outcomes.
 */
internal interface FileGateway {
    fun read(source: FileLocation): ByteArray?

    fun write(
        destination: FileLocation,
        bytes: ByteArray,
    ): WriteOutcome

    fun delete(destination: FileLocation): Boolean
}

internal sealed interface WriteOutcome {
    data object Written : WriteOutcome

    data class Failed(
        val destinationTouched: Boolean,
    ) : WriteOutcome
}
