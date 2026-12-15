// SPDX-License-Identifier: AGPL-3.0-or-later

package io.github.creativedean.riffs.capture

import io.github.creativedean.riffs.reminders.Reminders

/** Finds the saved item a typed link duplicates, for the non-blocking warning (PRD FR-CAP-006). */
internal class Duplicates(
    private val capture: Capture,
    private val reminders: Reminders,
) {
    /**
     * The id of the oldest saved item whose link is the same as [url] under [Capture.isSameLink], or null.
     * An edit passes its own item as [excludingItemId], so keeping the link never warns.
     */
    suspend fun find(
        url: String,
        excludingItemId: String? = null,
    ): String? =
        reminders
            .savedLinks()
            .firstOrNull { it.id != excludingItemId && capture.isSameLink(it.url, url) }
            ?.id
}
