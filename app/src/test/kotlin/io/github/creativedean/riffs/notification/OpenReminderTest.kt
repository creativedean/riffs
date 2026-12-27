// SPDX-License-Identifier: AGPL-3.0-or-later

package io.github.creativedean.riffs.notification

import android.content.Context
import android.content.Intent
import androidx.test.core.app.ApplicationProvider
import com.google.common.truth.Truth.assertThat
import io.github.creativedean.riffs.MainActivity
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [OPEN_REMINDER_TEST_SDK])
class OpenReminderTest {
    private val context: Context = ApplicationProvider.getApplicationContext()

    @Test
    fun the_intent_names_the_main_activity_and_the_item_in_its_extra_and_data() {
        val intent = openReminderIntent(context, "item-1")

        assertThat(intent.component?.className).isEqualTo(MainActivity::class.java.name)
        assertThat(openItemIdOf(intent)).isEqualTo("item-1")
        assertThat(intent.data.toString()).isEqualTo("riffs://reminder/item-1")
    }

    @Test
    fun two_items_never_share_an_intent_identity() {
        val first = openReminderIntent(context, "item-1")
        val second = openReminderIntent(context, "item-2")

        assertThat(first.filterEquals(second)).isFalse()
        assertThat(first.filterEquals(openReminderIntent(context, "item-1"))).isTrue()
    }

    @Test
    fun an_intent_without_the_extra_opens_nothing() {
        assertThat(openItemIdOf(Intent())).isNull()
        assertThat(openItemIdOf(null)).isNull()
    }

    @Test
    fun a_blank_too_long_or_control_character_id_is_not_trusted() {
        listOf("", "   ", "a".repeat(MAX_ITEM_ID_LENGTH + 1), "item\n1", "item\u0000").forEach { id ->
            assertThat(openItemIdOf(Intent().putExtra(EXTRA_OPEN_ITEM_ID, id))).isNull()
        }
    }

    @Test
    fun an_id_of_the_longest_allowed_length_is_accepted() {
        val id = "a".repeat(MAX_ITEM_ID_LENGTH)

        assertThat(openItemIdOf(Intent().putExtra(EXTRA_OPEN_ITEM_ID, id))).isEqualTo(id)
    }
}

private const val OPEN_REMINDER_TEST_SDK = 35
