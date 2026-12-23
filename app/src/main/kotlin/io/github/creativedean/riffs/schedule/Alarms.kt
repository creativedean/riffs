// SPDX-License-Identifier: AGPL-3.0-or-later

package io.github.creativedean.riffs.schedule

import io.github.creativedean.riffs.notification.Notifier
import io.github.creativedean.riffs.reminders.ReminderEvents
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.withContext
import java.time.LocalDateTime

internal enum class SyncResult {
    /** The alarm now matches the stored schedule. */
    Scheduled,

    /** The reminder has no future date, so no alarm is held. */
    NothingToSchedule,

    /** The platform refused the alarm; the reminder is kept and can be synced again. */
    Failed,
}

/** What the forms need from the schedule: bring the item's alarm in line with what was just stored. */
internal fun interface AlarmSync {
    suspend fun sync(itemId: String): SyncResult
}

/** The two platform seams the alarm schedule drives. */
internal class AlarmPorts(
    val scheduler: Scheduler,
    val notifier: Notifier,
)

/**
 * Keeps the platform alarm in line with the stored reminder. The database is the source of truth;
 * the alarm is a rebuildable representation (docs/ARCHITECTURE.md, flow 2), so every write to a
 * reminder ends in [sync] and every alarm that fires re-reads the reminder before it presents.
 *
 * The items whose last [sync] was refused are remembered for the life of the process, so the detail
 * can say so and offer a retry (FR-NOT-001). Rebuilding the alarms of a new process is the recovery
 * issue (#26).
 */
internal class Alarms(
    private val events: ReminderEvents,
    private val ports: AlarmPorts,
    private val dispatcher: CoroutineDispatcher = Dispatchers.IO,
) : AlarmSync {
    private val scheduler get() = ports.scheduler
    private val notifier get() = ports.notifier
    private val refused = MutableStateFlow<Set<String>>(emptySet())

    /** Whether the last attempt to schedule [itemId] was refused; it turns false once a sync succeeds. */
    fun scheduleFailed(itemId: String): Flow<Boolean> = refused.map { itemId in it }.distinctUntilChanged()

    /** Makes the item's one alarm match its next event; cancels it when there is none. */
    override suspend fun sync(itemId: String): SyncResult {
        val next = events.nextEvent(itemId)
        val result =
            if (next == null) {
                scheduler.cancel(itemId)
                SyncResult.NothingToSchedule
            } else {
                try {
                    scheduler.schedule(itemId, next)
                    SyncResult.Scheduled
                } catch (_: ScheduleFailure) {
                    SyncResult.Failed
                }
            }
        refused.update { if (result == SyncResult.Failed) it + itemId else it - itemId }
        return result
    }

    /** The item is gone or finished: drops its alarm and its notification. */
    fun cancel(itemId: String) {
        scheduler.cancel(itemId)
        notifier.dismiss(itemId)
        refused.update { it - itemId }
    }

    /**
     * An alarm fired for [occurrenceLocal]. The next event is settled first, so a failure to post
     * never loses the following alarm; then the notification is presented only if that key is still
     * the current one. A stale alarm presents nothing.
     */
    suspend fun fire(
        itemId: String,
        occurrenceLocal: LocalDateTime,
    ) = withContext(dispatcher) {
        val entry = events.onAlarm(itemId, occurrenceLocal)
        sync(itemId)
        if (entry != null) notifier.post(entry)
    }
}
