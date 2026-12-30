# Rastreabilidade

> [English](../traceability.md)


Os identificadores são estáveis, únicos e nunca reutilizados. Um identificador que muda de significado é um identificador novo.

## 1. Donos dos prefixos

| Prefixo | Dono | Formato | Notas |
|---|---|---|---|
| `FR-CAP-###` | [`prd.md`](./prd.md) | `FR-CAP-001` | Captura e criação de itens |
| `FR-SCH-###` | [`prd.md`](./prd.md) | `FR-SCH-001` | Agendamento e recorrência |
| `FR-OCC-###` | [`prd.md`](./prd.md) | `FR-OCC-001` | Gestão de ocorrências |
| `FR-MGT-###` | [`prd.md`](./prd.md) | `FR-MGT-001` | Consulta e organização |
| `FR-NOT-###` | [`prd.md`](./prd.md) | `FR-NOT-001` | Notificações |
| `FR-DAT-###` | [`prd.md`](./prd.md) | `FR-DAT-001` | Armazenamento local |
| `FR-BKP-###` | [`prd.md`](./prd.md) | `FR-BKP-001` | Backup e recuperação |
| `FR-SPT-###` | [`prd.md`](./prd.md) | `FR-SPT-001` | Integração com o Spotify |
| `FR-GDR-###` | [`prd.md`](./prd.md) | `FR-GDR-001` | Integração com o Google Drive |
| `BR-###` | [`prd.md`](./prd.md) | `BR-001` | Regras de negócio |
| `NFR-###` | [`prd.md`](./prd.md) | `NFR-001` | Requisitos não funcionais |
| `D-###` | [`prd.md`](./prd.md) | `D-001` | Decisões de produto |
| `SCR-###` | [`ux-specification.md`](./ux-specification.md) | `SCR-001` | Ecrãs. Só a UX os define. |
| `CMP-###` | [`design-brief.md`](./design-brief.md) | `CMP-001` | Componentes de interface |
| `R-##` | [`ocd.md`](./ocd.md) | `R-01` | Riscos operacionais |
| `ADR NNNN` | [`adr/`](./adr/) | `0002` | Decisões difíceis de reverter |

## 2. Regras

- Um requisito tem um `FR-*`; uma regra de negócio tem um `BR-*`; um requisito não funcional tem um `NFR-*`.
- Um ecrã tem um `SCR-*` definido apenas na UX Specification. O PRD referencia, não redefine.
- Uma decisão de produto tem um `D-*` no PRD. Uma decisão arquitetural tem um ADR.
- Um teste cita o requisito que verifica, por exemplo `TEST-FR-OCC-001`; não cria um requisito novo.
- Uma issue cita o requisito ou o ecrã que implementa. O número da issue vive no issue tracker do GitHub.
- Um identificador removido não é reaproveitado.

## 3. Onde procurar

| Assunto | Documento |
|---|---|
| Problema, visão, princípios, não-objetivos | [`PRODUCT.pt.md`](../../PRODUCT.pt.md) |
| Termos do domínio | [`CONTEXT.pt.md`](../../CONTEXT.pt.md) |
| Requisitos, âmbito, regras, estados, decisões | [`prd.md`](./prd.md) |
| Ecrãs, fluxos, estados de interface | [`ux-specification.md`](./ux-specification.md) |
| Conceito operacional, modos, cenários | [`ocd.md`](./ocd.md) |
| Arquitetura, stack, módulos, costuras | [`ARCHITECTURE.md`](./ARCHITECTURE.md) |
| Entidades, chaves, migrações, dados derivados | [`data-model.md`](./data-model.md) |
| Contrato do ficheiro de backup | [`api.md`](./api.md) |
| Segurança e privacidade | [`security.md`](./security.md) |
| Testes | [`testing.md`](./testing.md) |
| Processo, releases | [`process.md`](./process.md) |

## 4. Requisitos P0

Cada requisito P0 tem uma implementação, testes e uma linha aqui. A implementação nomeia a interface do módulo; os testes nomeiam os testes JVM e Robolectric que o verificam. Os caminhos são relativos a `app/src/main/kotlin/io/github/creativedean/riffs/` e `app/src/test/kotlin/io/github/creativedean/riffs/`.

