// SPDX-License-Identifier: AGPL-3.0-or-later

package io.github.creativedean.riffs.database

import android.database.SQLException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch

/** A write the database refused. Domain packages catch this instead of a platform exception. */
internal class StorageFailure(
    cause: Throwable,
) : Exception(cause)

/** Runs [block] and turns the platform's [SQLException] into a [StorageFailure]. */
internal inline fun <T> storageGuarded(block: () -> T): T =
    try {
        block()
    } catch (failure: SQLException) {
        throw StorageFailure(failure)
    }

/** Turns the platform's [SQLException] raised while collecting this flow into a [StorageFailure]. */
internal fun <T> Flow<T>.storageGuarded(): Flow<T> =
    catch { failure -> throw if (failure is SQLException) StorageFailure(failure) else failure }
