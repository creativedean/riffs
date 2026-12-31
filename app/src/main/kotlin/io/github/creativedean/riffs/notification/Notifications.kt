// SPDX-License-Identifier: AGPL-3.0-or-later

package io.github.creativedean.riffs.notification

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import io.github.creativedean.riffs.R
import io.github.creativedean.riffs.reminders.AgendaEntry
import io.github.creativedean.riffs.reminders.itemName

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

    init {
        // Created with the application, so it already exists when the system asks for the permission.
        ensureChannel()
    }

    override fun canPost(): Boolean = manager.areNotificationsEnabled()

    override fun post(entry: AgendaEntry): Boolean {
        if (!canPost()) return false
        manager.notify(entry.itemId, NOTIFICATION_ID, build(entry))
        return true
    }

    override fun dismiss(itemId: String) = manager.cancel(itemId, NOTIFICATION_ID)

    override fun dismissAll() = manager.cancelAll()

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
            .setContentTitle(itemName(entry.title, entry.url))
            .setContentText(context.getString(R.string.notification_message))
            .setVisibility(Notification.VISIBILITY_PRIVATE)
            .setPublicVersion(public)
            .setContentIntent(openReminder(entry.itemId))
            .setAutoCancel(true)
            .build()
    }

    /** Opens the detail of [itemId]; the item is in the intent's data, so each notification has its own. */
    private fun openReminder(itemId: String): PendingIntent =
        PendingIntent.getActivity(
            context,
            0,
            openReminderIntent(context, itemId),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

    private companion object {
        const val NOTIFICATION_ID = 1
    }
}
