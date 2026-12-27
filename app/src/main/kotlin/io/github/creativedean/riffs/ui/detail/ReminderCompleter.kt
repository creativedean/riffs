// SPDX-License-Identifier: AGPL-3.0-or-later

package io.github.creativedean.riffs.ui.detail

/** Completes the current occurrence; false when there was none left to complete. */
internal fun interface ReminderCompleter {
    suspend fun complete(itemId: String): Boolean
}
