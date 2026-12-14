// SPDX-License-Identifier: AGPL-3.0-or-later

package io.github.creativedean.riffs.ui.detail

/**
 * Removes a reminder with its item. It returns false when the item was already gone and throws when
 * the storage fails; the detail leaves the screen once the item stops existing.
 */
internal fun interface ReminderDeleter {
    suspend fun delete(itemId: String): Boolean
}
