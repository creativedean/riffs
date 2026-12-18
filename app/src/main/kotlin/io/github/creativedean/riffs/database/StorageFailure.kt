// SPDX-License-Identifier: AGPL-3.0-or-later

package io.github.creativedean.riffs.database

import android.database.SQLException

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
