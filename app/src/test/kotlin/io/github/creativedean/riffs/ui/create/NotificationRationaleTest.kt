// SPDX-License-Identifier: AGPL-3.0-or-later

package io.github.creativedean.riffs.ui.create

import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ApplicationProvider
import com.google.common.truth.Truth.assertThat
import io.github.creativedean.riffs.R
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [RATIONALE_TEST_SDK])
class NotificationRationaleTest {
    @get:Rule
    val compose = createComposeRule()

    private val calls = mutableListOf<String>()

    private fun text(id: Int): String =
        ApplicationProvider.getApplicationContext<android.content.Context>().getString(id)

    private fun show() {
        compose.setContent {
            NotificationRationale(onContinue = { calls += "continue" }, onNotNow = { calls += "not_now" })
        }
    }

    @Test
    fun the_rationale_explains_why_before_any_system_prompt() {
        show()

        compose.onNodeWithText(text(R.string.notification_rationale_title)).assertExists()
        compose.onNodeWithText(text(R.string.notification_rationale)).assertExists()
        assertThat(calls).isEmpty()
    }

    @Test
    fun continue_goes_on_to_the_request() {
        show()

        compose.onNodeWithText(text(R.string.continue_action)).performClick()

        assertThat(calls).containsExactly("continue")
    }

    @Test
    fun not_now_declines_without_asking() {
        show()

        compose.onNodeWithText(text(R.string.not_now)).performClick()

        assertThat(calls).containsExactly("not_now")
    }
}

private const val RATIONALE_TEST_SDK = 35
