// SPDX-License-Identifier: AGPL-3.0-or-later

package io.github.creativedean.riffs.ui.postpone

import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime

/** What the postpone screen asks of its host; the user's intents only. */
internal class PostponeCallbacks(
    val onChoose: (LocalDateTime) -> Unit,
    val onPick: () -> Unit,
    val onDateChange: (LocalDate?) -> Unit,
    val onTimeChange: (LocalTime) -> Unit,
    val onConfirm: () -> Unit,
    val onCancel: () -> Unit,
)
