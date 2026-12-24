// SPDX-License-Identifier: AGPL-3.0-or-later

package io.github.creativedean.riffs.capture

import com.google.common.truth.Truth.assertThat
import org.junit.Test

class SharedContentTest {
    private val capture = Capture()
    private val track = "https://open.spotify.com/track/1"

    private fun extract(
        text: String?,
        html: String? = null,
    ) = capture.extract(text, html) { it.removePrefix("<p>").removeSuffix("</p>") }

    @Test
    fun an_isolated_link_is_taken_with_its_parameters() {
        val url = "$track?si=abc&utm_source=share#t=10"

        assertThat(extract(url)).isEqualTo(SharedContent.Link(url))
    }

    @Test
    fun the_first_http_link_of_a_text_is_taken() {
        val shared = "Ouve isto: ftp://x.pt HTTP://youtu.be/a e $track"

        assertThat(extract(shared)).isEqualTo(SharedContent.Link("HTTP://youtu.be/a"))
    }

    @Test
    fun trailing_punctuation_is_not_part_of_the_link() {
        assertThat(extract("(vê $track).,;:!?)]}")).isEqualTo(SharedContent.Link(track))
    }

    @Test
    fun a_scheme_with_nothing_after_it_is_not_a_link() {
        assertThat(extract("https://. e $track")).isEqualTo(SharedContent.Link(track))
    }

    @Test
    fun a_link_ends_at_any_space_quote_or_angle_bracket() {
        listOf("\n", " ", "\"", "<", ">").forEach { end ->
            assertThat(extract("$track${end}fim")).isEqualTo(SharedContent.Link(track))
        }
    }

    @Test
    fun the_plain_text_wins_over_the_html() {
        val shared = extract(track, "<p>https://youtu.be/a</p>")

        assertThat(shared).isEqualTo(SharedContent.Link(track))
    }

    @Test
    fun the_decoded_html_is_used_when_there_is_no_plain_text() {
        listOf(null, "  ").forEach { text ->
            assertThat(extract(text, "<p>$track</p>")).isEqualTo(SharedContent.Link(track))
        }
    }

    @Test
    fun text_without_a_link_is_kept_so_the_user_can_correct_it() {
        assertThat(extract("open.spotify.com/track/1")).isEqualTo(SharedContent.NoLink("open.spotify.com/track/1"))
        assertThat(extract(null, "<p>só texto</p>")).isEqualTo(SharedContent.NoLink("só texto"))
        assertThat(extract(null)).isEqualTo(SharedContent.NoLink(""))
    }

    @Test
    fun a_share_above_64_kib_is_rejected() {
        val largest = "$track ".padEnd(MAX_LINK_BYTES, 'a')

        assertThat(extract(largest)).isEqualTo(SharedContent.Link(track))
        assertThat(extract("${largest}a")).isEqualTo(SharedContent.TooLarge)
    }

    @Test
    fun html_above_64_kib_is_rejected_without_being_decoded() {
        val html = "é".repeat(MAX_LINK_BYTES / 2 + 1)

        val shared = capture.extract(null, html) { error("decoded") }

        assertThat(shared).isEqualTo(SharedContent.TooLarge)
    }
}
