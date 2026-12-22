// SPDX-License-Identifier: AGPL-3.0-or-later

package io.github.creativedean.riffs.schedule

/** The fake behind the [AlarmSync] seam: records which items were synced and answers [result]. */
internal class RecordingSync(
    var result: SyncResult = SyncResult.Scheduled,
) : AlarmSync {
    val synced = mutableListOf<String>()

    override suspend fun sync(itemId: String): SyncResult {
        synced += itemId
        return result
    }
}
