// SPDX-License-Identifier: AGPL-3.0-or-later

package io.github.creativedean.riffs.ui.create

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import io.github.creativedean.riffs.R
import io.github.creativedean.riffs.reminders.ScheduleError
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.util.Locale

private val PORTUGAL: Locale = Locale.forLanguageTag("pt-PT")
private val DATE_FORMAT: DateTimeFormatter = DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM).withLocale(PORTUGAL)
private val TIME_FORMAT: DateTimeFormatter = DateTimeFormatter.ofPattern("HH:mm")
private val DATE_ERRORS = setOf(ScheduleError.DateRequired, ScheduleError.PastDate)

private enum class Picker { NONE, DATE, TIME }

@Composable
internal fun ScheduleFields(
    uiState: CreateReminderUiState,
    onDateChange: (LocalDate?) -> Unit,
    onTimeChange: (LocalTime) -> Unit,
) {
    var picking by remember { mutableStateOf(Picker.NONE) }
    val scheduleError = uiState.scheduleError
    Row(horizontalArrangement = Arrangement.spacedBy(16.dp), verticalAlignment = Alignment.Top) {
        PickerField(
            label = stringResource(R.string.field_date),
            value = uiState.date?.format(DATE_FORMAT).orEmpty(),
            error = if (scheduleError in DATE_ERRORS) scheduleMessage(scheduleError) else null,
            onClick = { picking = Picker.DATE },
            modifier = Modifier.weight(1f),
        )
        PickerField(
            label = stringResource(R.string.field_time),
            value = uiState.time.format(TIME_FORMAT),
            error = if (scheduleError == ScheduleError.TimeInvalid) scheduleMessage(scheduleError) else null,
            onClick = { picking = Picker.TIME },
            modifier = Modifier.weight(1f),
        )
    }
    when (picking) {
        Picker.DATE -> {
            DateDialog(
                initial = uiState.date,
                onConfirm = {
                    onDateChange(it)
                    picking = Picker.NONE
                },
                onDismiss = { picking = Picker.NONE },
            )
        }

        Picker.TIME -> {
            TimeDialog(
                initial = uiState.time,
                onConfirm = {
                    onTimeChange(it)
                    picking = Picker.NONE
                },
                onDismiss = { picking = Picker.NONE },
            )
        }

        Picker.NONE -> {
            // No picker open.
        }
    }
}

@Composable
@OptIn(ExperimentalMaterial3Api::class)
private fun DateDialog(
    initial: LocalDate?,
    onConfirm: (LocalDate?) -> Unit,
    onDismiss: () -> Unit,
) {
    val state = rememberDatePickerState(initialSelectedDateMillis = initial?.toUtcMillis())
    DatePickerDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(onClick = { onConfirm(state.selectedDateMillis?.toUtcDate()) }) {
                Text(stringResource(R.string.ok))
            }
        },
        dismissButton = { CancelButton(onDismiss) },
    ) { DatePicker(state = state) }
}

@Composable
@OptIn(ExperimentalMaterial3Api::class)
private fun TimeDialog(
    initial: LocalTime,
    onConfirm: (LocalTime) -> Unit,
    onDismiss: () -> Unit,
) {
    val state = rememberTimePickerState(initial.hour, initial.minute, is24Hour = true)
    AlertDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(onClick = { onConfirm(LocalTime.of(state.hour, state.minute)) }) {
                Text(stringResource(R.string.ok))
            }
        },
        dismissButton = { CancelButton(onDismiss) },
        text = { TimePicker(state = state) },
    )
}

/** A read-only field that opens its picker; the whole field is the touch target. */
@Composable
private fun PickerField(
    label: String,
    value: String,
    error: String?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(modifier) {
        OutlinedTextField(
            value = value,
            onValueChange = {},
            readOnly = true,
            label = { Text(label) },
            isError = error != null,
            supportingText = error?.let { { Text(it) } },
            modifier = Modifier.fillMaxWidth(),
        )
        Box(
            Modifier
                .matchParentSize()
                .clickable(role = Role.Button, onClick = onClick),
        )
    }
}

private fun Long.toUtcDate(): LocalDate = Instant.ofEpochMilli(this).atZone(ZoneOffset.UTC).toLocalDate()

private fun LocalDate.toUtcMillis(): Long = atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
