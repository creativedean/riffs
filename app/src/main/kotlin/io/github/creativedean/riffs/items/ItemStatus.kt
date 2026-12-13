// SPDX-License-Identifier: AGPL-3.0-or-later

package io.github.creativedean.riffs.items

/** Lifecycle of an item. The stored value is declared explicitly, so renaming an entry never changes it. */
internal enum class ItemStatus(
    val stored: String,
) {
    ACTIVE("active"),
    COMPLETED("completed"),
    ;

    companion object {
        fun fromStored(value: String): ItemStatus =
            entries.firstOrNull { it.stored == value }
                ?: throw IllegalArgumentException("Unknown stored item status: $value")
    }
}
