// SPDX-License-Identifier: AGPL-3.0-or-later

package io.github.creativedean.riffs.ui

import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import java.time.Clock

/**
 * Emits once on collection and again at every minute boundary of [clock]. Screens recompute what
 * depends on the time of day (overdue, today, tomorrow) on each tick, so a boundary crossed while
 * the screen stays open shows within a minute, without a change in the stored data.
 */
internal fun minuteTicks(clock: Clock): Flow<Unit> =
    flow {
        while (true) {
            emit(Unit)
            delay(MINUTE_MS - clock.millis() % MINUTE_MS)
        }
    }

private const val MINUTE_MS = 60_000L
