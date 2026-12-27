// SPDX-License-Identifier: AGPL-3.0-or-later

package io.github.creativedean.riffs.notification

import com.google.common.truth.Truth.assertThat
import org.junit.Test

class NotificationContentTest {
    @Test
    fun a_short_link_is_the_title_as_it_is() {
        assertThat(notificationTitle("https://open.spotify.com/track/1")).isEqualTo("https://open.spotify.com/track/1")
    }

    @Test
    fun a_link_of_exactly_the_limit_is_not_cut() {
        val url = "https://a.example/" + "x".repeat(MAX_TITLE_LENGTH - "https://a.example/".length)

        assertThat(notificationTitle(url)).isEqualTo(url)
    }

    @Test
    fun a_long_link_is_cut_to_the_limit_with_an_ellipsis() {
        val title = notificationTitle("https://open.spotify.com/track/" + "x".repeat(200))

        assertThat(title).hasLength(MAX_TITLE_LENGTH)
        assertThat(title).endsWith("…")
        assertThat(title).startsWith("https://open.spotify.com/track/")
    }
}
