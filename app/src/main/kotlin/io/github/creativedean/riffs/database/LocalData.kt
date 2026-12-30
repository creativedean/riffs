// SPDX-License-Identifier: AGPL-3.0-or-later

package io.github.creativedean.riffs.database

import android.content.Context
import android.database.SQLException
import android.database.sqlite.SQLiteAccessPermException
import android.database.sqlite.SQLiteCantOpenDatabaseException
import android.database.sqlite.SQLiteDatabaseLockedException
import android.database.sqlite.SQLiteDiskIOException
import android.database.sqlite.SQLiteFullException
import android.database.sqlite.SQLiteOutOfMemoryException
import android.database.sqlite.SQLiteReadOnlyDatabaseException
import android.database.sqlite.SQLiteTableLockedException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

/**
 * The owner of the open database, and what the recovery screen does to its file (FR-BKP-007). Room
 * cannot reopen an instance it has closed, so [reopen] and [delete] put a new one in [database].
 */
internal class LocalData(
    private val context: Context,
    private val dispatcher: CoroutineDispatcher = Dispatchers.IO,
    private val openDatabase: (Context) -> RiffsDatabase = { RiffsDatabase.open(it) },
    private val openMigrating: (Context) -> RiffsDatabase = { RiffsDatabase.open(it, allowDestructive = true) },
    private val destructivePending: () -> Boolean = { RiffsDatabase.hasPendingDestructiveMigration(context) },
) {
    // The flag is set before any path can query the instance: the alarm paths run without a screen.
    private val current =
        MutableStateFlow(
            openDatabase(context).also { instance ->
                instance.awaitingMigration.value = destructivePending()
            },
        )

    /** Both activities act on the same file: one opening or replacement of the instance at a time. */
    private val replacing = Mutex()

    /** Emits again when the instance is replaced, by this screen or by the other activity's. */
    val instance: StateFlow<RiffsDatabase> = current.asStateFlow()

    val database: RiffsDatabase get() = current.value

    /** How many times the file was deleted in this process: what was saved before no longer applies. */
    @Volatile
    var deletions = 0
        private set

    /** True once SQLite reports the file of the current instance as corrupt or not a database (D-039). */
    @OptIn(ExperimentalCoroutinesApi::class)
    val damaged: Flow<Boolean> = current.flatMapLatest { it.damaged }

    /** Opens, and migrates, the file. Nothing is removed. */
    suspend fun open(): OpenResult = replacing.withLock { openCurrent() }

    /**
     * Runs a pending destructive migration, only after the caller exported a backup and the user
     * confirmed it. Without a destructive migration pending, it opens the file as [open] does.
     */
    suspend fun migrate(): OpenResult =
        replacing.withLock {
            if (!destructivePending()) return@withLock openCurrent()
            withContext(dispatcher) {
                database.close()
                current.value = openMigrating(context)
            }
            openCurrent(allowDestructive = true)
        }

    /**
     * Closes the file and opens the same one again, only while it cannot be read: closing a readable
     * instance would break the screens of the other activity.
     */
    suspend fun reopen(): OpenResult =
        replacing.withLock {
            if (openCurrent() == OpenResult.READABLE) return@withLock OpenResult.READABLE
            withContext(dispatcher) {
                database.close()
                current.value = openDatabase(context)
            }
            openCurrent()
        }

    /**
     * Removes the database file and its journals, only while it is still damaged: a confirmation may be
     * older than a recovery made by the other activity, or than a temporary failure. False when nothing was removed.
     */
    suspend fun delete(): Boolean =
        replacing.withLock {
            if (openCurrent() != OpenResult.DAMAGED) return@withLock false
            withContext(dispatcher) {
                database.close()
                context.deleteDatabase(RiffsDatabase.FILE_NAME)
                val gone = !context.getDatabasePath(RiffsDatabase.FILE_NAME).exists()
                if (gone) deletions++
                current.value = openDatabase(context)
                gone
            }
        }

    private suspend fun openCurrent(allowDestructive: Boolean = false): OpenResult =
        withContext(dispatcher) {
            val database = database
            if (!allowDestructive && destructivePending()) {
                database.awaitingMigration.value = true
                return@withContext OpenResult.MIGRATION_REQUIRED
            }
            database.awaitingMigration.value = false
            try {
                database.openHelper.writableDatabase
                if (database.damaged.value) OpenResult.DAMAGED else OpenResult.READABLE
            } catch (failure: SQLException) {
                if (failure.isTemporary()) OpenResult.UNAVAILABLE else OpenResult.DAMAGED
            } catch (_: IllegalStateException) {
                // Room's refusal of a schema it cannot verify or has no migration for.
                OpenResult.DAMAGED
            }
        }

    /** Refusals by the device or the storage. Anything else still counts as damage (D-039). */
    private fun SQLException.isTemporary(): Boolean =
        when (this) {
            is SQLiteFullException,
            is SQLiteDiskIOException,
            is SQLiteCantOpenDatabaseException,
            is SQLiteDatabaseLockedException,
            is SQLiteTableLockedException,
            is SQLiteOutOfMemoryException,
            is SQLiteReadOnlyDatabaseException,
            is SQLiteAccessPermException,
            -> true

            else -> false
        }
}
