// SPDX-License-Identifier: AGPL-3.0-or-later

package io.github.creativedean.riffs.reminders

internal const val MAX_LINK_NAME_LENGTH = 48

/**
 * What names an item on screen and in a notification: the [title] the user wrote, or else the link,
 * cut to [MAX_LINK_NAME_LENGTH] characters but never inside its host (docs/ui-copy.md §4).
 */
internal fun itemName(
    title: String?,
    url: String,
): String = title?.takeIf { it.isNotBlank() } ?: truncatedLink(url)

private fun truncatedLink(url: String): String {
    if (url.length <= MAX_LINK_NAME_LENGTH) return url
    val authority = url.indexOf("://") + "://".length
    val hostEnd = url.indexOfAny(charArrayOf('/', '?', '#'), authority).takeIf { it >= 0 } ?: url.length
    val shown = maxOf(MAX_LINK_NAME_LENGTH - 1, hostEnd)
    return if (shown >= url.length) url else url.take(shown) + "…"
}
