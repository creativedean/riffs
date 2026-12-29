# Traceability

> [Português](pt/traceability.md)


Identifiers are stable, unique and never reused. An identifier that changes meaning is a new identifier.

## 1. Prefix owners

| Prefix | Owner | Format | Notes |
|---|---|---|---|
| `FR-CAP-###` | [`prd.md`](./prd.md) | `FR-CAP-001` | Capture and creation of items |
| `FR-SCH-###` | [`prd.md`](./prd.md) | `FR-SCH-001` | Scheduling and recurrence |
| `FR-OCC-###` | [`prd.md`](./prd.md) | `FR-OCC-001` | Occurrence management |
| `FR-MGT-###` | [`prd.md`](./prd.md) | `FR-MGT-001` | Consultation and organisation |
| `FR-NOT-###` | [`prd.md`](./prd.md) | `FR-NOT-001` | Notifications |
| `FR-DAT-###` | [`prd.md`](./prd.md) | `FR-DAT-001` | Local storage |
| `FR-BKP-###` | [`prd.md`](./prd.md) | `FR-BKP-001` | Backup and recovery |
| `FR-SPT-###` | [`prd.md`](./prd.md) | `FR-SPT-001` | Spotify integration |
| `FR-GDR-###` | [`prd.md`](./prd.md) | `FR-GDR-001` | Google Drive integration |
| `BR-###` | [`prd.md`](./prd.md) | `BR-001` | Business rules |
| `NFR-###` | [`prd.md`](./prd.md) | `NFR-001` | Non-functional requirements |
| `D-###` | [`prd.md`](./prd.md) | `D-001` | Product decisions |
| `SCR-###` | [`ux-specification.md`](./ux-specification.md) | `SCR-001` | Screens. Only the UX defines them. |
| `CMP-###` | [`design-brief.md`](./design-brief.md) | `CMP-001` | Interface components |
| `R-##` | [`ocd.md`](./ocd.md) | `R-01` | Operational risks |
| `ADR NNNN` | [`adr/`](./adr/) | `0002` | Decisions that are hard to reverse |

## 2. Rules

- A requirement has an `FR-*`; a business rule has a `BR-*`; a non-functional requirement has an `NFR-*`.
- A screen has a `SCR-*` defined only in the UX Specification. The PRD references it, it does not redefine it.
- A product decision has a `D-*` in the PRD. An architecture decision has an ADR.
- A test cites the requirement it verifies, for example `TEST-FR-OCC-001`; it does not create a new requirement.
- An issue cites the requirement or the screen it implements. The issue number lives in the GitHub issue tracker.
- A removed identifier is not reused.

## 3. Where to look

| Subject | Document |
|---|---|
| Problem, vision, principles, non-goals | [`PRODUCT.md`](../PRODUCT.md) |
| Domain terms | [`CONTEXT.md`](../CONTEXT.md) |
| Requirements, scope, rules, states, decisions | [`prd.md`](./prd.md) |
| Screens, flows, interface states | [`ux-specification.md`](./ux-specification.md) |
| Operational concept, modes, scenarios | [`ocd.md`](./ocd.md) |
| Architecture, stack, modules, seams | [`ARCHITECTURE.md`](./ARCHITECTURE.md) |
| Entities, keys, migrations, derived data | [`data-model.md`](./data-model.md) |
| Backup file contract | [`api.md`](./api.md) |
| Security and privacy | [`security.md`](./security.md) |
| Tests | [`testing.md`](./testing.md) |
| Process, releases | [`process.md`](./process.md) |

## 4. P0 requirements

Every P0 requirement has an implementation, tests and a row here. Implementation names the module interface; tests name the JVM and Robolectric tests that verify it. Paths are relative to `app/src/main/kotlin/io/github/creativedean/riffs/` and `app/src/test/kotlin/io/github/creativedean/riffs/`.

