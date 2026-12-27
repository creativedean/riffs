// SPDX-License-Identifier: AGPL-3.0-or-later

package io.github.creativedean.riffs.share

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.ui.test.junit4.v2.createEmptyComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import com.google.common.truth.Truth.assertThat
import io.github.creativedean.riffs.MainActivity
import io.github.creativedean.riffs.R
import io.github.creativedean.riffs.RiffsApplication
import io.github.creativedean.riffs.awaitText
import io.github.creativedean.riffs.notification.openItemIdOf
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [SHARE_TEST_SDK])
internal class ShareActivityTest {
    @get:Rule
    val compose = createEmptyComposeRule()

    private val context: RiffsApplication = ApplicationProvider.getApplicationContext()
    private var scenario: ActivityScenario<ShareActivity>? = null
    private val track = "https://open.spotify.com/track/1"

    @After
    fun close() {
        scenario?.close()
    }

    private fun send(configure: Intent.() -> Unit): ActivityScenario<ShareActivity> {
        val intent = Intent(context, ShareActivity::class.java).setAction(Intent.ACTION_SEND).setType("text/plain")
        return ActivityScenario.launch<ShareActivity>(intent.apply(configure)).also { scenario = it }
    }

    private fun sendText(text: String) = send { putExtra(Intent.EXTRA_TEXT, text) }

    private fun text(id: Int): String = context.getString(id)

    private fun savedLinks() = runBlocking { context.container.reminders.savedLinks() }

    private fun isFinishing(): Boolean {
        var finishing = false
        scenario?.onActivity { finishing = it.isFinishing }
        return finishing
    }

    @Test
    fun the_share_sheet_offers_riffs_for_plain_text_and_html() {
        listOf("text/plain", "text/html").forEach { type ->
            val send =
                Intent(Intent.ACTION_SEND)
                    .addCategory(Intent.CATEGORY_DEFAULT)
                    .setType(type)
                    .setPackage(context.packageName)

            val resolved = context.packageManager.resolveActivity(send, 0)

            assertThat(resolved?.activityInfo?.name).isEqualTo(ShareActivity::class.java.name)
            assertThat(resolved?.activityInfo?.exported).isTrue()
        }
    }

    @Test
    fun a_shared_link_fills_the_create_form_and_nothing_is_saved_yet() {
        sendText("Ouve isto: $track.")

        compose.awaitText(track)
        compose.onNodeWithText(text(R.string.shared_from_unknown)).assertExists()
        assertThat(savedLinks()).isEmpty()
    }

    @Test
    fun the_source_application_is_named_when_it_is_known() {
        val other: Context = context
        val label = other.applicationInfo.loadLabel(other.packageManager).toString()

        send {
            putExtra(Intent.EXTRA_TEXT, track)
            putExtra(Intent.EXTRA_REFERRER, Uri.parse("android-app://${other.packageName}"))
        }

        compose.awaitText(context.getString(R.string.shared_from, label))
    }

    @Test
    fun a_link_in_an_html_share_is_decoded() {
        send {
            type = "text/html"
            putExtra(Intent.EXTRA_HTML_TEXT, """<p><a href="$track?a=1&amp;b=2">Uma música</a></p>""")
        }

        compose.awaitText("$track?a=1&b=2")
    }

    @Test
    fun text_without_a_link_stays_in_the_field_with_the_error() {
        sendText("só texto")

        compose.awaitText("só texto")
        // Under the field and again above Save.
        compose.awaitText(text(R.string.invalid_url))
    }

    @Test
    fun a_share_that_is_too_large_is_refused_and_closes() {
        sendText("$track ".padEnd(64 * 1024 + 1, 'a'))

        compose.awaitText(text(R.string.share_too_large))
        compose.onNodeWithText(text(R.string.field_link)).assertDoesNotExist()
        compose.onNodeWithText(text(R.string.ok)).performClick()

        compose.waitUntil { isFinishing() }
    }

    @Test
    fun cancelling_closes_without_saving() {
        sendText(track)
        compose.awaitText(track)

        compose.onNodeWithText(text(R.string.cancel)).performClick()

        compose.waitUntil { isFinishing() }
        assertThat(savedLinks()).isEmpty()
    }

    @Test
    fun saving_stores_one_reminder_and_opens_its_detail() {
        sendText(track)
        compose.awaitText(track)

        compose.onNodeWithText(text(R.string.save)).performClick()
        // The first reminder, with notifications off, explains them before leaving.
        if (!context.container.notifier.canPost()) {
            compose.awaitText(text(R.string.not_now))
            compose.onNodeWithText(text(R.string.not_now)).performClick()
        }

        compose.waitUntil(SAVE_TIMEOUT_MS) { isFinishing() }
        val saved = savedLinks().single()
        assertThat(saved.url).isEqualTo(track)
        val opened = shadowOf(context).nextStartedActivity
        assertThat(opened.component?.className).isEqualTo(MainActivity::class.java.name)
        assertThat(openItemIdOf(opened)).isEqualTo(saved.id)
    }
}

private const val SHARE_TEST_SDK = 35
private const val SAVE_TIMEOUT_MS = 5_000L
