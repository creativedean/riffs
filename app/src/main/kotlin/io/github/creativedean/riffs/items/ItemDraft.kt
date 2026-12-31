// SPDX-License-Identifier: AGPL-3.0-or-later

package io.github.creativedean.riffs.items

/** What the user gives about an item: the link and the optional fields. */
internal data class ItemDraft(
    val url: String,
    val details: ItemDetails = ItemDetails(),
)

/** The optional fields the user writes about an item (FR-CAP-004, FR-CAP-005); null is "not given". */
internal data class ItemDetails(
    val title: String? = null,
    val contentType: ContentType? = null,
    val notes: String? = null,
) {
    /** As a form saves it: no surrounding spaces, and a blank field is absent. */
    fun trimmed(): ItemDetails = copy(title = title.trimmedOrNull(), notes = notes.trimmedOrNull())

    private fun String?.trimmedOrNull(): String? = this?.trim()?.ifEmpty { null }
}
