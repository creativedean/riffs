// SPDX-License-Identifier: AGPL-3.0-or-later

package io.github.creativedean.riffs.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.ViewModelStoreOwner

/**
 * One [ViewModelStore] per screen on the stack, so a screen keeps its state across rotation and
 * while another screen is above it, and a new screen never inherits the form of one the user left.
 * A slot is cleared when the stack gets shorter than its depth or another destination takes it.
 */
internal class ScreenStores : ViewModel() {
    private class Slot(
        val destination: Destination,
        val store: ViewModelStore = ViewModelStore(),
    ) : ViewModelStoreOwner {
        override val viewModelStore: ViewModelStore get() = store
    }

    private val slots = mutableMapOf<Int, Slot>()

    fun ownerAt(
        depth: Int,
        destination: Destination,
    ): ViewModelStoreOwner {
        val slot = slots[depth]
        if (slot != null && slot.destination == destination) return slot
        slot?.store?.clear()
        return Slot(destination).also { slots[depth] = it }
    }

    /** Clears the screens above a stack of [size] entries, after a pop or a removal. */
    fun trim(size: Int) {
        slots.keys.filter { it >= size }.forEach { slots.remove(it)?.store?.clear() }
    }

    override fun onCleared() {
        slots.values.forEach { it.store.clear() }
        slots.clear()
    }
}
