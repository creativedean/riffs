// SPDX-License-Identifier: AGPL-3.0-or-later

package io.github.creativedean.riffs.notification

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import io.github.creativedean.riffs.MainActivity
import io.github.creativedean.riffs.R
import io.github.creativedean.riffs.reminders.AgendaEntry

/** The id of the one channel the application owns (FR-NOT-006). */
internal const val CHANNEL_ID = "reminders"

/**
 * The Android adapter of [Notifier]. The `reminders` channel has default importance and is private
 * on the lock screen, where the public version carries no title (D-020). The notification is
 * identified by the item, so a second post for the same item replaces the first instead of adding
 * one (FR-NOT-008).
 */
internal class Notifications(
    private val context: Context,
) : Notifier {
    private val manager = context.getSystemService(NotificationManager::class.java)

    override fun post(entry: AgendaEntry): Boolean {
        if (!manager.areNotificationsEnabled()) return false
        ensureChannel()
        manager.notify(entry.itemId, NOTIFICATION_ID, build(entry))
        return true
    }

    override fun dismiss(itemId: String) = manager.cancel(itemId, NOTIFICATION_ID)

    private fun ensureChannel() {
        val channel =
            NotificationChannel(
                CHANNEL_ID,
                context.getString(R.string.channel_reminders_name),
                NotificationManager.IMPORTANCE_DEFAULT,
            ).apply {
                description = context.getString(R.string.channel_reminders_description)
                lockscreenVisibility = Notification.VISIBILITY_PRIVATE
            }
        manager.createNotificationChannel(channel)
    }

    private fun build(entry: AgendaEntry): Notification {
        val public =
            Notification
                .Builder(context, CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_notification)
                .setContentText(context.getString(R.string.notification_public))
                .build()
        return Notification
            .Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(notificationTitle(entry.url))
            .setContentText(context.getString(R.string.notification_message))
            .setVisibility(Notification.VISIBILITY_PRIVATE)
            .setPublicVersion(public)
            .setContentIntent(openApp())
            .setAutoCancel(true)
            .build()
    }

    private fun openApp(): PendingIntent =
        PendingIntent.getActivity(
            context,
            0,
            Intent(
                context,
                MainActivity::class.java,
            ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

    private companion object {
        const val NOTIFICATION_ID = 1
    }
}
