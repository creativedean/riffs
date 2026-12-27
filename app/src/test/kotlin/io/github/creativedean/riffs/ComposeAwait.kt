// SPDX-License-Identifier: AGPL-3.0-or-later

package io.github.creativedean.riffs

import androidx.compose.ui.test.junit4.ComposeTestRule
import androidx.compose.ui.test.onAllNodesWithText

private const val AWAIT_TIMEOUT_MS = 5_000L

/** Waits until some node shows [text]: the screens load from the database off the main thread. */
internal fun ComposeTestRule.awaitText(text: String) {
    waitUntil(AWAIT_TIMEOUT_MS) { onAllNodesWithText(text).fetchSemanticsNodes().isNotEmpty() }
}
