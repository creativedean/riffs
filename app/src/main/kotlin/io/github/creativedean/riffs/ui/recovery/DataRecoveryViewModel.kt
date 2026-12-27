// SPDX-License-Identifier: AGPL-3.0-or-later

package io.github.creativedean.riffs.ui.recovery

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.github.creativedean.riffs.database.LocalData
import io.github.creativedean.riffs.database.OpenResult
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
        // The other activity may replace the instance while this screen stays on.
        viewModelScope.launch { data.instance.collect { recheck() } }
        viewModelScope.launch {
            data.damaged.collect { damaged ->
                if (damaged && state.value !is DataRecoveryUiState.Damaged) {
                    state.value = DataRecoveryUiState.Damaged()
                }
            }
        }
    }

    /** The other activity may have recovered the data meanwhile, or a temporary failure may be over. */
    fun recheck() {
        if (!state.value.blocked) return
        viewModelScope.launch {
            val found = data.open()
            val shown = state.value
            if (!shown.blocked) return@launch
            // Found again as damaged: the open confirmation stays.
            if (found == OpenResult.DAMAGED && shown is DataRecoveryUiState.Damaged) return@launch
            state.value = found.toState()
            if (found == OpenResult.READABLE && shown == DataRecoveryUiState.Unavailable) onRecovered()
        }
    }

    fun retry() {
        if (!state.value.blocked) return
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
            if (data.delete()) onDeleted()
            data.open()
        }
    }

    /** [then] runs only once the state is ready, so damage it finds still replaces the state. */
    private fun attempt(
        then: suspend () -> Unit = {},
        open: suspend () -> OpenResult,
    ) {
        state.value = DataRecoveryUiState.Opening
        viewModelScope.launch {
            val found = open()
            state.value = found.toState()
            if (found == OpenResult.READABLE) then()
        }
    }

    private val DataRecoveryUiState.blocked: Boolean
        get() = this is DataRecoveryUiState.Damaged || this == DataRecoveryUiState.Unavailable

    private fun OpenResult.toState(): DataRecoveryUiState =
        when (this) {
            OpenResult.READABLE -> DataRecoveryUiState.Ready
            OpenResult.UNAVAILABLE -> DataRecoveryUiState.Unavailable
            OpenResult.DAMAGED -> DataRecoveryUiState.Damaged()
        }
}
