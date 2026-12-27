// SPDX-License-Identifier: AGPL-3.0-or-later

package io.github.creativedean.riffs.notification

/** The most characters of a link shown as the notification title before it is cut. */
internal const val MAX_TITLE_LENGTH = 60

/**
 * The title of a notification: the link, cut with an ellipsis when it is long, until items carry a
 * title (P1; FR-NOT-002). The link is the only identifying text on the unlocked screen.
 */
internal fun notificationTitle(url: String): String =
    if (url.length <= MAX_TITLE_LENGTH) url else url.take(MAX_TITLE_LENGTH - 1) + "…"
