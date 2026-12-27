// SPDX-License-Identifier: AGPL-3.0-or-later

package io.github.creativedean.riffs.ui

/** The screens of the application. A reminder is always named by its item id. */
internal sealed interface Destination {
    data object Reminders : Destination

    data object Create : Destination

    data object Settings : Destination

    data object About : Destination

    data class Detail(
        val itemId: String,
    ) : Destination

    data class Edit(
        val itemId: String,
    ) : Destination

    data class Postpone(
        val itemId: String,
    ) : Destination

    /** The item this screen shows, or null for a screen that belongs to no reminder. */
    val owner: String?
        get() =
            when (this) {
                is Detail -> itemId
                is Edit -> itemId
                is Postpone -> itemId
                Reminders, Create, Settings, About -> null
            }
}

/**
 * The navigation state: an immutable stack whose bottom is always the reminders list. Every
 * operation returns a new stack, so the host holds one value and the rules stay testable without
 * Compose.
 */
internal data class BackStack(
    val entries: List<Destination> = listOf(Destination.Reminders),
) {
    val current: Destination get() = entries.last()

    val canPop: Boolean get() = entries.size > 1

    fun push(destination: Destination): BackStack = copy(entries = entries + destination)

    /** Leaves the list where it is: the bottom entry is never popped. */
    fun pop(): BackStack = if (canPop) copy(entries = entries.dropLast(1)) else this

    fun replaceCurrent(destination: Destination): BackStack = copy(entries = entries.dropLast(1) + destination)

    /** Drops every screen of a reminder that no longer exists; the list stays. */
    fun without(itemId: String): BackStack = copy(entries = entries.filterNot { it.owner == itemId })

    /** The form kept by the platform across a process restart. */
    fun save(): List<String> =
        entries.mapNotNull { entry ->
            when (entry) {
                Destination.Reminders -> null
                Destination.Create -> CREATE
                Destination.Settings -> SETTINGS
                Destination.About -> ABOUT
                is Destination.Detail -> "$DETAIL${entry.itemId}"
                is Destination.Edit -> "$EDIT${entry.itemId}"
                is Destination.Postpone -> "$POSTPONE${entry.itemId}"
            }
        }

    companion object {
        private const val CREATE = "create"
        private const val SETTINGS = "settings"
        private const val ABOUT = "about"
        private const val DETAIL = "detail:"
        private const val EDIT = "edit:"
        private const val POSTPONE = "postpone:"

        /** The stack of a launch that names a reminder (a tapped notification): its detail over the list. */
        fun opening(itemId: String?): BackStack =
            if (itemId == null) BackStack() else BackStack(listOf(Destination.Reminders, Destination.Detail(itemId)))

        /** An unreadable saved stack is not trusted: the user lands on the list. */
        fun restore(saved: List<String>): BackStack {
            val destinations = saved.map { it.toDestination() }
            return if (null in destinations) {
                BackStack()
            } else {
                BackStack(listOf(Destination.Reminders) + destinations.filterNotNull())
            }
        }

        private fun String.toDestination(): Destination? =
            when {
                this == CREATE -> Destination.Create
                this == SETTINGS -> Destination.Settings
                this == ABOUT -> Destination.About
                startsWith(DETAIL) -> Destination.Detail(removePrefix(DETAIL))
                startsWith(EDIT) -> Destination.Edit(removePrefix(EDIT))
                startsWith(POSTPONE) -> Destination.Postpone(removePrefix(POSTPONE))
                else -> null
            }
    }
}

/** The `SavedStateHandle` key under which a screen receives the id of the reminder it shows. */
internal const val ITEM_ID_ARGUMENT = "itemId"
