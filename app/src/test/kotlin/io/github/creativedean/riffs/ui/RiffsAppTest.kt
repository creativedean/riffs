// SPDX-License-Identifier: AGPL-3.0-or-later

package io.github.creativedean.riffs.ui

import android.content.Context
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onLast
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextReplacement
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.google.common.truth.Truth.assertThat
import io.github.creativedean.riffs.AppContainer
import io.github.creativedean.riffs.R
import io.github.creativedean.riffs.UuidV4
import io.github.creativedean.riffs.awaitText
import io.github.creativedean.riffs.backup.FileGateway
import io.github.creativedean.riffs.backup.FileLocation
import io.github.creativedean.riffs.backup.ReadOutcome
import io.github.creativedean.riffs.backup.WriteOutcome
import io.github.creativedean.riffs.database.RiffsDatabase
import io.github.creativedean.riffs.notification.RecordingNotifier
import io.github.creativedean.riffs.schedule.AlarmPorts
import io.github.creativedean.riffs.schedule.InMemoryScheduler
import io.github.creativedean.riffs.ui.detail.OpenOutcome
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.time.Clock
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneId

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [APP_TEST_SDK])
class RiffsAppTest {
    @get:Rule
    val compose = createComposeRule()

    private val context: Context = ApplicationProvider.getApplicationContext()
    private val zone = ZoneId.of("Europe/Lisbon")
    private val opened = mutableListOf<String>()
    private val scheduler = InMemoryScheduler()
    private val notifier = RecordingNotifier()
    private val database =
        Room.inMemoryDatabaseBuilder(context, RiffsDatabase::class.java).build()
    private val container =
        AppContainer(
            database = database,
            clock = Clock.fixed(Instant.parse("2026-11-15T12:00:00Z"), zone),
            ids = UuidV4,
            contentOpener = { url -> opened.add(url).let { OpenOutcome.OPENED } },
            fileGateway = NoFiles,
            alarmPorts = AlarmPorts(scheduler, notifier),
        )

    @After
    fun tearDown() {
        database.close()
    }

    private fun text(id: Int): String = context.getString(id)

    /** The screens read the database off the main thread, so wait for [label] before acting on it. */
    private fun await(label: String) = compose.awaitText(label)

    private fun seed(url: String) {
        runBlocking { container.reminders.createWithItem(url, LocalDateTime.parse("2026-11-20T18:30"), zone) }
    }

    @Test
    fun a_saved_reminder_opens_its_detail_and_the_content_goes_to_the_opener() {
        seed("https://open.spotify.com/track/1")
        compose.setContent { RiffsApp(container) }

        await("https://open.spotify.com/track/1")
        compose.onNodeWithText("https://open.spotify.com/track/1").performClick()
        await(text(R.string.label_next_occurrence))
        compose.onNodeWithText(text(R.string.open_content)).performScrollTo().performClick()

        assertThat(opened).containsExactly("https://open.spotify.com/track/1")
    }

    @Test
    fun a_reminder_opened_from_a_notification_shows_its_detail() {
        val itemId =
            runBlocking {
                container.reminders.createWithItem(
                    "https://open.spotify.com/track/1",
                    LocalDateTime.parse("2026-11-20T18:30"),
                    zone,
                )
            }
        compose.setContent { RiffsApp(container, openItemId = itemId) }

        await(text(R.string.label_next_occurrence))
    }

    @Test
    fun a_notification_for_a_reminder_that_no_longer_exists_lands_on_the_list() {
        compose.setContent { RiffsApp(container, openItemId = "deleted") }

        await(text(R.string.empty_title))
    }

    @Test
    fun the_list_says_when_notifications_are_off() {
        notifier.enabled = false
        seed("https://open.spotify.com/track/1")
        compose.setContent { RiffsApp(container) }

        await(text(R.string.notifications_off))
    }

    @Test
    fun the_first_reminder_explains_notifications_and_the_detail_opens_once_the_user_answers() {
        notifier.enabled = false
        compose.setContent { RiffsApp(container) }

        await(text(R.string.empty_title))
        compose.onNodeWithText(text(R.string.save_first)).performClick()
        await(text(R.string.field_link))
        compose.onNodeWithText(text(R.string.field_link)).performTextInput("https://open.spotify.com/track/2")
        compose.onNodeWithText(text(R.string.field_date)).performClick()
        await(text(R.string.ok))
        compose.onNodeWithText(text(R.string.ok)).performClick()
        compose.onNodeWithText(text(R.string.save)).performClick()

        await(text(R.string.notification_rationale_title))
        compose.onNodeWithText(text(R.string.not_now)).performClick()
        await(text(R.string.label_next_occurrence))
    }

