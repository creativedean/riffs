// SPDX-License-Identifier: AGPL-3.0-or-later

package io.github.creativedean.riffs.recurrence

/** The failure value of [Recurrence.next] for a rule outside what the MVP supports; it is never thrown. */
internal class InvalidRecurrenceRule(
    val rule: RecurrenceRule,
) : IllegalArgumentException("Unsupported recurrence interval ${rule.interval}")
