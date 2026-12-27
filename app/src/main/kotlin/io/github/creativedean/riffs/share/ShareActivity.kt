// SPDX-License-Identifier: AGPL-3.0-or-later

package io.github.creativedean.riffs.share

import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.text.Html
import android.text.style.URLSpan
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import io.github.creativedean.riffs.AppContainer
import io.github.creativedean.riffs.R
import io.github.creativedean.riffs.RiffsApplication
import io.github.creativedean.riffs.capture.Capture
import io.github.creativedean.riffs.capture.SharedContent
import io.github.creativedean.riffs.notification.openReminderIntent
import io.github.creativedean.riffs.ui.create.CreateReminderRoute
import io.github.creativedean.riffs.ui.create.FormTexts
import io.github.creativedean.riffs.ui.createViewModel
import io.github.creativedean.riffs.ui.recovery.DataRecoveryGate

/**
 * The share target (SCR-003): reads one `ACTION_SEND` text and hosts the create form filled in with
 * it, over the application that shared. It is exported, so every extra is treated as untrusted.
 */
internal class ShareActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (intent.action != Intent.ACTION_SEND) {
            finish()
            return
        }
        val shared =
            Capture().extract(
                intent.getCharSequenceExtra(Intent.EXTRA_TEXT)?.toString(),
                intent.getCharSequenceExtra(Intent.EXTRA_HTML_TEXT)?.toString(),
                ::decodeHtml,
            )
        val texts = FormTexts(receivedFrom = receivedFrom())
        setContent {
            MaterialTheme {
                Surface(modifier = Modifier.fillMaxSize().safeDrawingPadding()) {
                    if (shared == SharedContent.TooLarge) {
                        TooLargeDialog(::finish)
                    } else {
                        DataRecoveryGate(application as RiffsApplication) { Form(it, shared, texts) }
                    }
                }
            }
        }
    }

    @Composable
    private fun Form(
        container: AppContainer,
        shared: SharedContent,
        texts: FormTexts,
    ) {
        CreateReminderRoute(
            // Keyed by the graph: a form from before a recovery would save into a closed database.
            viewModel =
                viewModel(
                    key = System.identityHashCode(container).toString(),
                    factory = viewModelFactory { initializer { createViewModel(container, shared) } },
                ),
            onCreated = ::openReminder,
            onOpenExisting = ::openReminder,
            onCancel = ::finish,
            texts = texts,
        )
    }

    private fun openReminder(itemId: String) {
        startActivity(openReminderIntent(this, itemId))
        finish()
    }

    private fun receivedFrom(): String {
        val source = referrer?.takeIf { it.scheme == "android-app" }?.host
        val label = source?.let(::applicationLabel)
        return if (label == null) getString(R.string.shared_from_unknown) else getString(R.string.shared_from, label)
    }

    @Suppress("DEPRECATION") // The replacement needs API 33; minSdk is 26.
    private fun applicationLabel(packageName: String): String? =
        try {
            packageManager.getApplicationInfo(packageName, 0).loadLabel(packageManager).toString()
        } catch (_: PackageManager.NameNotFoundException) {
            null
        }
}

/** The text of [html] without rendering it, with the target of each link written before its label. */
private fun decodeHtml(html: String): String {
    val parsed = Html.fromHtml(html, Html.FROM_HTML_MODE_LEGACY)
    val decoded = StringBuilder(parsed)
    parsed
        .getSpans(0, parsed.length, URLSpan::class.java)
        .sortedByDescending { parsed.getSpanStart(it) }
        .forEach { decoded.insert(parsed.getSpanStart(it), " ${it.url} ") }
    return decoded.toString()
}

@Composable
private fun TooLargeDialog(onClose: () -> Unit) {
    AlertDialog(
        onDismissRequest = onClose,
        title = { Text(stringResource(R.string.share_too_large_title)) },
        text = { Text(stringResource(R.string.share_too_large)) },
        confirmButton = { TextButton(onClick = onClose) { Text(stringResource(R.string.ok)) } },
    )
}
