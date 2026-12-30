// SPDX-License-Identifier: AGPL-3.0-or-later

package io.github.creativedean.riffs.ui.create

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.creativedean.riffs.R
import io.github.creativedean.riffs.capture.UrlError
import io.github.creativedean.riffs.items.ItemDetails
import io.github.creativedean.riffs.recurrence.RecurrenceChoice
import io.github.creativedean.riffs.reminders.ScheduleError
import io.github.creativedean.riffs.ui.recurrence.RecurrenceSection
import java.time.LocalDate
import java.time.LocalTime

/** Stateful entry: owns nothing but the wiring; [onCreated] receives the id so the host opens its detail. */
@Composable
internal fun CreateReminderRoute(
    viewModel: CreateReminderViewModel,
    onCreated: (itemId: String) -> Unit,
    onOpenExisting: (itemId: String) -> Unit,
    onCancel: () -> Unit,
    texts: FormTexts = FormTexts(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val request =
        rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
            viewModel.onNotificationsAnswered(promptShown = true)
        }
    // The detail opens only once the rationale, if any, has been answered.
    LaunchedEffect(state.createdItemId, state.askNotifications) {
        state.createdItemId?.takeUnless { state.askNotifications }?.let {
            onCreated(it)
            viewModel.onCreatedHandled()
        }
    }
    if (state.askNotifications) {
        NotificationRationale(
            onContinue = {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    request.launch(Manifest.permission.POST_NOTIFICATIONS)
                } else {
                    viewModel.onNotificationsAnswered()
                }
            },
            onNotNow = viewModel::onNotificationsAnswered,
        )
    }
    CreateReminderScreen(
        uiState = state,
        form =
            FormCallbacks(
                viewModel::onLinkChange,
                viewModel::onDateChange,
                viewModel::onTimeChange,
                viewModel::onRecurrenceChange,
                viewModel::onDetailsChange,
            ),
        submit =
            SubmitCallbacks(
                viewModel::save,
                viewModel::confirmUnknownHost,
                viewModel::dismissUnknownHost,
                onCancel,
                viewModel::save,
                onOpenExisting,
            ),
        texts = texts,
    )
}

/** What the form fields can ask for. */
internal class FormCallbacks(
    val onLinkChange: (String) -> Unit,
    val onDateChange: (LocalDate?) -> Unit,
    val onTimeChange: (LocalTime) -> Unit,
    val onRecurrenceChange: (RecurrenceChoice) -> Unit,
    val onDetailsChange: (ItemDetails) -> Unit,
)

/** What the action bar, the duplicate warning and the unknown-service dialog can ask for. */
internal class SubmitCallbacks(
    val onSave: () -> Unit,
    val onConfirmUnknownHost: () -> Unit,
    val onDismissUnknownHost: () -> Unit,
    val onCancel: () -> Unit,
    val onSaveAnyway: () -> Unit,
    val onOpenExisting: (itemId: String) -> Unit,
)

/** The strings that differ between the create and the edit screen. */
internal class FormTexts(
    @StringRes val titleRes: Int = R.string.create,
    @StringRes val saveRes: Int = R.string.save,
    @StringRes val storageErrorRes: Int = R.string.save_error,
    @StringRes val noticeRes: Int? = null,
    /** SCR-007: explains, next to the repeat choice, what saving does to the next occurrences. */
    @StringRes val recurrenceNoticeRes: Int? = null,
    /** SCR-003: the already formatted line that names where a shared link came from. */
    val receivedFrom: String? = null,
)

/** The create form; the edit screen reuses it with its own title and storage-error message (SCR-007). */
@Composable
internal fun CreateReminderScreen(
    uiState: CreateReminderUiState,
    form: FormCallbacks,
    submit: SubmitCallbacks,
    texts: FormTexts = FormTexts(),
) {
    Scaffold(
        modifier = Modifier.fillMaxSize(),
        bottomBar = { ActionBar(uiState, texts, submit.onSave, submit.onCancel) },
    ) { padding ->
        Column(
            modifier =
                Modifier
                    .padding(padding)
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Text(stringResource(texts.titleRes), style = MaterialTheme.typography.headlineSmall)
            texts.noticeRes?.let { Text(stringResource(it), style = MaterialTheme.typography.bodyMedium) }
            texts.receivedFrom?.let { Text(it, style = MaterialTheme.typography.bodyMedium) }
            LinkField(uiState, form.onLinkChange)
            if (uiState.navigationWarning) {
                Text(stringResource(R.string.navigation_warning), style = MaterialTheme.typography.bodyMedium)
            }
            uiState.duplicateOf?.let { DuplicateWarning(it, submit.onOpenExisting, submit.onSaveAnyway) }
            NameField(uiState.details, form.onDetailsChange)
            ScheduleFields(uiState, form.onDateChange, form.onTimeChange)
            RecurrenceSection(uiState.recurrence, form.onRecurrenceChange)
            texts.recurrenceNoticeRes?.let {
                Text(
                    stringResource(it),
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                )
            }
            TypeAndNotesFields(uiState.details, form.onDetailsChange)
        }
    }
    uiState.unknownHost?.let { UnknownHostDialog(it, submit.onConfirmUnknownHost, submit.onDismissUnknownHost) }
}

