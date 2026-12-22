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
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewmodel.compose.LocalViewModelStoreOwner
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import io.github.creativedean.riffs.AppContainer
import io.github.creativedean.riffs.reminders.FirstReminderSchedule
import io.github.creativedean.riffs.ui.create.CreateReminderRoute
import io.github.creativedean.riffs.ui.create.CreateReminderViewModel
import io.github.creativedean.riffs.ui.detail.ReminderDetailRoute
import io.github.creativedean.riffs.ui.detail.ReminderDetailViewModel
import io.github.creativedean.riffs.ui.edit.EditReminderRoute
import io.github.creativedean.riffs.ui.edit.EditReminderViewModel

private val BackStackSaver = Saver<BackStack, List<String>>(save = { it.save() }, restore = { BackStack.restore(it) })

/**
 * The composition root of the interface: the navigation between the screens and the wiring of each
 * view model to the [container]. A screen holds no reference to another; it reports what the user
 * did and this host decides where to go.
 */
@Composable
internal fun RiffsApp(
    container: AppContainer,
    modifier: Modifier = Modifier,
) {
    val stores: ScreenStores = viewModel()
    var stack by rememberSaveable(stateSaver = BackStackSaver) { mutableStateOf(BackStack()) }
    val navigate = { next: BackStack ->
        stack = next
        stores.reconcile(next.entries)
    }
    BackHandler(enabled = stack.canPop) { navigate(stack.pop()) }

    Surface(modifier = modifier.fillMaxSize().safeDrawingPadding()) {
        val destination = stack.current
        CompositionLocalProvider(
            LocalViewModelStoreOwner provides stores.ownerAt(stack.entries.lastIndex, destination),
        ) {
            Screen(destination, container, stack, navigate)
        }
    }
}

@Composable
private fun Screen(
    destination: Destination,
    container: AppContainer,
    stack: BackStack,
    navigate: (BackStack) -> Unit,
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
            )
        }

        Destination.Create -> {
            CreateReminderRoute(
                viewModel = viewModel(factory = factory { createViewModel(container) }),
                onCreated = { navigate(stack.replaceCurrent(Destination.Detail(it))) },
                onOpenExisting = { navigate(stack.push(Destination.Detail(it))) },
                onCancel = { navigate(stack.pop()) },
            )
        }

        is Destination.Detail -> {
            ReminderDetailRoute(
                viewModel =
                    viewModel(
                        factory = factory { detailViewModel(container, argumentsOf(destination.itemId)) },
                    ),
                onEdit = { navigate(stack.push(Destination.Edit(destination.itemId))) },
                onGone = { navigate(stack.without(destination.itemId)) },
            )
        }

        is Destination.Edit -> {
            EditReminderRoute(
                viewModel = viewModel(factory = factory { editViewModel(container, argumentsOf(destination.itemId)) }),
                onSaved = { navigate(stack.pop()) },
                onGone = { navigate(stack.without(destination.itemId)) },
                onOpenExisting = { navigate(stack.push(Destination.Detail(it))) },
                onCancel = { navigate(stack.pop()) },
            )
        }
    }
}

private inline fun <reified T : ViewModel> factory(crossinline create: () -> T) =
    viewModelFactory { initializer { create() } }

private fun createViewModel(container: AppContainer) =
    CreateReminderViewModel(
        container.createReminder,
        FirstReminderSchedule(container.clock),
        container.defaultReminderTime,
    )

@Suppress("VisibleForTests")
private fun argumentsOf(itemId: String) = SavedStateHandle(mapOf(ITEM_ID_ARGUMENT to itemId))

private fun detailViewModel(
    container: AppContainer,
    arguments: SavedStateHandle,
) = ReminderDetailViewModel(
    savedStateHandle = arguments,
    observeDetail = container.reminders::observeDetail,
    opener = container.contentOpener,
    deleter = { container.reminders.delete(it) },
    clock = container.clock,
)

private fun editViewModel(
    container: AppContainer,
    arguments: SavedStateHandle,
) = EditReminderViewModel(arguments, container.editReminder, container.reminders, container.defaultReminderTime)
