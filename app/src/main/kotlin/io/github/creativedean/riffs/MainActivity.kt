// SPDX-License-Identifier: AGPL-3.0-or-later

package io.github.creativedean.riffs

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.material3.MaterialTheme
import androidx.lifecycle.lifecycleScope
import io.github.creativedean.riffs.notification.openItemIdOf
import io.github.creativedean.riffs.ui.RiffsApp
import kotlinx.coroutines.launch

/** The launcher activity: the one window of the application, hosting every screen. */
internal class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val container = (application as RiffsApplication).container
        val openItemId = openItemIdOf(intent)
        setContent { MaterialTheme { RiffsApp(container, openItemId = openItemId) } }
    }

    override fun onResume() {
        super.onResume()
        val alarms = (application as RiffsApplication).container.alarms
        lifecycleScope.launch { alarms.onForeground() }
    }
}
