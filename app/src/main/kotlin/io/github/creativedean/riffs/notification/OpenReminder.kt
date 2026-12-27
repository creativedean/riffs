// SPDX-License-Identifier: AGPL-3.0-or-later

package io.github.creativedean.riffs.notification

import android.content.Context
import android.content.Intent
import android.net.Uri
import io.github.creativedean.riffs.MainActivity

/** The extra by which a tapped notification names the reminder the launcher activity opens. */
internal const val EXTRA_OPEN_ITEM_ID = "io.github.creativedean.riffs.extra.OPEN_ITEM_ID"

/** The longest item id the launcher activity accepts; ids are UUIDs, so anything longer is not ours. */
internal const val MAX_ITEM_ID_LENGTH = 64

/**
 * The intent behind a notification tap: an explicit one to [MainActivity], identified by the item in
 * its data, so two notifications never share a `PendingIntent` (docs/security.md §3).
 */
internal fun openReminderIntent(
    context: Context,
    itemId: String,
): Intent =
    Intent(context, MainActivity::class.java)
        .setData(
            Uri
                .Builder()
                .scheme("riffs")
                .authority("reminder")
                .appendPath(itemId)
                .build(),
        ).putExtra(EXTRA_OPEN_ITEM_ID, itemId)
        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)

/**
 * The reminder a launch intent asks to open, or null. The launcher activity is exported, so any app
 * can send it an extra: it is trusted only as far as being a non-blank id of bounded length without
 * control characters. Whether the item exists is decided by the detail, which leaves when it does not.
 */
internal fun openItemIdOf(intent: Intent?): String? =
    intent
        ?.getStringExtra(EXTRA_OPEN_ITEM_ID)
        ?.takeIf { it.isNotBlank() && it.length <= MAX_ITEM_ID_LENGTH && it.none(Char::isISOControl) }
