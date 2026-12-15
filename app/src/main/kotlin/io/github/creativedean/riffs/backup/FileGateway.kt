// SPDX-License-Identifier: AGPL-3.0-or-later

package io.github.creativedean.riffs.backup

import android.net.Uri

/**
 * The Storage Access Framework seam. The real adapter writes a temporary file, copies it to the
 * chosen URI and deletes the temporary file; the in-memory fake in tests drives the outcomes.
 */
internal interface FileGateway {
    fun read(source: Uri): ByteArray?

    fun write(
        destination: Uri,
        bytes: ByteArray,
    ): WriteOutcome

    fun delete(destination: Uri): Boolean
}

internal sealed interface WriteOutcome {
    data object Written : WriteOutcome

    data class Failed(
        val destinationTouched: Boolean,
    ) : WriteOutcome
}
