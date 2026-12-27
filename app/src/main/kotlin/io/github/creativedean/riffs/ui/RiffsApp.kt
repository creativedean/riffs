// SPDX-License-Identifier: AGPL-3.0-or-later

package io.github.creativedean.riffs.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.viewmodel.compose.LocalViewModelStoreOwner
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import io.github.creativedean.riffs.AppContainer
import io.github.creativedean.riffs.R
import io.github.creativedean.riffs.capture.SharedContent
import io.github.creativedean.riffs.notification.openNotificationSettings
import io.github.creativedean.riffs.reminders.FirstReminderSchedule
import io.github.creativedean.riffs.ui.create.CreateReminderRoute
import io.github.creativedean.riffs.ui.create.CreateReminderViewModel
import io.github.creativedean.riffs.ui.detail.DetailNavigation
import io.github.creativedean.riffs.ui.detail.DetailPorts
import io.github.creativedean.riffs.ui.detail.ReminderDetailRoute
import io.github.creativedean.riffs.ui.detail.ReminderDetailViewModel
import io.github.creativedean.riffs.ui.edit.EditReminderRoute
import io.github.creativedean.riffs.ui.edit.EditReminderViewModel
import io.github.creativedean.riffs.ui.postpone.PostponeRoute
import io.github.creativedean.riffs.ui.postpone.PostponeViewModel
import io.github.creativedean.riffs.ui.settings.AboutScreen
import io.github.creativedean.riffs.ui.settings.SettingsRoute
import io.github.creativedean.riffs.ui.settings.SettingsViewModel

private val BackStackSaver = Saver<BackStack, List<String>>(save = { it.save() }, restore = { BackStack.restore(it) })

/**
 * The composition root of the interface: the navigation between the screens and the wiring of each
 * view model to the [container]. A screen holds no reference to another; it reports what the user
 * did and this host decides where to go. [openItemId] is the reminder a tapped notification named; it
 * only sets where a fresh launch starts, so a saved stack (rotation, process restart) wins over it.
 */
@Composable
internal fun RiffsApp(
    container: AppContainer,
    modifier: Modifier = Modifier,
    openItemId: String? = null,
) {
    val stores: ScreenStores = viewModel()
    var stack by rememberSaveable(stateSaver = BackStackSaver) { mutableStateOf(BackStack.opening(openItemId)) }
    // What the detail confirms once after saving, editing or postponing; any other move clears it.
    var savedItem by rememberSaveable { mutableStateOf<String?>(null) }
    var updatedItem by rememberSaveable { mutableStateOf<String?>(null) }
    var postponedItem by rememberSaveable { mutableStateOf<String?>(null) }
    val navigate = { next: BackStack ->
        savedItem = null
        updatedItem = null
        postponedItem = null
        stack = next
        stores.reconcile(next.entries)
    }
    BackHandler(enabled = stack.canPop) { navigate(stack.pop()) }

    Surface(modifier = modifier.fillMaxSize().safeDrawingPadding()) {
        val destination = stack.current
        CompositionLocalProvider(
            LocalViewModelStoreOwner provides stores.ownerAt(stack.entries.lastIndex, destination),
        ) {
            val notices =
                DetailNotices(
                    savedItem,
                    updatedItem,
                    postponedItem,
                    onSaved = { savedItem = it },
                    onUpdated = { updatedItem = it },
                    onPostponed = { postponedItem = it },
                )
            TopLevelFrame(destination, onSelect = navigate) {
                Screen(destination, container, stack, navigate, notices)
            }
        }
    }
}

/** The item whose detail shows a one-time confirmation, and how a screen reports a new one. */
private class DetailNotices(
    savedItem: String?,
    updatedItem: String?,
    postponedItem: String?,
    val onSaved: (String) -> Unit,
    val onUpdated: (String) -> Unit,
    val onPostponed: (String) -> Unit,
) {
    val messages: Map<String, Int> =
        buildMap {
            savedItem?.let { put(it, R.string.save_success) }
            updatedItem?.let { put(it, R.string.updated_success) }
            postponedItem?.let { put(it, R.string.postpone_success) }
        }
}

