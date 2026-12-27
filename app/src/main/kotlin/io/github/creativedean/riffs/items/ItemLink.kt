// SPDX-License-Identifier: AGPL-3.0-or-later

package io.github.creativedean.riffs.items

/** The id and link of a saved item: the read model of the duplicate comparison, not a table. */
internal data class ItemLink(
    val id: String,
    val url: String,
)
