// SPDX-License-Identifier: AGPL-3.0-or-later

package io.github.creativedean.riffs.database

import android.content.Context
import android.database.SQLException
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
) {
    private val current = MutableStateFlow(RiffsDatabase.open(context))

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

    /** Opens, and migrates, the file; false when it cannot be read. Nothing is removed. */
    suspend fun open(): Boolean = replacing.withLock { openCurrent() }

    /**
     * Closes the file and opens the same one again, only while it cannot be read: closing a readable
     * instance would break the screens of the other activity.
     */
    suspend fun reopen(): Boolean =
        replacing.withLock {
            if (openCurrent()) return@withLock true
            withContext(dispatcher) {
                database.close()
                current.value = RiffsDatabase.open(context)
            }
            openCurrent()
        }

    /**
     * Removes the database file and its journals, only while it still cannot be read: a confirmation
     * may be older than a recovery made by the other activity. False when nothing was removed.
     */
    suspend fun delete(): Boolean =
        replacing.withLock {
            if (openCurrent()) return@withLock false
            withContext(dispatcher) {
                database.close()
                context.deleteDatabase(RiffsDatabase.FILE_NAME)
                val gone = !context.getDatabasePath(RiffsDatabase.FILE_NAME).exists()
                if (gone) deletions++
                current.value = RiffsDatabase.open(context)
                gone
            }
        }

    private suspend fun openCurrent(): Boolean =
        withContext(dispatcher) {
            val database = database
            try {
                database.openHelper.writableDatabase
                !database.damaged.value
            } catch (_: SQLException) {
                false
            } catch (_: IllegalStateException) {
                // Room's refusal of a schema it cannot verify or has no migration for.
                false
            }
        }
}
