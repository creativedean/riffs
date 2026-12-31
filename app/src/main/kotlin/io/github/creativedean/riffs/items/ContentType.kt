// SPDX-License-Identifier: AGPL-3.0-or-later

package io.github.creativedean.riffs.items

/** What the link points to (FR-CAP-004); [stored] is the value in the database and in the backup. */
internal enum class ContentType(
    val stored: String,
) {
    MUSIC("music"),
    ALBUM("album"),
    PLAYLIST("playlist"),
    OTHER("other"),
    ;

    companion object {
        fun fromStored(value: String): ContentType =
            requireNotNull(entries.firstOrNull { it.stored == value }) { "contentType" }
    }
}