@Composable
private fun LinkField(
    uiState: CreateReminderUiState,
    onLinkChange: (String) -> Unit,
) {
    OutlinedTextField(
        value = uiState.link,
        onValueChange = onLinkChange,
        modifier = Modifier.fillMaxWidth(),
        label = { Text(stringResource(R.string.field_link)) },
        isError = uiState.linkError != null,
        supportingText = uiState.linkError?.let { { Text(linkMessage(it)) } },
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri),
    )
}

@Composable
private fun ActionBar(
    uiState: CreateReminderUiState,
    texts: FormTexts,
    onSave: () -> Unit,
    onCancel: () -> Unit,
) {
    Column(
        modifier = Modifier.fillMaxWidth().imePadding().padding(PaddingValues(16.dp)),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        summary(uiState, texts.storageErrorRes)?.let {
            Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium)
        }
        Button(
            onClick = onSave,
            enabled = !uiState.saving,
            modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp),
        ) {
            if (uiState.saving) CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
            Text(stringResource(texts.saveRes))
        }
        TextButton(onClick = onCancel, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
            Text(stringResource(R.string.cancel))
        }
    }
}

/** The one-line summary of the first error above Save (CMP-014): the link first, then the schedule, then storage. */
@Composable
private fun summary(
    uiState: CreateReminderUiState,
    @StringRes storageErrorRes: Int,
): String? =
    when {
        uiState.linkError != null -> linkMessage(uiState.linkError)
        uiState.scheduleError != null -> scheduleMessage(uiState.scheduleError)
        uiState.storageFailed -> stringResource(storageErrorRes)
        else -> null
    }

@Composable
private fun linkMessage(error: UrlError): String =
    when (error) {
        UrlError.InvalidUrl -> stringResource(R.string.invalid_url)
        UrlError.LinkRequired -> stringResource(R.string.link_required)
    }

@Composable
internal fun scheduleMessage(error: ScheduleError?): String =
    when (error) {
        ScheduleError.DateRequired -> stringResource(R.string.date_required)
        ScheduleError.TimeInvalid -> stringResource(R.string.time_invalid)
        ScheduleError.PastDate -> stringResource(R.string.past_date)
        null -> ""
    }

/** CMP-009: non-blocking; the form's Save stays the only filled button. */
@Composable
private fun DuplicateWarning(
    existingItemId: String,
    onOpenExisting: (String) -> Unit,
    onSaveAnyway: () -> Unit,
) {
    Column(
        modifier = Modifier.fillMaxWidth().semantics { liveRegion = LiveRegionMode.Polite },
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(stringResource(R.string.duplicate_title), style = MaterialTheme.typography.titleMedium)
        Text(stringResource(R.string.duplicate_body), style = MaterialTheme.typography.bodyMedium)
        OutlinedButton(
            onClick = { onOpenExisting(existingItemId) },
            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
        ) { Text(stringResource(R.string.duplicate_open_existing)) }
        TextButton(onClick = onSaveAnyway, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
            Text(stringResource(R.string.duplicate_save_anyway))
        }
    }
}

@Composable
private fun UnknownHostDialog(
    host: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.domain_unknown_title)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(host, style = MaterialTheme.typography.titleMedium)
                Text(stringResource(R.string.domain_unknown_body))
            }
        },
        confirmButton = {
            TextButton(onClick = onConfirm) { Text(stringResource(R.string.domain_unknown_confirm)) }
        },
        dismissButton = { CancelButton(onDismiss) },
    )
}

@Composable
internal fun CancelButton(onClick: () -> Unit) {
    TextButton(onClick = onClick) { Text(stringResource(R.string.cancel)) }
}
