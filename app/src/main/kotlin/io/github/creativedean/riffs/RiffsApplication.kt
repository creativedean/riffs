// SPDX-License-Identifier: AGPL-3.0-or-later

package io.github.creativedean.riffs

import android.app.Application

/** Holds the dependency graph for the life of the process; the database opens on its first query. */
internal class RiffsApplication : Application() {
    val container: AppContainer by lazy { AppContainer.create(this) }
}
