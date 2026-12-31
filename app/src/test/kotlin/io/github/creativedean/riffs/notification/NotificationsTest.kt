// SPDX-License-Identifier: AGPL-3.0-or-later

package io.github.creativedean.riffs.notification

import android.app.Notification
import android.app.NotificationManager
import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.google.common.truth.Truth.assertThat
import io.github.creativedean.riffs.R
import io.github.creativedean.riffs.items.ItemStatus
import io.github.creativedean.riffs.reminders.AgendaEntry
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import java.time.LocalDateTime
import java.time.ZoneId

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [NOTIFICATIONS_TEST_SDK])
class NotificationsTest {
    private val context: Context = ApplicationProvider.getApplicationContext()
    private val manager = context.getSystemService(NotificationManager::class.java)
    private val notifications = Notifications(context)

    private fun entry(
        itemId: String = "item-1",
        url: String = "https://open.spotify.com/track/1",
    ) = AgendaEntry(
        itemId = itemId,
        url = url,
        status = ItemStatus.ACTIVE,
        effectiveLocal = LocalDateTime.parse("2026-11-20T18:30"),
        zoneId = ZoneId.of("Europe/Lisbon"),
        isPostponed = false,
        lastCompletedAt = null,
    )

    @Test
    fun the_reminders_channel_has_default_importance_and_is_private_on_the_lock_screen() {
        notifications.post(entry())

        val channel = requireNotNull(manager.getNotificationChannel("reminders"))
        assertThat(channel.importance).isEqualTo(NotificationManager.IMPORTANCE_DEFAULT)
        assertThat(channel.lockscreenVisibility).isEqualTo(Notification.VISIBILITY_PRIVATE)
        assertThat(channel.name.toString()).isEqualTo(context.getString(R.string.channel_reminders_name))
    }

    @Test
    fun the_notification_names_the_link_and_has_a_public_version_without_it() {
        notifications.post(entry())

        val posted = shadowOf(manager).allNotifications.single()
        assertThat(posted.extras.getString(Notification.EXTRA_TITLE)).isEqualTo("https://open.spotify.com/track/1")
        assertThat(
            posted.extras.getString(Notification.EXTRA_TEXT),
        ).isEqualTo(context.getString(R.string.notification_message))
        assertThat(posted.channelId).isEqualTo("reminders")
        assertThat(posted.visibility).isEqualTo(Notification.VISIBILITY_PRIVATE)
        val public = requireNotNull(posted.publicVersion)
        assertThat(public.extras.getString(Notification.EXTRA_TITLE)).isNull()
        assertThat(
            public.extras.getString(Notification.EXTRA_TEXT),
        ).isEqualTo(context.getString(R.string.notification_public))
    }

    @Test
    fun the_notification_uses_the_stored_name_instead_of_the_link() {
        notifications.post(entry().copy(title = "Morning mix"))

        val posted = shadowOf(manager).allNotifications.single()
        assertThat(posted.extras.getString(Notification.EXTRA_TITLE)).isEqualTo("Morning mix")
    }

    @Test
    fun tapping_the_notification_opens_the_detail_of_its_own_item() {
        notifications.post(entry(itemId = "item-1"))
        notifications.post(entry(itemId = "item-2"))

        val tapped =
            shadowOf(manager).allNotifications.map { notification ->
                openItemIdOf(shadowOf(notification.contentIntent).savedIntent)
            }
        assertThat(tapped).containsExactly("item-1", "item-2")
    }

    @Test
    fun a_second_post_for_the_same_item_replaces_the_first() {
        notifications.post(entry())
        notifications.post(entry())

        assertThat(shadowOf(manager).allNotifications).hasSize(1)
    }

    @Test
    fun two_items_have_two_notifications_and_dismissing_one_keeps_the_other() {
        notifications.post(entry(itemId = "item-1"))
        notifications.post(entry(itemId = "item-2"))
        notifications.dismiss("item-1")

        assertThat(shadowOf(manager).allNotifications).hasSize(1)
    }

    @Test
    fun the_notifier_reports_whether_the_system_would_show_a_notification() {
        assertThat(notifications.canPost()).isTrue()

        shadowOf(manager).setNotificationsEnabled(false)

        assertThat(notifications.canPost()).isFalse()
    }

    @Test
    fun the_channel_exists_before_anything_is_posted_so_the_system_prompt_can_name_it() {
        assertThat(manager.getNotificationChannel("reminders")).isNotNull()
    }

    @Test
    fun nothing_is_posted_and_false_is_returned_when_notifications_are_disabled() {
        shadowOf(manager).setNotificationsEnabled(false)

        assertThat(notifications.post(entry())).isFalse()
        assertThat(shadowOf(manager).allNotifications).isEmpty()
    }
}

private const val NOTIFICATIONS_TEST_SDK = 35
