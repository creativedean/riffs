// SPDX-License-Identifier: AGPL-3.0-or-later

package io.github.creativedean.riffs.ui.detail

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import androidx.core.net.toUri

/** What happened when the saved link was handed to Android. */
internal enum class OpenOutcome {
    OPENED,

    /** No application accepted the link, or Android refused to start it. */
    FAILED,
}

/** Hands a saved link to Android; the detail never touches `android.*` itself (docs/ARCHITECTURE.md, `ui`). */
internal fun interface ContentOpener {
    fun open(url: String): OpenOutcome
}

/**
 * Opens the link through `ACTION_VIEW`, so the matching application or the browser handles it. The
 * link is the one stored for the item and was validated on creation; it is passed as data and
 * nothing else is attached to the intent.
 */
internal class AndroidContentOpener(
    private val context: Context,
) : ContentOpener {
    override fun open(url: String): OpenOutcome =
        try {
            context.startActivity(
                Intent(Intent.ACTION_VIEW, url.toUri()).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
            )
            OpenOutcome.OPENED
        } catch (_: ActivityNotFoundException) {
            OpenOutcome.FAILED
        } catch (_: SecurityException) {
            OpenOutcome.FAILED
        }
}
