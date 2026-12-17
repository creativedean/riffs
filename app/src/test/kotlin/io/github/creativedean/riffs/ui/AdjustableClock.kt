// SPDX-License-Identifier: AGPL-3.0-or-later

package io.github.creativedean.riffs.ui

import java.time.Clock
import java.time.Instant
import java.time.ZoneId

/** A test clock that only moves when the test says so. */
internal class AdjustableClock(
    var now: Instant,
    private val zone: ZoneId,
) : Clock() {
    override fun getZone(): ZoneId = zone

    override fun withZone(zone: ZoneId): Clock = AdjustableClock(now, zone)

    override fun instant(): Instant = now
}
