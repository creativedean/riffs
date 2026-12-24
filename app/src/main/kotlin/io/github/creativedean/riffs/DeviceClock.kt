// SPDX-License-Identifier: AGPL-3.0-or-later

package io.github.creativedean.riffs

import java.time.Clock
import java.time.Instant
import java.time.ZoneId

/**
 * The device clock in the zone the device is in now. `Clock.systemDefaultZone()` keeps the zone of
 * the moment it was built, so a process that lived through a time-zone change would go on reading the
 * old one (ADR 0007).
 */
internal class DeviceClock(
    private val zones: TimeZoneSource,
    private val base: Clock = Clock.systemUTC(),
) : Clock() {
    override fun getZone(): ZoneId = zones.current()

    override fun withZone(zone: ZoneId): Clock = base.withZone(zone)

    override fun instant(): Instant = base.instant()
}