    @Test
    fun the_edit_form_opens_from_the_detail_and_cancel_returns_to_it() {
        seed("https://open.spotify.com/track/1")
        compose.setContent { RiffsApp(container) }

        await("https://open.spotify.com/track/1")
        compose.onNodeWithText("https://open.spotify.com/track/1").performClick()
        await(text(R.string.edit))
        compose.onNodeWithText(text(R.string.edit)).performScrollTo().performClick()
        await(text(R.string.edit_title))

        compose.onNodeWithText(text(R.string.cancel)).performClick()
        await(text(R.string.label_next_occurrence))
    }

    @Test
    fun postponing_from_the_detail_returns_to_it_with_the_new_state_and_a_confirmation() {
        seed("https://open.spotify.com/track/1")
        compose.setContent { RiffsApp(container) }

        await("https://open.spotify.com/track/1")
        compose.onNodeWithText("https://open.spotify.com/track/1").performClick()
        await(text(R.string.postpone))
        compose.onNodeWithText(text(R.string.postpone)).performClick()
        await(text(R.string.postpone_title))

        compose.onNodeWithText(text(R.string.postpone_tomorrow)).performClick()

        await(text(R.string.postpone_success))
        compose.onNodeWithText(text(R.string.state_postponed)).assertExists()
    }

    @Test
    fun cancelling_the_postpone_screen_returns_to_the_detail_without_a_confirmation() {
        seed("https://open.spotify.com/track/1")
        compose.setContent { RiffsApp(container) }

        await("https://open.spotify.com/track/1")
        compose.onNodeWithText("https://open.spotify.com/track/1").performClick()
        await(text(R.string.postpone))
        compose.onNodeWithText(text(R.string.postpone)).performClick()
        await(text(R.string.postpone_title))

        compose.onNodeWithText(text(R.string.cancel)).performClick()

        await(text(R.string.label_next_occurrence))
        compose.onAllNodesWithText(text(R.string.postpone_success)).assertCountEquals(0)
    }

    @Test
    fun deleting_from_the_detail_returns_to_the_list() {
        seed("https://open.spotify.com/track/1")
        compose.setContent { RiffsApp(container) }

        await("https://open.spotify.com/track/1")
        compose.onNodeWithText("https://open.spotify.com/track/1").performClick()
        await(text(R.string.delete))
        compose.onNodeWithText(text(R.string.delete)).performScrollTo().performClick()
        compose.onAllNodesWithText(text(R.string.delete)).onLast().performClick()

        await(text(R.string.empty_title))
    }

    @Test
    fun a_list_with_reminders_still_offers_to_create_another() {
        seed("https://open.spotify.com/track/1")
        compose.setContent { RiffsApp(container) }

        await(text(R.string.create))
        compose.onNodeWithText(text(R.string.create)).performClick()

        await(text(R.string.field_link))
    }

    @Test
    fun saving_a_new_reminder_opens_its_detail() {
        compose.setContent { RiffsApp(container) }

        await(text(R.string.empty_title))
        compose.onNodeWithText(text(R.string.save_first)).performClick()
        await(text(R.string.field_link))
        compose.onNodeWithText(text(R.string.field_link)).performTextInput("https://open.spotify.com/track/2")
        compose.onNodeWithText(text(R.string.field_date)).performClick()
        await(text(R.string.ok))
        compose.onNodeWithText(text(R.string.ok)).performClick()
        compose.onNodeWithText(text(R.string.save)).performClick()

        await(text(R.string.label_next_occurrence))
        await(text(R.string.save_success))
        compose.onNodeWithText("https://open.spotify.com/track/2").assertExists()
    }

    @Test
    fun saving_an_edit_returns_to_the_detail_with_the_new_link() {
        seed("https://open.spotify.com/track/1")
        compose.setContent { RiffsApp(container) }

        await("https://open.spotify.com/track/1")
        compose.onNodeWithText("https://open.spotify.com/track/1").performClick()
        await(text(R.string.edit))
        compose.onNodeWithText(text(R.string.edit)).performScrollTo().performClick()
        await(text(R.string.edit_title))
        compose
            .onNodeWithText(
                "https://open.spotify.com/track/1",
            ).performTextReplacement("https://open.spotify.com/track/3")
        compose.onNodeWithText(text(R.string.save_changes)).performClick()

        await(text(R.string.label_next_occurrence))
        await(text(R.string.updated_success))
        compose.onNodeWithText("https://open.spotify.com/track/3").assertExists()
    }
}

private const val APP_TEST_SDK = 35

/** These tests stay away from the backup, so they never reach a file. */
private object NoFiles : FileGateway {
    override fun read(
        source: FileLocation,
        limit: Int,
    ): ReadOutcome = ReadOutcome.Failed

    override fun write(
        destination: FileLocation,
        bytes: ByteArray,
    ): WriteOutcome = WriteOutcome.Failed(destinationTouched = false)

    override fun delete(destination: FileLocation): Boolean = false
}
