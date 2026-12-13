// SPDX-License-Identifier: AGPL-3.0-or-later

package io.github.creativedean.riffs

import java.util.UUID

/** Source of stable identifiers; injected so tests can use a deterministic sequence. */
internal fun interface IdGenerator {
    fun newId(): String
}

/** UUID v4, the identifier format stored by every entity (docs/data-model.md §2). */
internal object UuidV4 : IdGenerator {
    override fun newId(): String = UUID.randomUUID().toString()
}
