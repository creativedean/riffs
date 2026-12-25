// SPDX-License-Identifier: AGPL-3.0-or-later

package io.github.creativedean.riffs.notification

import io.github.creativedean.riffs.reminders.AgendaEntry

/** The seam over the platform notification (docs/ARCHITECTURE.md, `notification`). */
internal interface Notifier {
    /** Presents the notification for [entry]; false when the system would not show it. */
    fun post(entry: AgendaEntry): Boolean

    /** Whether the system would show a notification right now: false when the user has them off. */
    fun canPost(): Boolean

    /** Removes the item's notification, if shown. */
    fun dismiss(itemId: String)

    /** Removes every notification shown, for when the local data is deleted. */
    fun dismissAll()
}
