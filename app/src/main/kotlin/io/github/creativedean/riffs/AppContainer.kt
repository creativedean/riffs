// SPDX-License-Identifier: AGPL-3.0-or-later

package io.github.creativedean.riffs

import android.content.Context
import io.github.creativedean.riffs.backup.AndroidFileGateway
import io.github.creativedean.riffs.backup.Backup
import io.github.creativedean.riffs.backup.BackupImport
import io.github.creativedean.riffs.backup.FileGateway
import io.github.creativedean.riffs.capture.Capture
import io.github.creativedean.riffs.capture.CreateReminder
import io.github.creativedean.riffs.capture.EditReminder
import io.github.creativedean.riffs.capture.PostponeReminder
import io.github.creativedean.riffs.database.RiffsDatabase
import io.github.creativedean.riffs.items.Items
import io.github.creativedean.riffs.notification.Notifications
import io.github.creativedean.riffs.notification.Notifier
import io.github.creativedean.riffs.preferences.Preferences
import io.github.creativedean.riffs.reminders.FirstReminderSchedule
import io.github.creativedean.riffs.reminders.ReminderEvents
import io.github.creativedean.riffs.reminders.Reminders
import io.github.creativedean.riffs.reminders.complete
import io.github.creativedean.riffs.schedule.AlarmPorts
import io.github.creativedean.riffs.schedule.Alarms
import io.github.creativedean.riffs.schedule.AndroidAlarmScheduler
import io.github.creativedean.riffs.schedule.SyncResult
import io.github.creativedean.riffs.ui.detail.AndroidContentOpener
import io.github.creativedean.riffs.ui.detail.ContentOpener
import io.github.creativedean.riffs.ui.detail.ScheduleStatus
import java.time.Clock
import java.time.LocalTime

/**
 * The manual dependency graph (ADR 0005): one instance per process, built from the real seams by
 * [create] and from fakes by the tests. The modules are wired by constructor and nothing else
 * reaches for a global.
 */
internal class AppContainer(
    val database: RiffsDatabase,
    val clock: Clock,
    ids: IdGenerator,
    val contentOpener: ContentOpener,
    fileGateway: FileGateway,
    alarmPorts: AlarmPorts,
) {
    /** The notification seam, for the questions the screens ask of it. */
    val notifier: Notifier = alarmPorts.notifier

    val preferences = Preferences(database)
    val items = Items(database, clock, ids)
    val reminders = Reminders(database, items, clock, ids)
    val alarms = Alarms(ReminderEvents(database, clock), alarmPorts)
    val createReminder = CreateReminder(Capture(), FirstReminderSchedule(clock), reminders, clock, alarms)
    val editReminder = EditReminder(Capture(), FirstReminderSchedule(clock), reminders, clock, alarms)
    val postponeReminder = PostponeReminder(FirstReminderSchedule(clock), reminders, clock, alarms)
    val backup = Backup(database, items, reminders, clock, fileGateway)
    val backupImport = BackupImport(database, items, reminders, clock, fileGateway, alarms)

    /** What the reminder detail reads of the alarm: the refusal, and a retry that settles it again. */
    val scheduleStatus =
        object : ScheduleStatus {
            override fun failed(itemId: String) = alarms.scheduleFailed(itemId)

            override suspend fun retry(itemId: String) = alarms.sync(itemId) == SyncResult.Scheduled
        }

    /** `preferences` does not store it yet; this default is the one the backup exports. */
    val defaultReminderTime: LocalTime = LocalTime.of(DEFAULT_HOUR, 0)

    /** Deletes the item, then drops its alarm and its notification so neither outlives it (FR-MGT-005). */
    suspend fun delete(itemId: String): Boolean =
        reminders.delete(itemId).also { deleted -> if (deleted) alarms.cancel(itemId) }

    /**
     * Completes the current occurrence, then drops its alarm and notification and places the alarm of
     * the next one, if there is one (FR-OCC-002).
     */
    suspend fun complete(itemId: String): Boolean =
        reminders.complete(itemId).also { completed ->
            if (completed) {
                alarms.cancel(itemId)
                alarms.sync(itemId)
            }
        }

    companion object {
        private const val DEFAULT_HOUR = 9

        /** The graph of the running application: the device clock and zone, and the file picker's gateway. */
        fun create(
            context: Context,
            database: RiffsDatabase,
        ): AppContainer {
            val clock = DeviceClock(SystemTimeZone)
            return AppContainer(
                database = database,
                clock = clock,
                ids = UuidV4,
                contentOpener = AndroidContentOpener(context.applicationContext),
                fileGateway = AndroidFileGateway(context.applicationContext, context.cacheDir),
                alarmPorts =
                    AlarmPorts(
                        scheduler = AndroidAlarmScheduler(context.applicationContext, SystemTimeZone),
                        notifier = Notifications(context.applicationContext),
                    ),
            )
        }
    }
}
