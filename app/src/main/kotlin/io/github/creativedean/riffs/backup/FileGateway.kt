// SPDX-License-Identifier: AGPL-3.0-or-later

package io.github.creativedean.riffs.backup

import android.net.Uri
import java.io.ByteArrayOutputStream
import java.io.InputStream

/**
 * The Storage Access Framework seam. The real adapter writes a temporary file, copies it to the
 * chosen URI and deletes the temporary file; the in-memory fake in tests drives the outcomes.
 */
internal interface FileGateway {
    /** Reads at most [limit] bytes, so an oversized document is never buffered whole. */
    fun read(
        source: Uri,
        limit: Int,
    ): ReadOutcome

    fun write(
        destination: Uri,
        bytes: ByteArray,
    ): WriteOutcome

    fun delete(destination: Uri): Boolean
}

internal sealed interface ReadOutcome {
    class Content(
        val bytes: ByteArray,
    ) : ReadOutcome

    data object TooLarge : ReadOutcome

    data object Failed : ReadOutcome
}

internal enum class WriteOutcome {
    WRITTEN,
    COPY_FAILED,
    DIRECT_WRITE_FAILED,
}

/**
 * Reads up to [limit] bytes and stops as soon as one more byte arrives, so a document above the
 * limit is rejected without being fully buffered (docs/api.md §1).
 */
internal fun InputStream.readBounded(limit: Int): ReadOutcome {
    val output = ByteArrayOutputStream()
    val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
    var remaining = limit
    while (true) {
        val request = if (remaining < buffer.size) remaining + 1 else buffer.size
        val count = read(buffer, 0, request)
        if (count == -1) return ReadOutcome.Content(output.toByteArray())
        if (count > remaining) return ReadOutcome.TooLarge
        output.write(buffer, 0, count)
        remaining -= count
    }
}
