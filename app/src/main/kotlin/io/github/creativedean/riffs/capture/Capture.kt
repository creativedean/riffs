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

/**
 * Turns typed text into a validated link: scheme and size checks, the supported-service list and the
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

    /** Null when [url] is not an absolute `http(s)` URL with a host, or is above the 64 KiB cap. */
    private fun parse(url: String): URI? {
        val uri =
            if (url.toByteArray(Charsets.UTF_8).size > MAX_LINK_BYTES) {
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

    private fun isSupported(host: String): Boolean =
        SUPPORTED_APEXES.any { host == it || host.endsWith(".$it") } ||
            (host.startsWith(AMAZON_MUSIC_PREFIX) && host.length > AMAZON_MUSIC_PREFIX.length)

    private fun isNavigationPath(path: String): Boolean =
        path.isEmpty() ||
            path in NAVIGATION_PATHS ||
            NAVIGATION_PREFIXES.any { path.startsWith(it) }

    private companion object {
        const val AMAZON_MUSIC_PREFIX = "music.amazon."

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
