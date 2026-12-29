// SPDX-License-Identifier: AGPL-3.0-or-later

package io.github.creativedean.riffs

import android.app.Application
import io.github.creativedean.riffs.backup.AndroidFileGateway
import io.github.creativedean.riffs.backup.MigrationBackup
import io.github.creativedean.riffs.database.LocalData
import io.github.creativedean.riffs.database.RiffsDatabase

/** Holds the dependency graph of the process; the database opens on its first query. */
internal class RiffsApplication : Application() {
    /** The owner of the database; the recovery screen puts a new instance in it. */
    val localData: LocalData by lazy { LocalData(this) }

    /** The backup of the old schema, taken before a destructive migration may run (data-model.md §5). */
    val migrationBackup: MigrationBackup by lazy {
        MigrationBackup(
            databasePath = getDatabasePath(RiffsDatabase.FILE_NAME).path,
            clock = DeviceClock(SystemTimeZone),
            fileGateway = AndroidFileGateway(applicationContext, cacheDir),
        )
    }

    private var graph: AppContainer? = null

    /** The graph over the current database instance, built again only when that instance changes. */
    val container: AppContainer
        @Synchronized get() {
            val database = localData.database
            return graph?.takeIf { it.database === database }
                ?: AppContainer.create(this, database).also { graph = it }
        }
}
