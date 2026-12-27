// SPDX-License-Identifier: AGPL-3.0-or-later

package io.github.creativedean.riffs

import java.time.ZoneId

/** Source of the device's current zone; injected so a time-zone change can be tested (ADR 0007). */
internal fun interface TimeZoneSource {
    fun current(): ZoneId
}

/** The zone the device is in right now: read on every call, so it follows a change of zone. */
internal object SystemTimeZone : TimeZoneSource {
    override fun current(): ZoneId = ZoneId.systemDefault()
}