| Requisito | Design | Implementação | Testes |
|---|---|---|---|
| FR-CAP-001 Criação manual | SCR-002, SCR-014, CMP-014 | `capture/Capture.kt`, `capture/CreateReminder.kt`, `ui/create/CreateReminderScreen.kt`, `ui/create/CreateReminderViewModel.kt` | `CreateReminderTest`, `CreateReminderViewModelTest`, `CreateReminderScreenTest`, `RiffsAppTest` |
| FR-CAP-002 Receção de links partilhados | SCR-003 | `share/ShareActivity.kt`, `AndroidManifest.xml` | `ShareActivityTest` |
| FR-CAP-003 Extração de URLs | SCR-003 | `capture/Capture.kt` | `SharedContentTest`, `CaptureTest`, `ShareActivityTest` |
| FR-CAP-006 Deteção de duplicados | SCR-002, SCR-007, CMP-009 | `capture/Capture.kt`, `capture/Duplicates.kt`, `ui/create/CreateReminderViewModel.kt`, `ui/edit/EditReminderViewModel.kt` | `CaptureTest`, `CreateReminderTest`, `EditReminderTest`, `CreateReminderViewModelTest`, `EditReminderViewModelTest` |
| FR-CAP-007 Serviços musicais suportados | SCR-002, SCR-003 | `capture/Capture.kt` | `CaptureTest`, `CreateReminderTest`, `ShareActivityTest` |
| FR-SCH-001 Definir data e hora | SCR-002, SCR-007 | `reminders/FirstReminderSchedule.kt`, `ui/create/CreateReminderViewModel.kt`, `ui/create/CreateReminderScreen.kt` | `FirstReminderScheduleTest`, `CreateReminderTest`, `CreateReminderViewModelTest`, `EditReminderViewModelTest` |
| FR-SCH-002 Lembrete sem recorrência | SCR-002, SCR-004, SCR-005 | `reminders/Reminders.kt`, `reminders/OccurrenceCompletion.kt` | `CreateReminderTest`, `RecurrenceFormsTest`, `RemindersCompleteTest` |
| FR-SCH-003 Recorrência diária | SCR-004 | `recurrence/Recurrence.kt`, `recurrence/RecurrenceChoice.kt`, `reminders/Reminders.kt` | `RecurrenceTest`, `RecurrenceChoiceTest`, `RecurrenceFormsTest`, `RemindersCompleteTest` |
| FR-SCH-004 Recorrência semanal | SCR-004 | `recurrence/Recurrence.kt`, `recurrence/RecurrenceChoice.kt`, `reminders/Reminders.kt` | `RecurrenceTest`, `RecurrenceChoiceTest`, `RecurrenceFormsTest`, `RemindersCompleteTest` |
| FR-SCH-007 Alterar agendamento | SCR-007 | `capture/EditReminder.kt`, `reminders/Reminders.kt`, `ui/edit/EditReminderViewModel.kt` | `EditReminderTest`, `RemindersEditTest`, `RecurrenceFormsTest`, `EditReminderViewModelTest`, `EditReminderScreenTest`, `RiffsAppTest` |
| FR-OCC-001 Adiar ocorrência | SCR-005, SCR-006, CMP-014 | `capture/PostponeReminder.kt`, `reminders/PostponeOptions.kt`, `reminders/Reminders.kt`, `ui/postpone/PostponeViewModel.kt` | `PostponeReminderTest`, `RemindersPostponeTest`, `PostponeOptionsTest`, `PostponeViewModelTest`, `PostponeScreenTest`, `AlarmAdvanceTest`, `RiffsAppTest` |
| FR-OCC-002 Concluir ocorrência | SCR-005, CMP-014 | `reminders/OccurrenceCompletion.kt`, `reminders/Reminders.kt`, `AppContainer.kt`, `ui/detail/ReminderDetailViewModel.kt` | `RemindersCompleteTest`, `ReminderDetailViewModelTest`, `ReminderDetailScreenTest`, `AppContainerTest`, `AlarmAdvanceTest` |
| FR-MGT-001 Lista de itens | SCR-001, CMP-001 | `reminders/AgendaSections.kt`, `reminders/Reminders.kt`, `ui/RemindersViewModel.kt`, `ui/RemindersScreen.kt` | `RemindersAgendaTest`, `AgendaSectionsTest`, `RemindersViewModelTest`, `RemindersNoticeTest` |
| FR-MGT-002 Ordenação | SCR-001 | `reminders/AgendaSections.kt` | `AgendaSectionsTest`, `RemindersCompleteTest` |
| FR-MGT-003 Detalhes | SCR-005 | `reminders/ReminderDetail.kt`, `ui/detail/ReminderDetailViewModel.kt`, `ui/detail/ReminderDetailScreen.kt` | `RemindersDetailTest`, `ReminderDetailViewModelTest`, `ReminderDetailScreenTest`, `RemindersAgendaTest` |
| FR-MGT-004 Edição | SCR-007 | `capture/EditReminder.kt`, `ui/edit/EditReminderViewModel.kt`, `ui/edit/EditReminderScreen.kt` | `EditReminderTest`, `RemindersEditTest`, `EditReminderViewModelTest`, `EditReminderScreenTest`, `RiffsAppTest` |
| FR-MGT-005 Eliminação | SCR-008, CMP-006 | `reminders/Reminders.kt`, `ui/detail/ReminderDeleter.kt`, `AppContainer.kt`, `ui/detail/ReminderDetailViewModel.kt` | `RemindersPersistenceTest`, `ReminderDetailViewModelTest`, `ReminderDetailScreenTest`, `ReminderEventsTest`, `AppContainerTest`, `RiffsAppTest` |
| FR-NOT-001 Notificação agendada | SCR-010 | `notification/Notifications.kt`, `notification/NotificationContent.kt`, `schedule/Alarms.kt`, `schedule/AndroidAlarmScheduler.kt` | `NotificationsTest`, `NotificationContentTest`, `AndroidAlarmSchedulerTest`, `AlarmsTest`, `ReminderEventsTest`, `AppContainerTest` |
| FR-NOT-002 Conteúdo da notificação | SCR-010 | `notification/NotificationContent.kt`, `notification/Notifications.kt`, `notification/OpenReminder.kt` | `NotificationContentTest`, `NotificationsTest`, `OpenReminderTest` |
| FR-NOT-005 Recuperação de agendamentos | SCR-010 | `schedule/Alarms.kt`, `schedule/ScheduleRebuilder.kt`, `schedule/RecoveryReceiver.kt`, `MainActivity.kt` | `AlarmRecoveryTest`, `RecoveryReceiverTest`, `MainActivityTest`, `AppContainerTest` |
| FR-NOT-006 Gestão de permissões | SCR-010, SCR-011 | `notification/NotificationSettings.kt`, `notification/Notifications.kt`, `ui/create/NotificationRationale.kt`, `ui/NotificationsNotice.kt`, `ui/settings/SettingsScreen.kt` | `NotificationSettingsTest`, `NotificationsTest`, `NotificationRationaleTest`, `RemindersNoticeTest`, `SettingsFlowTest`, `CreateReminderViewModelTest` |
| FR-NOT-007 Alterações à hora do sistema | SCR-010 | `recurrence/Recurrence.kt`, `reminders/ReminderEvents.kt`, `schedule/Alarms.kt`, `schedule/RecoveryReceiver.kt` | `RecurrenceTest`, `AlarmRecoveryTest`, `AlarmAdvanceTest`, `ReminderEventsTest`, `RecoveryReceiverTest` |
| FR-NOT-008 Notificações duplicadas | SCR-010 | `notification/Notifications.kt`, `schedule/Alarms.kt`, `schedule/AndroidAlarmScheduler.kt`, `schedule/AlarmRequest.kt` | `NotificationsTest`, `AlarmsTest`, `SchedulerContract`, `AndroidAlarmSchedulerTest`, `AlarmAdvanceTest`, `AlarmRequestTest` |
| FR-DAT-001 Persistência | SCR-001, SCR-005 | `database/RiffsDatabase.kt`, `database/LocalData.kt`, `items/Items.kt`, `reminders/Reminders.kt` | `RiffsDatabaseOpenTest`, `RemindersPersistenceTest`, `RiffsDatabaseSchemaTest`, `CreateReminderViewModelTest`, `EditReminderViewModelTest` |
| FR-DAT-002 Independência da interface | — | `items/Items.kt`, `reminders/Reminders.kt`, `database/LocalData.kt` | `RiffsDatabaseOpenTest`, `RemindersPersistenceTest`, `ArchitectureTest` |
| FR-DAT-003 Consistência | — | `reminders/Reminders.kt`, `schedule/Alarms.kt`, `AppContainer.kt` | `RemindersPersistenceTest`, `AlarmsTest`, `AppContainerTest`, `CreateReminderTest`, `EditReminderTest` |
| FR-DAT-004 Migrações | SCR-015, CMP-006 | `database/RiffsDatabase.kt`, `database/LocalData.kt`, `database/MigrationPlan.kt`, `backup/MigrationBackup.kt`, `backup/AndroidOldSchemaReader.kt`, `ui/recovery/DataRecoveryViewModel.kt`, `ui/recovery/DataRecoveryScreen.kt` | `RiffsDatabaseSchemaTest`, `MigrationPlanTest`, `LocalDataTest`, `RiffsDatabaseOpenTest`, `MigrationBackupTest`, `DataRecoveryViewModelTest` |
| FR-DAT-005 Identificadores estáveis | SCR-005 | `items/ItemEntity.kt`, `reminders/ReminderEntity.kt`, `capture/EditReminder.kt`, `backup/Backup.kt`, `backup/BackupImport.kt` | `EditReminderTest`, `RemindersEditTest`, `BackupExportTest`, `BackupImportTest` |
| FR-BKP-001 Exportação JSON | SCR-011, SCR-012 | `backup/Backup.kt`, `backup/BackupCodec.kt`, `backup/BackupValidator.kt`, `backup/AndroidFileGateway.kt`, `ui/settings/SettingsViewModel.kt` | `BackupExportTest`, `AndroidFileGatewayTest`, `BoundedReadTest`, `SettingsViewModelTest`, `SettingsFlowTest` |
| FR-BKP-002 Destino do ficheiro | SCR-012 | `backup/Backup.kt`, `ui/settings/SettingsScreen.kt`, `backup/AndroidFileGateway.kt` | `BackupExportTest`, `SettingsFlowTest`, `SettingsViewModelTest` |
| FR-BKP-007 Corrupção da base de dados local | SCR-015, CMP-006 | `database/LocalData.kt`, `database/RiffsDatabase.kt`, `database/OpenResult.kt`, `database/KeepingCorruptFile.kt`, `ui/recovery/DataRecoveryViewModel.kt` | `LocalDataTest`, `RiffsDatabaseOpenTest`, `DataRecoveryViewModelTest`, `DataRecoveryGateTest`, `ReminderEventsTest` |
