// SPDX-License-Identifier: AGPL-3.0-or-later

package io.github.creativedean.riffs.ui

import androidx.annotation.StringRes
import io.github.creativedean.riffs.R
import io.github.creativedean.riffs.items.ContentType

@StringRes
internal fun ContentType.label(): Int =
    when (this) {
        ContentType.MUSIC -> R.string.content_type_music
        ContentType.ALBUM -> R.string.content_type_album
        ContentType.PLAYLIST -> R.string.content_type_playlist
        ContentType.OTHER -> R.string.content_type_other
    }
