// SPDX-License-Identifier: AGPL-3.0-or-later

package io.github.creativedean.riffs.ui

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.creativedean.riffs.R
import io.github.creativedean.riffs.items.ContentType
import io.github.creativedean.riffs.reminders.AgendaGroup
import io.github.creativedean.riffs.ui.recurrence.RecurrenceTag
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter

@Composable
internal fun RemindersScreen(
    viewModel: RemindersViewModel,
    onOpen: (itemId: String) -> Unit,
    onCreate: () -> Unit,
    notice: NotificationsNotice,
    modifier: Modifier = Modifier,
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    RemindersContent(uiState, RemindersActions(onOpen, onCreate, viewModel::retry, notice), modifier)
}

@Composable
internal fun RemindersContent(
    uiState: RemindersUiState,
    actions: RemindersActions,
    modifier: Modifier = Modifier,
) {
    when (uiState) {
        RemindersUiState.Loading -> {
            Message(MessageTexts(R.string.opening_data), {}, modifier)
        }

        // With no data this is the first launch (SCR-014), also after the data was deleted.
        RemindersUiState.Empty -> {
            Message(FIRST_LAUNCH, actions.onCreate, modifier)
        }

        RemindersUiState.Error -> {
            Message(MessageTexts(R.string.list_error, action = R.string.retry), actions.onRetry, modifier)
        }

        is RemindersUiState.Content -> {
            ReminderList(uiState.sections, actions, modifier)
        }
    }
}

private class MessageTexts(
    @StringRes val title: Int,
    @StringRes val body: Int? = null,
    @StringRes val action: Int? = null,
    @StringRes val heading: Int? = null,
)

private val FIRST_LAUNCH =
    MessageTexts(R.string.empty_title, R.string.empty_body, R.string.save_first, R.string.welcome_title)

@Composable
private fun Message(
    texts: MessageTexts,
    onAction: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.fillMaxSize().padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        texts.heading?.let { Text(stringResource(it), style = MaterialTheme.typography.headlineMedium) }
        Text(stringResource(texts.title), style = MaterialTheme.typography.titleLarge)
        texts.body?.let { Text(stringResource(it), style = MaterialTheme.typography.bodyMedium) }
        texts.action?.let { Button(onClick = onAction) { Text(stringResource(it)) } }
    }
}

@Composable
private fun ReminderList(
    sections: List<ReminderSectionUi>,
    actions: RemindersActions,
    modifier: Modifier = Modifier,
) {
    // The one primary action of the list (CMP-015); the empty list carries its own.
    Scaffold(
        modifier = modifier,
        floatingActionButton = {
            ExtendedFloatingActionButton(onClick = actions.onCreate) { Text(stringResource(R.string.create)) }
        },
    ) { padding ->
        Column(modifier = Modifier.padding(padding)) {
            if (actions.notice.off) NotificationsOffCard(actions.notice.onOpenSettings)
            ReminderSections(sections, actions.onOpen)
        }
    }
}

@Composable
private fun ReminderSections(
    sections: List<ReminderSectionUi>,
    onOpen: (itemId: String) -> Unit,
    modifier: Modifier = Modifier,
) {
    LazyColumn(modifier = modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        sections.forEach { section ->
            item(key = section.group) {
                Text(
                    text = stringResource(section.group.label()),
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                )
            }
            items(section.cards, key = { it.itemId }) { card ->
                ReminderCard(card, { onOpen(card.itemId) }, Modifier.padding(horizontal = 16.dp))
            }
        }
    }
}

@Composable
private fun ReminderCard(
    card: ReminderCardUi,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Card(onClick = onClick, modifier = modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            // At most three lines of name, type and date; the card grows with the font scale.
            Text(
                text = card.title,
                style = MaterialTheme.typography.titleMedium,
                maxLines = if (card.contentType == null) 2 else 1,
                overflow = TextOverflow.Ellipsis,
            )
            card.contentType?.let {
                Text(
                    text = stringResource(it.label()),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                )
            }
            card.effectiveLocal?.let { local ->
                val postponed = if (card.isPostponed) " · " + stringResource(R.string.state_postponed) else ""
                Text(
                    text = local.format(DATE_LINE) + postponed,
                    style = MaterialTheme.typography.bodyMedium,
                    color =
                        if (card.isOverdue) {
                            MaterialTheme.colorScheme.error
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                    maxLines = 1,
                )
            }
            RecurrenceTag(card.recurrence)
        }
    }
}

@StringRes
private fun AgendaGroup.label(): Int =
    when (this) {
        AgendaGroup.OVERDUE -> R.string.overdue
        AgendaGroup.TODAY -> R.string.today
        AgendaGroup.TOMORROW -> R.string.tomorrow
        AgendaGroup.NEXT_7_DAYS -> R.string.next_7_days
        AgendaGroup.LATER -> R.string.later
        AgendaGroup.COMPLETED -> R.string.group_completed
    }

// 24-hour clock (docs/ui-copy.md §4); the month name follows the device locale.
private val DATE_LINE: DateTimeFormatter = DateTimeFormatter.ofPattern("d MMM yyyy, HH:mm")

private val PREVIEW_CARD =
    ReminderCardUi(
        itemId = "a",
        title = "Kind of Blue",
        contentType = ContentType.ALBUM,
        effectiveLocal = LocalDateTime.of(2026, 11, 20, 18, 30),
        isOverdue = false,
        isPostponed = false,
    )

private val PREVIEW_ACTIONS = RemindersActions({}, {}, {}, NotificationsNotice())

@Preview
@Composable
private fun RemindersLoadingPreview() = RemindersContent(RemindersUiState.Loading, PREVIEW_ACTIONS)

@Preview
@Composable
private fun RemindersEmptyPreview() = RemindersContent(RemindersUiState.Empty, PREVIEW_ACTIONS)

@Preview
@Composable
private fun RemindersErrorPreview() = RemindersContent(RemindersUiState.Error, PREVIEW_ACTIONS)

@Preview
@Composable
private fun RemindersContentPreview() {
    val overdue = PREVIEW_CARD.copy(itemId = "b", isOverdue = true, isPostponed = true)
    val sections =
        listOf(
            ReminderSectionUi(AgendaGroup.OVERDUE, listOf(overdue)),
            ReminderSectionUi(AgendaGroup.NEXT_7_DAYS, listOf(PREVIEW_CARD)),
            ReminderSectionUi(AgendaGroup.COMPLETED, listOf(PREVIEW_CARD.copy(itemId = "c", effectiveLocal = null))),
        )
    RemindersContent(RemindersUiState.Content(sections), PREVIEW_ACTIONS)
}
