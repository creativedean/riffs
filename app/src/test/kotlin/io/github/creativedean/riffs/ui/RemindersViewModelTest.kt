// SPDX-License-Identifier: AGPL-3.0-or-later

package io.github.creativedean.riffs.ui

import com.google.common.truth.Truth.assertThat
import io.github.creativedean.riffs.items.ContentType
import io.github.creativedean.riffs.items.ItemStatus
import io.github.creativedean.riffs.recurrence.Frequency
import io.github.creativedean.riffs.recurrence.RecurrenceChoice
import io.github.creativedean.riffs.reminders.AgendaEntry
import io.github.creativedean.riffs.reminders.AgendaGroup
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Before
import org.junit.Test
import java.time.Clock
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.ZoneOffset

@OptIn(ExperimentalCoroutinesApi::class)
class RemindersViewModelTest {
    private val clock = Clock.fixed(Instant.parse("2026-11-15T12:00:00Z"), ZoneOffset.UTC)
    private val zone = ZoneId.of("Europe/Lisbon")

    @Before
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun entry(
        id: String,
        local: String?,
        status: ItemStatus = ItemStatus.ACTIVE,
    ) = AgendaEntry(
        itemId = id,
        url = "https://example.com/$id",
        status = status,
        effectiveLocal = local?.let(LocalDateTime::parse),
        zoneId = zone,
        isPostponed = false,
        lastCompletedAt = if (status == ItemStatus.COMPLETED) clock.instant() else null,
    )

    private fun viewModel(agenda: Flow<List<AgendaEntry>>) = RemindersViewModel(agenda, clock)

    @Test
    fun the_state_is_loading_until_the_agenda_arrives() =
        runTest {
            val source = MutableSharedFlow<List<AgendaEntry>>()
            val model = viewModel(source)
            val states = mutableListOf<RemindersUiState>()
            backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { model.uiState.collect { states += it } }

            assertThat(states.single()).isEqualTo(RemindersUiState.Loading)
        }

    @Test
    fun a_card_carries_the_repetition_of_its_reminder() =
        runTest {
            val weekly = entry("a", "2026-11-15T18:00").copy(frequency = Frequency.WEEKLY)
            val model = viewModel(MutableStateFlow(listOf(weekly)))
            backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { model.uiState.collect { } }

            val content = model.uiState.value as RemindersUiState.Content
            assertThat(
                content.sections
                    .single()
                    .cards
                    .single()
                    .recurrence,
            ).isEqualTo(RecurrenceChoice.WEEKLY)
        }

    @Test
    fun a_card_is_named_by_the_title_and_carries_the_content_type() =
        runTest {
            val named = entry("a", "2026-11-15T18:00").copy(title = "Kind of Blue", contentType = ContentType.ALBUM)
            val model = viewModel(MutableStateFlow(listOf(named)))
            backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { model.uiState.collect { } }

            val content = model.uiState.value as RemindersUiState.Content
            val card =
                content.sections
                    .single()
                    .cards
                    .single()
            assertThat(card.title).isEqualTo("Kind of Blue")
            assertThat(card.contentType).isEqualTo(ContentType.ALBUM)
        }

    @Test
    fun an_empty_agenda_shows_the_empty_state() =
        runTest {
            val source = MutableSharedFlow<List<AgendaEntry>>(replay = 1)
            source.emit(emptyList())
            val model = viewModel(source)
            backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { model.uiState.collect { } }

            assertThat(model.uiState.value).isEqualTo(RemindersUiState.Empty)
        }

    @Test
    fun entries_become_sections_with_one_card_each() =
        runTest {
            val source = MutableSharedFlow<List<AgendaEntry>>(replay = 1)
            source.emit(
                listOf(
                    entry("done", null, ItemStatus.COMPLETED),
                    entry("soon", "2026-11-15T18:00"),
                    entry("late", "2026-11-15T09:00"),
                ),
            )
            val model = viewModel(source)
            backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { model.uiState.collect { } }

            val content = model.uiState.value as RemindersUiState.Content
            assertThat(content.sections.map { it.group })
                .containsExactly(AgendaGroup.OVERDUE, AgendaGroup.TODAY, AgendaGroup.COMPLETED)
                .inOrder()
            val soon = content.sections[1].cards.single()
            assertThat(soon.itemId).isEqualTo("soon")
            assertThat(soon.title).isEqualTo("https://example.com/soon")
            assertThat(soon.effectiveLocal).isEqualTo(LocalDateTime.parse("2026-11-15T18:00"))
            assertThat(
                content.sections[0]
                    .cards
                    .single()
                    .isOverdue,
            ).isTrue()
            assertThat(soon.isOverdue).isFalse()
            assertThat(
                content.sections[2]
                    .cards
                    .single()
                    .effectiveLocal,
            ).isNull()
        }

    @Test
    fun the_list_updates_when_the_agenda_changes() =
        runTest {
            val source = MutableSharedFlow<List<AgendaEntry>>(replay = 1)
            source.emit(emptyList())
            val model = viewModel(source)
            backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { model.uiState.collect { } }

            source.emit(listOf(entry("a", "2026-11-16T09:00")))

            val content = model.uiState.value as RemindersUiState.Content
            assertThat(content.sections.single().group).isEqualTo(AgendaGroup.TOMORROW)
        }

    @Test
    fun an_entry_becomes_overdue_when_the_clock_passes_it_without_a_new_agenda() =
        runTest {
            val adjustable = AdjustableClock(Instant.parse("2026-11-15T12:00:00Z"), ZoneOffset.UTC)
            val ticks = MutableSharedFlow<Unit>(replay = 1).also { it.tryEmit(Unit) }
            val source = MutableSharedFlow<List<AgendaEntry>>(replay = 1)
            source.emit(listOf(entry("soon", "2026-11-15T18:00")))
            val model = RemindersViewModel(source, adjustable, ticks)
            backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { model.uiState.collect { } }
            assertThat((model.uiState.value as RemindersUiState.Content).sections.single().group)
                .isEqualTo(AgendaGroup.TODAY)

            adjustable.now = Instant.parse("2026-11-15T18:01:00Z")
            ticks.emit(Unit)

            val section = (model.uiState.value as RemindersUiState.Content).sections.single()
            assertThat(section.group).isEqualTo(AgendaGroup.OVERDUE)
            assertThat(section.cards.single().isOverdue).isTrue()
        }

    @Test
    fun a_storage_failure_shows_the_error_state() =
        runTest {
            val model = viewModel(flow { error("disk") })
            backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { model.uiState.collect { } }

            assertThat(model.uiState.value).isEqualTo(RemindersUiState.Error)
        }

    @Test
    fun retrying_after_a_failure_loads_the_agenda_again() =
        runTest {
            var calls = 0
            val model =
                viewModel(
                    flow {
                        if (calls++ == 0) error("disk")
                        emit(listOf(entry("a", "2026-11-16T09:00")))
                    },
                )
            backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { model.uiState.collect { } }
            assertThat(model.uiState.value).isEqualTo(RemindersUiState.Error)

            model.retry()

            assertThat(model.uiState.value).isInstanceOf(RemindersUiState.Content::class.java)
        }
}
