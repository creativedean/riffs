// SPDX-License-Identifier: AGPL-3.0-or-later

package io.github.creativedean.riffs.notification

import android.content.Context
import android.content.Intent
import android.provider.Settings

/**
 * `open_settings`: the system page where the user turns this application's notifications back on
 * (FR-NOT-006). It names only this application's package.
 */
internal fun openNotificationSettings(context: Context) {
    context.startActivity(
        Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
            .putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
    )
}
