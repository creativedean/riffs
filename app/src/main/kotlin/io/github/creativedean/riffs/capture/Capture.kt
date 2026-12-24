// SPDX-License-Identifier: AGPL-3.0-or-later

package io.github.creativedean.riffs.capture

import java.net.URI
import java.net.URISyntaxException
import java.util.Locale

/** The Link field and a shared text accept at most 64 KiB (PRD FR-CAP-001). */
internal const val MAX_LINK_BYTES = 64 * 1024

/** A validation failure. The [code] is the stable key of the matching string in `ui-copy.md`. */
internal sealed class UrlError(
    val code: String,
) {
    data object InvalidUrl : UrlError("invalid_url")

    /** The Link field is empty; raised by the form, since [Capture] treats blank text as not a link. */
    data object LinkRequired : UrlError("link_required")
}

internal sealed interface CaptureResult {
    /** [url] may be saved. [navigationWarning] asks the UI for a non-blocking notice. */
    data class Accepted(
        val url: String,
        val navigationWarning: Boolean,
    ) : CaptureResult

    /** The host is outside the supported services; the UI shows it and asks before saving. */
    data class NeedsDomainConfirmation(
        val url: String,
    ) : CaptureResult {
        val host: String get() = URI(url).host.lowercase(Locale.ROOT)
    }

    data class Rejected(
        val error: UrlError,
    ) : CaptureResult
}

/** What a text received from another application holds (PRD FR-CAP-003, D-016). */
internal sealed interface SharedContent {
    data class Link(
        val url: String,
    ) : SharedContent

    /** No link was found: [text] fills the Link field so the user can correct it. */
    data class NoLink(
        val text: String,
    ) : SharedContent

    data object TooLarge : SharedContent
}

private val SHARED_LINK = Regex("""https?://[^\s\p{Z}<>"\uFFFC]+""", RegexOption.IGNORE_CASE)
private const val TRAILING_PUNCTUATION = ".,;:!?)]}"

/**
 * Turns typed or shared text into a validated link: scheme and size checks, the supported-service list and the
 * navigation-path warning (PRD FR-CAP-001 and FR-CAP-007). It owns nothing persisted.
 */
internal class Capture {
    fun validate(
        raw: String,
        allowUnknownDomain: Boolean = false,
    ): CaptureResult {
        val url = raw.trim()
        val uri = parse(url) ?: return CaptureResult.Rejected(UrlError.InvalidUrl)
        val host = uri.host.lowercase(Locale.ROOT)
        return if (isSupported(host) || allowUnknownDomain) {
            CaptureResult.Accepted(url, navigationWarning = isNavigationPath(uri.rawPath.orEmpty()))
        } else {
            CaptureResult.NeedsDomainConfirmation(url)
        }
    }

    /**
     * The first `http(s)` link of a shared text. [text] wins over [html], which is only decoded when
     * there is no text; above 64 KiB neither is read.
     */
    fun extract(
        text: String?,
        html: String?,
        decodeHtml: (String) -> String,
    ): SharedContent {
        val plain = text?.takeUnless { it.isBlank() }
        val source = plain ?: html.orEmpty()
        if (isTooLarge(source)) return SharedContent.TooLarge
        val received = plain ?: decodeHtml(source).trim()
        val url =
            SHARED_LINK
                .findAll(received)
                .map { match -> match.value.trimEnd { it in TRAILING_PUNCTUATION } }
                .firstOrNull { it.substringAfter("://", missingDelimiterValue = "").isNotEmpty() }
        return url?.let { SharedContent.Link(it) } ?: SharedContent.NoLink(received)
    }

    /**
     * True when [saved] and [typed] are the same link for the duplicate warning (PRD FR-CAP-006): spaces
     * around the text and the case of the scheme and the host are ignored; the path, the parameters and
     * the fragment are compared as written, and tracking parameters are not removed.
     */
    fun isSameLink(
        saved: String,
        typed: String,
    ): Boolean = comparisonKey(saved) == comparisonKey(typed)

    private fun comparisonKey(raw: String): String {
        val text = raw.trim()
        val uri =
            try {
                URI(text)
            } catch (_: URISyntaxException) {
                null
            }
        val host = uri?.host
        return if (uri == null || uri.scheme == null || host == null) {
            text
        } else {
            buildString {
                append(uri.scheme.lowercase(Locale.ROOT)).append("://")
                uri.rawUserInfo?.let { append(it).append('@') }
                append(host.lowercase(Locale.ROOT))
                if (uri.port != -1) append(':').append(uri.port)
                append(uri.rawPath.orEmpty())
                uri.rawQuery?.let { append('?').append(it) }
                uri.rawFragment?.let { append('#').append(it) }
            }
        }
    }

    /** Null when [url] is not an absolute `http(s)` URL with a host, or is above the 64 KiB cap. */
    private fun parse(url: String): URI? {
        val uri =
            if (isTooLarge(url)) {
                null
            } else {
                try {
                    URI(url)
                } catch (_: URISyntaxException) {
                    null
                }
            }
        val scheme = uri?.scheme?.lowercase(Locale.ROOT)
        return uri?.takeIf { (scheme == "http" || scheme == "https") && !it.host.isNullOrEmpty() }
    }

    private fun isTooLarge(text: String): Boolean = text.toByteArray(Charsets.UTF_8).size > MAX_LINK_BYTES

    private fun isSupported(host: String): Boolean =
        SUPPORTED_APEXES.any { host == it || host.endsWith(".$it") } ||
            AMAZON_MUSIC_APEXES.any { host == "music.$it" }

    private fun isNavigationPath(path: String): Boolean =
        path.isEmpty() ||
            path in NAVIGATION_PATHS ||
            NAVIGATION_PREFIXES.any { path.startsWith(it) }

    private companion object {
        /** Amazon Music is served per country domain; a look-alike host must not pass by prefix. */
        val AMAZON_MUSIC_APEXES =
            listOf(
                "amazon.com",
                "amazon.co.uk",
                "amazon.de",
                "amazon.fr",
                "amazon.es",
                "amazon.it",
                "amazon.co.jp",
                "amazon.in",
                "amazon.com.br",
                "amazon.com.mx",
                "amazon.com.au",
                "amazon.ca",
                "amazon.nl",
                "amazon.se",
                "amazon.pl",
                "amazon.com.tr",
                "amazon.ae",
                "amazon.sg",
            )

        val SUPPORTED_APEXES =
            listOf(
                "open.spotify.com",
                "spotify.link",
                "music.apple.com",
                "itunes.apple.com",
                "youtube.com",
                "youtu.be",
                "bandcamp.com",
                "soundcloud.com",
                "deezer.com",
                "deezer.page.link",
                "tidal.com",
                "mixcloud.com",
            )

        val NAVIGATION_PATHS = setOf("/", "/home", "/feed", "/search", "/results")
        val NAVIGATION_PREFIXES = listOf("/search/", "/results/")
    }
}