| Requirement | Design | Implementation | Tests |
|---|---|---|---|
| FR-CAP-001 Manual creation | SCR-002, SCR-014, CMP-014 | `capture/Capture.kt`, `capture/CreateReminder.kt`, `ui/create/CreateReminderScreen.kt`, `ui/create/CreateReminderViewModel.kt` | `CreateReminderTest`, `CreateReminderViewModelTest`, `CreateReminderScreenTest`, `RiffsAppTest` |
| FR-CAP-002 Receiving shared links | SCR-003 | `share/ShareActivity.kt`, `AndroidManifest.xml` | `ShareActivityTest` |
| FR-CAP-003 URL extraction | SCR-003 | `capture/Capture.kt` | `SharedContentTest`, `CaptureTest`, `ShareActivityTest` |
| FR-CAP-006 Duplicate detection | SCR-002, SCR-007, CMP-009 | `capture/Capture.kt`, `capture/Duplicates.kt`, `ui/create/CreateReminderViewModel.kt`, `ui/edit/EditReminderViewModel.kt` | `CaptureTest`, `CreateReminderTest`, `EditReminderTest`, `CreateReminderViewModelTest`, `EditReminderViewModelTest` |
| FR-CAP-007 Supported music services | SCR-002, SCR-003 | `capture/Capture.kt` | `CaptureTest`, `CreateReminderTest`, `ShareActivityTest` |
| FR-SCH-001 Define date and time | SCR-002, SCR-007 | `reminders/FirstReminderSchedule.kt`, `ui/create/CreateReminderViewModel.kt`, `ui/create/CreateReminderScreen.kt` | `FirstReminderScheduleTest`, `CreateReminderTest`, `CreateReminderViewModelTest`, `EditReminderViewModelTest` |
| FR-SCH-002 Reminder without recurrence | SCR-002, SCR-004, SCR-005 | `reminders/Reminders.kt`, `reminders/OccurrenceCompletion.kt` | `CreateReminderTest`, `RecurrenceFormsTest`, `RemindersCompleteTest` |
| FR-SCH-003 Daily recurrence | SCR-004 | `recurrence/Recurrence.kt`, `recurrence/RecurrenceChoice.kt`, `reminders/Reminders.kt` | `RecurrenceTest`, `RecurrenceChoiceTest`, `RecurrenceFormsTest`, `RemindersCompleteTest` |
| FR-SCH-004 Weekly recurrence | SCR-004 | `recurrence/Recurrence.kt`, `recurrence/RecurrenceChoice.kt`, `reminders/Reminders.kt` | `RecurrenceTest`, `RecurrenceChoiceTest`, `RecurrenceFormsTest`, `RemindersCompleteTest` |
| FR-SCH-007 Change schedule | SCR-007 | `capture/EditReminder.kt`, `reminders/Reminders.kt`, `ui/edit/EditReminderViewModel.kt` | `EditReminderTest`, `RemindersEditTest`, `RecurrenceFormsTest`, `EditReminderViewModelTest`, `EditReminderScreenTest`, `RiffsAppTest` |
| FR-OCC-001 Postpone occurrence | SCR-005, SCR-006, CMP-014 | `capture/PostponeReminder.kt`, `reminders/PostponeOptions.kt`, `reminders/Reminders.kt`, `ui/postpone/PostponeViewModel.kt` | `PostponeReminderTest`, `RemindersPostponeTest`, `PostponeOptionsTest`, `PostponeViewModelTest`, `PostponeScreenTest`, `AlarmAdvanceTest`, `RiffsAppTest` |
| FR-OCC-002 Complete occurrence | SCR-005, CMP-014 | `reminders/OccurrenceCompletion.kt`, `reminders/Reminders.kt`, `AppContainer.kt`, `ui/detail/ReminderDetailViewModel.kt` | `RemindersCompleteTest`, `ReminderDetailViewModelTest`, `ReminderDetailScreenTest`, `AppContainerTest`, `AlarmAdvanceTest` |
| FR-MGT-001 Item list | SCR-001, CMP-001 | `reminders/AgendaSections.kt`, `reminders/Reminders.kt`, `ui/RemindersViewModel.kt`, `ui/RemindersScreen.kt` | `RemindersAgendaTest`, `AgendaSectionsTest`, `RemindersViewModelTest`, `RemindersNoticeTest` |
| FR-MGT-002 Ordering | SCR-001 | `reminders/AgendaSections.kt` | `AgendaSectionsTest`, `RemindersCompleteTest` |
| FR-MGT-003 Details | SCR-005 | `reminders/ReminderDetail.kt`, `ui/detail/ReminderDetailViewModel.kt`, `ui/detail/ReminderDetailScreen.kt` | `RemindersDetailTest`, `ReminderDetailViewModelTest`, `ReminderDetailScreenTest`, `RemindersAgendaTest` |
| FR-MGT-004 Editing | SCR-007 | `capture/EditReminder.kt`, `ui/edit/EditReminderViewModel.kt`, `ui/edit/EditReminderScreen.kt` | `EditReminderTest`, `RemindersEditTest`, `EditReminderViewModelTest`, `EditReminderScreenTest`, `RiffsAppTest` |
| FR-MGT-005 Deletion | SCR-008, CMP-006 | `reminders/Reminders.kt`, `ui/detail/ReminderDeleter.kt`, `AppContainer.kt`, `ui/detail/ReminderDetailViewModel.kt` | `RemindersPersistenceTest`, `ReminderDetailViewModelTest`, `ReminderDetailScreenTest`, `ReminderEventsTest`, `AppContainerTest`, `RiffsAppTest` |
| FR-NOT-001 Scheduled notification | SCR-010 | `notification/Notifications.kt`, `notification/NotificationContent.kt`, `schedule/Alarms.kt`, `schedule/AndroidAlarmScheduler.kt` | `NotificationsTest`, `NotificationContentTest`, `AndroidAlarmSchedulerTest`, `AlarmsTest`, `ReminderEventsTest`, `AppContainerTest` |
| FR-NOT-002 Notification content | SCR-010 | `notification/NotificationContent.kt`, `notification/Notifications.kt`, `notification/OpenReminder.kt` | `NotificationContentTest`, `NotificationsTest`, `OpenReminderTest` |
| FR-NOT-005 Schedule recovery | SCR-010 | `schedule/Alarms.kt`, `schedule/ScheduleRebuilder.kt`, `schedule/RecoveryReceiver.kt`, `MainActivity.kt` | `AlarmRecoveryTest`, `RecoveryReceiverTest`, `MainActivityTest`, `AppContainerTest` |
| FR-NOT-006 Permission management | SCR-010, SCR-011 | `notification/NotificationSettings.kt`, `notification/Notifications.kt`, `ui/create/NotificationRationale.kt`, `ui/NotificationsNotice.kt`, `ui/settings/SettingsScreen.kt` | `NotificationSettingsTest`, `NotificationsTest`, `NotificationRationaleTest`, `RemindersNoticeTest`, `SettingsFlowTest`, `CreateReminderViewModelTest` |
| FR-NOT-007 Changes to the system time | SCR-010 | `recurrence/Recurrence.kt`, `reminders/ReminderEvents.kt`, `schedule/Alarms.kt`, `schedule/RecoveryReceiver.kt` | `RecurrenceTest`, `AlarmRecoveryTest`, `AlarmAdvanceTest`, `ReminderEventsTest`, `RecoveryReceiverTest` |
| FR-NOT-008 Duplicate notifications | SCR-010 | `notification/Notifications.kt`, `schedule/Alarms.kt`, `schedule/AndroidAlarmScheduler.kt`, `schedule/AlarmRequest.kt` | `NotificationsTest`, `AlarmsTest`, `SchedulerContract`, `AndroidAlarmSchedulerTest`, `AlarmAdvanceTest`, `AlarmRequestTest` |
| FR-DAT-001 Persistence | SCR-001, SCR-005 | `database/RiffsDatabase.kt`, `database/LocalData.kt`, `items/Items.kt`, `reminders/Reminders.kt` | `RiffsDatabaseOpenTest`, `RemindersPersistenceTest`, `RiffsDatabaseSchemaTest`, `CreateReminderViewModelTest`, `EditReminderViewModelTest` |
| FR-DAT-002 Independence from the interface | — | `items/Items.kt`, `reminders/Reminders.kt`, `database/LocalData.kt` | `RiffsDatabaseOpenTest`, `RemindersPersistenceTest`, `ArchitectureTest` |
| FR-DAT-003 Consistency | — | `reminders/Reminders.kt`, `schedule/Alarms.kt`, `AppContainer.kt` | `RemindersPersistenceTest`, `AlarmsTest`, `AppContainerTest`, `CreateReminderTest`, `EditReminderTest` |
| FR-DAT-004 Migrations | SCR-015, CMP-006 | `database/RiffsDatabase.kt`, `database/LocalData.kt`, `database/MigrationPlan.kt`, `backup/MigrationBackup.kt`, `backup/AndroidOldSchemaReader.kt`, `ui/recovery/DataRecoveryViewModel.kt`, `ui/recovery/DataRecoveryScreen.kt` | `RiffsDatabaseSchemaTest`, `MigrationPlanTest`, `LocalDataTest`, `RiffsDatabaseOpenTest`, `MigrationBackupTest`, `DataRecoveryViewModelTest` |
| FR-DAT-005 Stable identifiers | SCR-005 | `items/ItemEntity.kt`, `reminders/ReminderEntity.kt`, `capture/EditReminder.kt`, `backup/Backup.kt`, `backup/BackupImport.kt` | `EditReminderTest`, `RemindersEditTest`, `BackupExportTest`, `BackupImportTest` |
| FR-BKP-001 JSON export | SCR-011, SCR-012 | `backup/Backup.kt`, `backup/BackupCodec.kt`, `backup/BackupValidator.kt`, `backup/AndroidFileGateway.kt`, `ui/settings/SettingsViewModel.kt` | `BackupExportTest`, `AndroidFileGatewayTest`, `BoundedReadTest`, `SettingsViewModelTest`, `SettingsFlowTest` |
| FR-BKP-002 File destination | SCR-012 | `backup/Backup.kt`, `ui/settings/SettingsScreen.kt`, `backup/AndroidFileGateway.kt` | `BackupExportTest`, `SettingsFlowTest`, `SettingsViewModelTest` |
| FR-BKP-007 Local database corruption | SCR-015, CMP-006 | `database/LocalData.kt`, `database/RiffsDatabase.kt`, `database/OpenResult.kt`, `database/KeepingCorruptFile.kt`, `ui/recovery/DataRecoveryViewModel.kt` | `LocalDataTest`, `RiffsDatabaseOpenTest`, `DataRecoveryViewModelTest`, `DataRecoveryGateTest`, `ReminderEventsTest` |
