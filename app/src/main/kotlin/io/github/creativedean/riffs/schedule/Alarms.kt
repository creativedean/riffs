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
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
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
 * reminder ends in [sync] and every alarm that fires re-reads the reminder before it presents. When
 * the system drops or misplaces the alarms, [rescheduleAll] rebuilds them from the database.
 *
 * The items whose last [sync] was refused are remembered for the life of the process, so the detail
 * can say so and offer a retry (FR-NOT-001); a new process learns them again on its first rebuild.
 */
internal class Alarms(
    private val events: ReminderEvents,
    private val ports: AlarmPorts,
    private val dispatcher: CoroutineDispatcher = Dispatchers.IO,
) : AlarmSync,
    ScheduleRebuilder {
    private val scheduler get() = ports.scheduler
    private val notifier get() = ports.notifier
    private val refused = MutableStateFlow<Set<String>>(emptySet())

    // Reading the next event and placing its alarm is one step, so a rebuild cannot undo a newer write.
    private val placing = Mutex()

    // Whether notifications were on at the last foreground rebuild of this process; null before it.
    private var rebuiltWhilePosting: Boolean? = null

    /** Whether the last attempt to schedule [itemId] was refused; it turns false once a sync succeeds. */
    fun scheduleFailed(itemId: String): Flow<Boolean> = refused.map { itemId in it }.distinctUntilChanged()

    /** Makes the item's one alarm match its next event; cancels it when there is none. */
    override suspend fun sync(itemId: String): SyncResult =
        placing.withLock {
            val next = events.nextEvent(itemId)
            if (next == null) {
                scheduler.cancel(itemId)
                remember(itemId, refusal = null)
                SyncResult.NothingToSchedule
            } else if (place(itemId, next) == null) {
                SyncResult.Scheduled
            } else {
                SyncResult.Failed
            }
        }

    /**
     * Gives every future occurrence its alarm again (FR-NOT-005, FR-NOT-007), keeping the local
     * times and recording the current zone. A reached date is left alone: an alarm that is only late
     * is still delivered, and a lost one is not caught up (D-035). One refusal does not stop the
     * others; the first is thrown at the end.
     */
    override suspend fun rescheduleAll() {
        val refusals =
            withContext(dispatcher) {
                events.reinterpretInCurrentZone().mapNotNull { itemId -> rebuild(itemId) }
            }
        refusals.firstOrNull()?.let { throw it }
    }

    /**
     * The application was shown: rebuilds the first time in this process and after the notification
     * permission changed (ADR 0006), which no broadcast announces.
     */
    suspend fun onForeground() {
        val canPost = notifier.canPost()
        if (canPost == rebuiltWhilePosting) return
        recover()
        rebuiltWhilePosting = canPost
    }

    private suspend fun rebuild(itemId: String): ScheduleFailure? =
        placing.withLock {
            val next = events.nextEvent(itemId)
            if (next == null) {
                remember(itemId, refusal = null)
                null
            } else {
                place(itemId, next)
            }
        }

    private fun place(
        itemId: String,
        next: LocalDateTime,
    ): ScheduleFailure? {
        val refusal =
            try {
                scheduler.schedule(itemId, next)
                null
            } catch (failure: ScheduleFailure) {
                failure
            }
        remember(itemId, refusal)
        return refusal
    }

    private fun remember(
        itemId: String,
        refusal: ScheduleFailure?,
    ) {
        refused.update { if (refusal != null) it + itemId else it - itemId }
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
