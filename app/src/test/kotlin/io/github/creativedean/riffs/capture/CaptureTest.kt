// SPDX-License-Identifier: AGPL-3.0-or-later

package io.github.creativedean.riffs.capture

import com.google.common.truth.Truth.assertThat
import org.junit.Test

class CaptureTest {
    private val capture = Capture()

    @Test
    fun every_listed_apex_and_subdomain_is_accepted_without_a_prompt() {
        val hosts =
            listOf(
                "open.spotify.com",
                "spotify.link",
                "music.apple.com",
                "itunes.apple.com",
                "geo.itunes.apple.com",
                "youtube.com",
                "music.youtube.com",
                "youtu.be",
                "bandcamp.com",
                "artist.bandcamp.com",
                "soundcloud.com",
                "on.soundcloud.com",
                "deezer.com",
                "www.deezer.com",
                "deezer.page.link",
                "tidal.com",
                "listen.tidal.com",
                "music.amazon.com",
                "music.amazon.co.uk",
                "music.amazon.de",
                "music.amazon.fr",
                "music.amazon.es",
                "music.amazon.it",
                "music.amazon.co.jp",
                "music.amazon.in",
                "music.amazon.com.br",
                "music.amazon.com.mx",
                "music.amazon.com.au",
                "music.amazon.ca",
                "music.amazon.nl",
                "music.amazon.se",
                "music.amazon.pl",
                "music.amazon.com.tr",
                "music.amazon.ae",
                "music.amazon.sg",
                "mixcloud.com",
                "www.mixcloud.com",
            )

        hosts.forEach { host ->
            val url = "https://$host/track/1"
            assertThat(capture.validate(url)).isEqualTo(CaptureResult.Accepted(url, navigationWarning = false))
        }
    }

    @Test
    fun the_host_comparison_ignores_case() {
        val url = "HTTPS://Open.Spotify.COM/track/1"

        assertThat(capture.validate(url)).isEqualTo(CaptureResult.Accepted(url, navigationWarning = false))
    }

    @Test
    fun surrounding_whitespace_is_trimmed() {
        val result = capture.validate("  https://open.spotify.com/track/1\n")

        assertThat(result)
            .isEqualTo(CaptureResult.Accepted("https://open.spotify.com/track/1", navigationWarning = false))
    }

    @Test
    fun an_unknown_host_needs_confirmation_every_time() {
        val url = "https://example.com/song"

        val first = capture.validate(url)
        val second = capture.validate(url)

        assertThat(first).isEqualTo(CaptureResult.NeedsDomainConfirmation(url))
        assertThat(second).isEqualTo(CaptureResult.NeedsDomainConfirmation(url))
        assertThat((first as CaptureResult.NeedsDomainConfirmation).host).isEqualTo("example.com")
    }

    @Test
    fun a_confirmed_unknown_host_is_accepted() {
        val url = "https://example.com/song"

        assertThat(capture.validate(url, allowUnknownDomain = true))
            .isEqualTo(CaptureResult.Accepted(url, navigationWarning = false))
    }

    @Test
    fun amazon_hosts_other_than_music_amazon_need_confirmation() {
        val url = "https://www.amazon.com/music/player"

        assertThat(capture.validate(url)).isEqualTo(CaptureResult.NeedsDomainConfirmation(url))
    }

    @Test
    fun a_look_alike_host_does_not_match_the_allow_list() {
        listOf(
            "https://notspotify.link/x",
            "https://open.spotify.com.evil.example/x",
            "https://open.spotify.com@evil.example/x",
            "https://music.amazon.evil.example/x",
        ).forEach { url ->
            assertThat(capture.validate(url)).isInstanceOf(CaptureResult.NeedsDomainConfirmation::class.java)
        }
    }

    @Test
    fun a_navigation_path_is_accepted_with_a_warning() {
        listOf(
            "https://open.spotify.com",
            "https://open.spotify.com/",
            "https://www.youtube.com/home",
            "https://www.youtube.com/feed",
            "https://www.youtube.com/search?q=riff",
            "https://www.youtube.com/results?search_query=riff",
            "https://bandcamp.com/search/albums",
            "https://soundcloud.com/results/all",
        ).forEach { url ->
            assertThat(capture.validate(url)).isEqualTo(CaptureResult.Accepted(url, navigationWarning = true))
        }
    }

