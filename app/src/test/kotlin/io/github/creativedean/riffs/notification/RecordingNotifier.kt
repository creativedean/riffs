// SPDX-License-Identifier: AGPL-3.0-or-later

package io.github.creativedean.riffs.notification

import io.github.creativedean.riffs.reminders.AgendaEntry

/** The fake behind the [Notifier] seam: records what was presented and dismissed, in order. */
internal class RecordingNotifier(
    private val log: MutableList<String> = mutableListOf(),
) : Notifier {
    val posted = mutableListOf<AgendaEntry>()
    val dismissed = mutableListOf<String>()
    var accepts = true

    /** What [canPost] answers: whether the user has notifications on. */
    var enabled = true

    /** When set, [post] throws it, as a platform failure would. */
    var failure: Exception? = null

    override fun post(entry: AgendaEntry): Boolean {
        log += "post:${entry.itemId}"
        failure?.let { throw it }
        if (accepts) posted += entry
        return accepts
    }

    override fun canPost(): Boolean = enabled

    override fun dismiss(itemId: String) {
        log += "dismiss:$itemId"
        dismissed += itemId
    }

    override fun dismissAll() {
        log += "dismissAll"
    }
}
