// SPDX-License-Identifier: AGPL-3.0-or-later

package io.github.creativedean.riffs.reminders

import com.google.common.truth.Truth.assertThat
import org.junit.Test

class ItemNameTest {
    @Test
    fun the_name_the_user_wrote_wins_over_the_link_and_is_not_cut() {
        val name = "n".repeat(MAX_LINK_NAME_LENGTH + 1)

        assertThat(itemName(name, "https://open.spotify.com/track/1")).isEqualTo(name)
    }

    @Test
    fun without_a_name_a_short_link_is_shown_as_it_is() {
        assertThat(itemName(null, "https://open.spotify.com/track/1")).isEqualTo("https://open.spotify.com/track/1")
        assertThat(itemName(" ", "https://open.spotify.com/track/1")).isEqualTo("https://open.spotify.com/track/1")
    }

    @Test
    fun a_long_link_is_cut_to_the_limit_with_an_ellipsis() {
        val shown = itemName(null, "https://open.spotify.com/track/" + "x".repeat(200))

        assertThat(shown).hasLength(MAX_LINK_NAME_LENGTH)
        assertThat(shown).endsWith("…")
        assertThat(shown).startsWith("https://open.spotify.com/track/")
    }

    @Test
    fun the_host_stays_visible_even_when_it_is_longer_than_the_limit() {
        val origin = "https://" + "sub.".repeat(12) + "example.com"

        assertThat(itemName(null, "$origin/album/1")).isEqualTo("$origin…")
    }
}
