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
import io.github.creativedean.riffs.database.RiffsDatabase
import io.github.creativedean.riffs.items.Items
import io.github.creativedean.riffs.reminders.FirstReminderSchedule
import io.github.creativedean.riffs.reminders.Reminders
import io.github.creativedean.riffs.schedule.ScheduleRebuilder
import io.github.creativedean.riffs.ui.detail.AndroidContentOpener
import io.github.creativedean.riffs.ui.detail.ContentOpener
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
) {
    val items = Items(database, clock, ids)
    val reminders = Reminders(database, items, clock)
    val createReminder = CreateReminder(Capture(), FirstReminderSchedule(clock), reminders, clock)
    val editReminder = EditReminder(Capture(), FirstReminderSchedule(clock), reminders, clock)
    val backup = Backup(database, items, reminders, clock, fileGateway)

    // Alarms arrive with the scheduling milestone; until then an import has none to rebuild.
    val backupImport = BackupImport(database, items, reminders, clock, fileGateway, ScheduleRebuilder { })

    /** The preferences module does not exist yet; its default is the one the backup already exports. */
    val defaultReminderTime: LocalTime = LocalTime.of(DEFAULT_HOUR, 0)

    companion object {
        private const val DEFAULT_HOUR = 9

        /** The graph of the running application: the device clock and zone, and the file picker's gateway. */
        fun create(context: Context): AppContainer =
            AppContainer(
                database = RiffsDatabase.open(context),
                clock = Clock.systemDefaultZone(),
                ids = UuidV4,
                contentOpener = AndroidContentOpener(context.applicationContext),
                fileGateway = AndroidFileGateway(context.applicationContext, context.cacheDir),
            )
    }
}
