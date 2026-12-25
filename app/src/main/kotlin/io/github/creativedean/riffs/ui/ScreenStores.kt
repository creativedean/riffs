// SPDX-License-Identifier: AGPL-3.0-or-later

package io.github.creativedean.riffs.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.ViewModelStoreOwner

/**
 * One [ViewModelStore] per screen on the stack, so a screen keeps its state across rotation and
 * while another screen is above it, and a new screen never inherits the form of one the user left.
 * A slot is cleared by [reconcile] when the stack gets shorter than its depth or another destination takes it.
 */
internal class ScreenStores : ViewModel() {
    private class Slot(
        val destination: Destination,
        val store: ViewModelStore = ViewModelStore(),
    ) : ViewModelStoreOwner {
        override val viewModelStore: ViewModelStore get() = store
    }

    private val slots = mutableMapOf<Int, Slot>()
    private var data: Any? = null

    /** Clears every screen when [current] is not the data they were built over, and returns it. */
    fun <T : Any> over(current: T): T {
        if (data !== current) reconcile(emptyList())
        data = current
        return current
    }

    /** The owner of the screen at [depth]; composition only reads it, a missing slot is created lazily. */
    fun ownerAt(
        depth: Int,
        destination: Destination,
    ): ViewModelStoreOwner = slots.getOrPut(depth) { Slot(destination) }

    /**
     * Clears every slot the new [stack] no longer shows: those above its top and those another
     * destination took. Called when the stack changes, never during composition.
     */
    fun reconcile(stack: List<Destination>) {
        slots.entries
            .filter { (depth, slot) -> stack.getOrNull(depth) != slot.destination }
            .forEach { (depth, slot) ->
                slots.remove(depth)
                slot.store.clear()
            }
    }

    override fun onCleared() {
        slots.values.forEach { it.store.clear() }
        slots.clear()
    }
}
