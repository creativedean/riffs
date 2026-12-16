// SPDX-License-Identifier: AGPL-3.0-or-later

package io.github.creativedean.riffs

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.material3.MaterialTheme
import io.github.creativedean.riffs.ui.RiffsApp

/** The launcher activity: the one window of the application, hosting every screen. */
internal class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val container = (application as RiffsApplication).container
        setContent { MaterialTheme { RiffsApp(container) } }
    }
}
