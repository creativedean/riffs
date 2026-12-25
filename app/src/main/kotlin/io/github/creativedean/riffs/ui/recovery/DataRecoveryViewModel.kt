// SPDX-License-Identifier: AGPL-3.0-or-later

package io.github.creativedean.riffs.ui.recovery

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.github.creativedean.riffs.database.LocalData
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * State of the data recovery gate (SCR-015). [onDeleted] runs after the file is gone and
 * [onRecovered] after a retry reads it again.
 */
internal class DataRecoveryViewModel(
    private val data: LocalData,
    private val onDeleted: () -> Unit,
    private val onRecovered: suspend () -> Unit,
) : ViewModel() {
    private val state = MutableStateFlow<DataRecoveryUiState>(DataRecoveryUiState.Opening)
    val uiState: StateFlow<DataRecoveryUiState> = state.asStateFlow()

    init {
        attempt { data.open() }
        viewModelScope.launch {
            data.damaged.collect { damaged ->
                if (damaged && state.value !is DataRecoveryUiState.Damaged) {
                    state.value = DataRecoveryUiState.Damaged()
                }
            }
        }
    }

    /**
     * The screen is shown again: the other activity may have recovered the data meanwhile, and a
     * confirmation left here must not delete what was saved since. Nothing is closed or removed.
     */
    fun recheck() {
        if (state.value !is DataRecoveryUiState.Damaged) return
        viewModelScope.launch {
            if (data.open() && state.value is DataRecoveryUiState.Damaged) state.value = DataRecoveryUiState.Ready
        }
    }

    fun retry() {
        if (state.value !is DataRecoveryUiState.Damaged) return
        attempt(then = onRecovered) { data.reopen() }
    }

    fun requestDelete() {
        if (state.value is DataRecoveryUiState.Damaged) state.value = DataRecoveryUiState.Damaged(true)
    }

    fun keepData() {
        if (state.value is DataRecoveryUiState.Damaged) state.value = DataRecoveryUiState.Damaged()
    }

    /** Deletes only from the open confirmation, so one action alone never removes anything. */
    fun confirmDelete() {
        if (state.value != DataRecoveryUiState.Damaged(confirmingDelete = true)) return
        attempt {
            val deleted = data.delete()
            if (deleted) onDeleted()
            deleted && data.open()
        }
    }

    /** [then] runs only once the state is ready, so damage it finds still replaces the state. */
    private fun attempt(
        then: suspend () -> Unit = {},
        open: suspend () -> Boolean,
    ) {
        state.value = DataRecoveryUiState.Opening
        viewModelScope.launch {
            if (open()) {
                state.value = DataRecoveryUiState.Ready
                then()
            } else {
                state.value = DataRecoveryUiState.Damaged()
            }
        }
    }
}