@Composable
private fun Screen(
    destination: Destination,
    container: AppContainer,
    stack: BackStack,
    navigate: (BackStack) -> Unit,
    notices: DetailNotices,
) {
    when (destination) {
        Destination.Reminders -> {
            RemindersScreen(
                viewModel =
                    viewModel(
                        factory =
                            factory {
                                RemindersViewModel(container.reminders.observeAgenda(), container.clock)
                            },
                    ),
                onOpen = { navigate(stack.push(Destination.Detail(it))) },
                onCreate = { navigate(stack.push(Destination.Create)) },
                notice = notificationsNotice(container),
            )
        }

        Destination.Create -> {
            CreateReminderRoute(
                viewModel = viewModel(factory = factory { createViewModel(container) }),
                onCreated = {
                    navigate(stack.replaceCurrent(Destination.Detail(it)))
                    notices.onSaved(it)
                },
                onOpenExisting = { navigate(stack.push(Destination.Detail(it))) },
                onCancel = { navigate(stack.pop()) },
            )
        }

        Destination.Settings -> {
            SettingsDestination(container, onAbout = { navigate(stack.push(Destination.About)) })
        }

        Destination.About -> {
            AboutScreen(onBack = { navigate(stack.pop()) })
        }

        is Destination.Detail -> {
            DetailScreen(destination.itemId, container, stack, navigate, notices.messages[destination.itemId])
        }

        is Destination.Edit -> {
            EditReminderRoute(
                viewModel = viewModel(factory = factory { editViewModel(container, argumentsOf(destination.itemId)) }),
                onSaved = { navigate(stack.pop()).also { notices.onUpdated(destination.itemId) } },
                onGone = { navigate(stack.without(destination.itemId)) },
                onOpenExisting = { navigate(stack.push(Destination.Detail(it))) },
                onCancel = { navigate(stack.pop()) },
            )
        }

        is Destination.Postpone -> {
            PostponeRoute(
                viewModel =
                    viewModel(factory = factory { postponeViewModel(container, argumentsOf(destination.itemId)) }),
                onPostponed = {
                    navigate(stack.pop())
                    notices.onPostponed(destination.itemId)
                },
                onGone = { navigate(stack.without(destination.itemId)) },
                onCancel = { navigate(stack.pop()) },
            )
        }
    }
}

@Composable
private fun SettingsDestination(
    container: AppContainer,
    onAbout: () -> Unit,
) {
    SettingsRoute(
        viewModel =
            viewModel(
                factory =
                    factory {
                        SettingsViewModel(
                            container.backup,
                            container.backupImport,
                            container.preferences,
                            container.clock,
                        )
                    },
            ),
        notifications = notificationsNotice(container),
        onAbout = onAbout,
    )
}

@Composable
private fun DetailScreen(
    itemId: String,
    container: AppContainer,
    stack: BackStack,
    navigate: (BackStack) -> Unit,
    notice: Int?,
) {
    ReminderDetailRoute(
        viewModel = viewModel(factory = factory { detailViewModel(container, argumentsOf(itemId)) }),
        navigation =
            DetailNavigation(
                onEdit = { navigate(stack.push(Destination.Edit(itemId))) },
                onPostpone = { navigate(stack.push(Destination.Postpone(itemId))) },
                onGone = { navigate(stack.without(itemId)) },
            ),
        notice = notice,
    )
}

/** Reads again every time the user comes back, since the settings page is the way to change it. */
@Composable
private fun notificationsNotice(container: AppContainer): NotificationsNotice {
    val context = LocalContext.current
    var off by remember { mutableStateOf(!container.notifier.canPost()) }
    LifecycleResumeEffect(container) {
        off = !container.notifier.canPost()
        onPauseOrDispose {}
    }
    return remember(off, context) { NotificationsNotice(off) { openNotificationSettings(context) } }
}

private inline fun <reified T : ViewModel> factory(crossinline create: () -> T) =
    viewModelFactory { initializer { create() } }

internal fun createViewModel(
    container: AppContainer,
    received: SharedContent? = null,
) = CreateReminderViewModel(
    container.createReminder,
    FirstReminderSchedule(container.clock),
    container.defaultReminderTime,
    container.notifier::canPost,
    { container.preferences.update { it.copy(notificationsRequested = true) } },
    received,
)

@Suppress("VisibleForTests")
private fun argumentsOf(itemId: String) = SavedStateHandle(mapOf(ITEM_ID_ARGUMENT to itemId))

private fun detailViewModel(
    container: AppContainer,
    arguments: SavedStateHandle,
) = ReminderDetailViewModel(
    savedStateHandle = arguments,
    observeDetail = container.reminders::observeDetail,
    ports =
        DetailPorts(
            opener = container.contentOpener,
            deleter = { container.delete(it) },
            completer = { container.complete(it) },
            schedule = container.scheduleStatus,
        ),
    clock = container.clock,
)

private fun editViewModel(
    container: AppContainer,
    arguments: SavedStateHandle,
) = EditReminderViewModel(arguments, container.editReminder, container.reminders, container.defaultReminderTime)

private fun postponeViewModel(
    container: AppContainer,
    arguments: SavedStateHandle,
) = PostponeViewModel(arguments, container.postponeReminder, container.clock, container.defaultReminderTime)