    @Test
    fun a_content_path_has_no_navigation_warning() {
        val url = "https://www.youtube.com/watch?v=abc"

        assertThat(capture.validate(url)).isEqualTo(CaptureResult.Accepted(url, navigationWarning = false))
    }

    @Test
    fun an_unknown_host_on_a_navigation_path_warns_after_confirmation() {
        val url = "https://example.com/"

        assertThat(capture.validate(url, allowUnknownDomain = true))
            .isEqualTo(CaptureResult.Accepted(url, navigationWarning = true))
    }

    @Test
    fun text_that_is_not_an_http_url_is_rejected_with_invalid_url() {
        listOf(
            "not a link",
            "open.spotify.com/track/1",
            "check this https://open.spotify.com/track/1",
            "javascript:alert(1)",
            "mailto:someone@example.com",
            "ftp://open.spotify.com/track/1",
            "https://",
            "https:///track/1",
            "",
            "   ",
        ).forEach { raw ->
            assertThat(capture.validate(raw)).isEqualTo(CaptureResult.Rejected(UrlError.InvalidUrl))
        }
    }

    @Test
    fun a_rejected_url_stays_rejected_even_when_unknown_domains_are_allowed() {
        assertThat(capture.validate("javascript:alert(1)", allowUnknownDomain = true))
            .isEqualTo(CaptureResult.Rejected(UrlError.InvalidUrl))
    }

    @Test
    fun a_link_of_exactly_64_kib_is_accepted_and_one_byte_more_is_rejected() {
        val prefix = "https://open.spotify.com/track/"
        val atCap = prefix + "a".repeat(MAX_LINK_BYTES - prefix.length)
        val overCap = atCap + "a"

        assertThat(capture.validate(atCap)).isEqualTo(CaptureResult.Accepted(atCap, navigationWarning = false))
        assertThat(capture.validate(overCap)).isEqualTo(CaptureResult.Rejected(UrlError.InvalidUrl))
    }

    @Test
    fun the_cap_counts_bytes_not_characters() {
        val prefix = "https://open.spotify.com/track/"
        // 'ã' is two bytes in UTF-8, so this stays under 64 KiB in characters but not in bytes.
        val overInBytes = prefix + "ã".repeat(MAX_LINK_BYTES / 2)

        assertThat(capture.validate(overInBytes)).isEqualTo(CaptureResult.Rejected(UrlError.InvalidUrl))
    }

    @Test
    fun links_that_differ_only_in_spaces_and_scheme_and_host_case_are_the_same_link() {
        val saved = "https://open.spotify.com/track/1?si=abc#t=1"

        assertThat(capture.isSameLink(saved, "  HTTPS://Open.Spotify.COM/track/1?si=abc#t=1\n")).isTrue()
        assertThat(capture.isSameLink(saved, saved)).isTrue()
    }

    @Test
    fun the_path_the_parameters_and_the_fragment_keep_their_case_and_make_links_different() {
        val saved = "https://open.spotify.com/track/AbC?si=abc#t=1"

        assertThat(capture.isSameLink(saved, "https://open.spotify.com/track/abc?si=abc#t=1")).isFalse()
        assertThat(capture.isSameLink(saved, "https://open.spotify.com/track/AbC?si=ABC#t=1")).isFalse()
        assertThat(capture.isSameLink(saved, "https://open.spotify.com/track/AbC?si=abc#t=2")).isFalse()
        assertThat(capture.isSameLink(saved, "https://open.spotify.com/track/AbC?si=abc")).isFalse()
        assertThat(capture.isSameLink(saved, "https://open.spotify.com/track/AbC/?si=abc#t=1")).isFalse()
    }

    @Test
    fun tracking_parameters_are_not_removed_and_a_different_scheme_is_a_different_link() {
        val plain = "https://open.spotify.com/track/1"

        assertThat(capture.isSameLink(plain, "$plain?utm_source=share")).isFalse()
        assertThat(capture.isSameLink(plain, "http://open.spotify.com/track/1")).isFalse()
    }

    @Test
    fun text_that_is_not_a_link_is_only_the_same_as_itself_without_spaces() {
        assertThat(capture.isSameLink("not a link", " not a link ")).isTrue()
        assertThat(capture.isSameLink("not a link", "NOT A LINK")).isFalse()
    }

    @Test
    fun the_error_code_is_the_stable_ui_copy_key() {
        assertThat(UrlError.InvalidUrl.code).isEqualTo("invalid_url")
    }
}
