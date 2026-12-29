# Interface copy

> [Português](pt/ui-copy.md)


Text, terms, dates and numbers shown to people.

## 1. Languages

Portuguese (pt-PT) only in the MVP. There is no translation layer and no language picker; adding a language follows the same key table and a translation review.

## 2. Tone

Direct, calm and personal. Use the second person singular ("tu"), never the third person ("o utilizador") or "você". No exclamation marks, no hype, no gamification. Say what happened and what to do next.

| Good | Bad |
|---|---|
| «Lembrete guardado.» | «Boa! Mais uma música na tua coleção!» |
| «Não foi possível importar. Os teus dados não foram alterados.» | «Erro 0x80070005.» |
| «A notificação pode chegar por volta das 9h.» | «Notificação garantida às 9h em ponto.» |

## 3. Terms

The interface terms follow [`CONTEXT.md`](../CONTEXT.md).

- **Reminder** is the schedule; in the interface, the card shows the item and the effective date.
- **Content** is the external resource the link points to; the item stores the link and the user's data.
- **Occurrence** is used only when the distinction between the series and a concrete occurrence matters.
- **Postpone** and **Complete** are the actions; never "snooze", "finish" or "close".
- **Overdue** is the visible label for the `Overdue` state; **Postponed** is the visible label for the `Postponed` state.

### Visible labels

The glossary defines the term; this table translates it for the interface.

| Term (`CONTEXT.md`) | Visible label |
|---|---|
| `Reminder` | «Lembrete» |
| `Content` | «Conteúdo» |
| `Occurrence` | «Ocorrência» (only when the distinction is necessary) |
| `pending` | «Pendente» |
| `overdue` | «Em atraso» |
| `postponed` | «Adiado» |
| `occurrenceCompleted` | «Concluída» (occurrence) |
| `completed` (item status) | «Concluído» (item) |
| `RecurrenceRule` | «Repetir» |
| `Backup` | «Backup» |
| `Notification` | «Notificação» |
| `nextOccurrence` | «Próxima ocorrência» |
| `postpone` | «Adiar» |
| `complete` | «Concluir» |
| `title` | «Nome» |
| `contentType` | «Tipo» |
| `notes` | «Notas» |

## 4. Formats

- **Dates:** «Hoje, às 18:00», «Amanhã, às 09:00», «15 nov. 2026».
- **Time:** 24-hour clock, `HH:mm`.
- **Relative durations:** «daqui a 7 dias», «daqui a 1 semana». For a reminder due later today the next-reminder card adds «daqui a 45 min» or «daqui a 3 h 30» (minutes under one hour; hours, then minutes when not zero); nothing is added when it is overdue or on another day.
- **Numbers:** pt-PT grouping and decimal comma.
- **Time zone:** never shown; the application uses the device's local time.
- **Approximation:** when the delivery window matters, say «por volta das 9h».
- **Truncation:** a title or URL without a user title is truncated to 48 characters with an ellipsis; the host stays visible.
- **Placeholders:** `{name}` is replaced when rendering and its name is never translated. `{when}` is a date/time formatted by this section; `{app}` is the sharing application's label, or the text of `shared_from_unknown` when it is unavailable; `{n}` is a whole number of reminders, formatted with pt-PT grouping.

## 5. Strings

Keys follow the naming table in [`conventions.md`](./conventions.md) §1.18: `snake_case` with an area prefix (`app_`, `nav_`, `action_`, `field_`, `group_`, `settings_`, `recurrence_chip_`).

| Key | Text | Where it is used |
|---|---|---|
| `app_name` | Riffs | Launcher, title |
| `list_title` | Lembretes | Main screen |
| `nav_reminders` | Lembretes | Navigation |
| `nav_settings` | Definições | Navigation |
| `field_link` | Link | Form |
| `action_paste` | Colar | Form |
| `shared_from` | Recebido de {app} | Share |
| `shared_from_unknown` | Recebido de outra aplicação | Share |
| `field_name` | Nome | Form (P1) |
| `field_artist` | Artista | Form (P3) |
| `field_first_reminder` | Primeiro lembrete | Form |
| `field_date` | Data | Form |
| `field_time` | Hora | Form |
| `field_type` | Tipo | Form (P1) |
| `field_notes` | Notas | Form (P1) |
| `field_repeat` | Repetir | Form |
| `group_completed` | Concluídos | List |
| `completed_empty` | Ainda não há lembretes concluídos. | Completed |
| `action_open` | Abrir | Notification |
| `action_back` | Voltar | Navigation |
| `action_close` | Fechar | Forms |
| `action_undo` | Anular | Snackbar |
| `recurrence_chip_daily` | Diário | Recurrence chip |
| `recurrence_chip_weekly` | Semanal | Recurrence chip |
| `settings_notifications` | Notificações | Settings |
| `settings_data_backup` | Dados e backup | Settings |
| `settings_integrations` | Integrações | Settings |
| `integration_off` | Não ligado | Settings > Integrations |
| `settings_app` | Aplicação | Settings |
| `label_version` | Versão | Settings |
| `label_about` | Informação sobre o produto e sobre os dados locais | Settings |
| `data_local` | Os teus dados ficam guardados neste dispositivo. | Settings |
| `about_title` | Sobre o Riffs | About |
| `about_1` | O Riffs guarda links de músicas, álbuns e playlists e faz-os voltar na data que escolheres. | About |
| `about_2` | Funciona sem Internet e sem conta. Os teus dados ficam neste dispositivo e podes exportá-los quando quiseres. | About |
| `about_3` | O Riffs não reproduz música nem é uma rede social: só te lembra de voltar. | About |
| `empty_title` | Ainda não tens lembretes | Empty list |
| `empty_body` | Guarda uma música ou um álbum para voltares a ouvi-lo mais tarde. | Empty list |
| `create` | Criar lembrete | Primary action (FAB, non-empty list) |
| `save` | Guardar lembrete | Creation/edit form |
| `cancel` | Cancelar | Forms and dialogues |
| `discard_title` | Descartar alterações? | Unsaved changes |
| `discard_body` | As alterações que fizeste ainda não foram guardadas. | Unsaved changes |
| `discard_keep` | Continuar a editar | Unsaved changes |
| `discard_confirm` | Descartar | Unsaved changes |
| `ok` | OK | Date/time picker |
| `edit` | Editar | Detail |
| `edit_title` | Editar lembrete | Edit |
| `delete` | Eliminar | Detail and destructive dialogue (outlined button) |
| `postpone` | Adiar | Detail action bar, card swipe and notification |
| `postpone_title` | Adiar ocorrência | Postpone |
| `complete` | Concluir | Detail action bar, card swipe and notification |
| `open_content` | Abrir conteúdo | Detail link row and notification |
| `recurrence_none` | Não repetir | Recurrence picker |
| `recurrence_daily` | Todos os dias | Recurrence picker |
| `recurrence_weekly` | Todas as semanas | Recurrence picker |
| `recurrence_daily_summary` | Repetir todos os dias. | Rule summary |
| `recurrence_weekly_summary` | Repetir todas as semanas. | Rule summary |
| `recurrence_none_summary` | Não se repete. | Rule summary |
| `postpone_later_today` | Mais tarde hoje | Postpone |
| `postpone_tomorrow` | Amanhã | Postpone |
| `postpone_week` | Daqui a 7 dias | Postpone |
| `postpone_pick` | Escolher data | Postpone |
| `postpone_keeps` | Adiar muda só esta ocorrência. A repetição mantém-se. | Postpone |
| `duplicate_title` | Este conteúdo já está guardado. | Duplicate warning |
| `duplicate_body` | Podes abrir o lembrete existente ou guardar mesmo assim. | Duplicate warning |
| `invalid_url` | Este link não parece ser válido. Verifica o endereço e tenta novamente. | Validation |
| `link_required` | Indica o link. | Validation |
| `date_required` | Escolhe uma data. | Validation |
| `time_invalid` | Indica uma hora válida, entre 00:00 e 23:59. | Validation |
| `domain_unknown_title` | Este serviço não está na lista de serviços suportados. | Unknown domain |
| `domain_unknown_body` | O link não é de um serviço de música conhecido. Queres guardá-lo mesmo assim? | Unknown domain |
| `domain_unknown_confirm` | Guardar mesmo assim | Unknown domain |
| `navigation_warning` | Este link parece ser uma página inicial ou de pesquisa. Podes guardá-lo na mesma. | Navigation warning |
| `share_too_large_title` | Partilha demasiado grande | Share |
| `share_too_large` | O texto partilhado é demasiado grande para ser tratado. Copia apenas o link e tenta novamente. | Share |
| `past_date` | Escolhe uma data futura. A data de hoje só é aceite se a hora ainda não passou. | Validation |
| `save_error` | Não foi possível guardar o lembrete. Tenta novamente. | Validation |
| `save_success` | Lembrete guardado. | Confirmation |
| `save_changes` | Guardar alterações | Edit |
| `edit_rule_notice` | Mudar a repetição altera as próximas ocorrências. Para mudar só a data desta ocorrência, usa Adiar. | Edit |
| `edit_postponed_notice` | Esta ocorrência foi adiada. Ao guardar, a data indicada passa a ser a data efetiva. | Edit |
| `edit_completed_notice` | Este lembrete está concluído e não pode ser editado. | Edit |
| `save_first` | Guardar a primeira música | First launch and empty list (SCR-014) |
| `updated_success` | Lembrete atualizado. | Confirmation |
| `export_data` | Exportar dados | Settings |
| `export_no_data` | Ainda não tens lembretes para exportar. | Export |
| `export_preparing` | A preparar o ficheiro… | Export |
| `import_data` | Importar dados | Settings |
| `search` | Pesquisar | Search |
| `postpone_success` | Lembrete adiado. | Confirmation |
| `complete_success` | Ocorrência concluída. | Confirmation |
| `complete_error` | Não foi possível concluir a ocorrência. O lembrete mantém-se. Tenta novamente. | Completion error |
| `delete_title` | Eliminar lembrete? | Destructive dialogue |
| `delete_body` | Este lembrete e a ocorrência efetiva serão removidos. Esta ação não pode ser desfeita. | Destructive dialogue |
| `delete_keep` | Manter lembrete | Destructive dialogue (filled safe button) |
| `overdue` | Em atraso | List group |
| `today` | Hoje | List group |
| `tomorrow` | Amanhã | List group |
| `next_7_days` | Próximos 7 dias | List group |
| `later` | Mais tarde | List group |
| `no_results` | Não existem lembretes nesta categoria. | Filter empty state |
| `view_all` | Ver todos | Filter empty state |
| `notifications_off` | As notificações estão desativadas. Podes ativá-las nas definições do dispositivo para receberes os teus lembretes. | Permission warning |
| `notification_status_on` | Ativadas | Settings > Notifications |
| `notification_status_off` | Desativadas | Settings > Notifications |
| `notification_status_unset` | Por ativar | Settings > Notifications |
| `notification_rationale_title` | Receber avisos | Permission rationale |
| `notification_rationale` | O Riffs precisa de te enviar notificações para te lembrar da data que escolheres. | Permission rationale |
| `continue_action` | Continuar | Permission rationale |
| `not_now` | Agora não | Permission rationale |
| `notification_approx` | A notificação pode chegar por volta da hora indicada. | Notification settings |
| `notification_public` | «Tens um lembrete.» | Notification (lock screen) |
| `notification_lock_note` | No ecrã bloqueado, a notificação mostra apenas o texto público. | Settings > Notifications |
| `backup_warning` | O ficheiro exportado contém os teus dados e não está encriptado. Guarda-o num local seguro. | Export |
| `export_local_only` | O ficheiro fica apenas no destino que escolheres. | Export |
| `export_too_large` | Os dados são demasiado grandes para um único ficheiro de backup. Não foi criado nenhum ficheiro. | Export |
| `export_error` | Não foi possível exportar os teus dados. Tenta novamente. | Export |
| `export_cancelled` | Exportação cancelada. Nada foi guardado. | Export |
| `export_partial_warning` | A exportação falhou e pode ter ficado um ficheiro incompleto no destino. Verifica e elimina-o. | Export |
| `import_summary` | Vais substituir os dados atuais e as preferências pelos do backup. | Import confirmation |
| `import_confirm` | Substituir dados | SCR-013 |
| `export_success` | O ficheiro foi guardado no destino que escolheste. | Export |
| `import_success` | Dados importados. | Import result |
| `import_too_large` | O ficheiro é demasiado grande para ser importado. Os teus dados atuais não foram alterados. | Import |
| `import_error` | Não foi possível importar o ficheiro. Os teus dados atuais não foram alterados. | Import error |
| `schedule_error` | Não foi possível agendar a notificação. O lembrete foi guardado e será tentado novamente. | Scheduling failure |
| `reschedule_success` | Aviso reagendado. | Scheduling |
| `import_reschedule_error` | Os dados foram importados, mas não foi possível reagendar as notificações. Tenta novamente. | Import |
| `open_content_error` | Não foi possível abrir o conteúdo. O lembrete mantém-se. | Detail |
| `open_content_offline` | Sem ligação à Internet. Não foi possível abrir o conteúdo agora. O lembrete mantém-se. | Detail |
| `open_settings` | Abrir definições | Permission |
| `search_no_results` | Não encontrámos lembretes que correspondam à pesquisa. | Search |
| `clear_search` | Limpar pesquisa | Search |
| `notification_message` | Está na hora de voltares a este conteúdo. | Notification |
| `notification_obsolete` | Este lembrete já foi concluído, alterado ou eliminado. Nada foi feito. | Notification (stale) |
| `channel_reminders_name` | Lembretes | Notification channel |
| `channel_reminders_description` | Avisos dos teus lembretes. | Notification channel |
| `state_pending` | Pendente | State |
| `state_overdue` | Em atraso | State |
| `state_postponed` | Adiado | State |
| `state_completed` | Concluída | State |
| `item_completed` | Concluído | Detail |
| `label_state` | Estado | Detail |
| `label_next_occurrence` | Próxima ocorrência | Detail |
| `label_recurrence` | Repetição | Detail |
| `label_original_link` | Link original | Detail (the link row is labelled with `open_content`) |
| `last_completed` | Última conclusão | Detail |
| `detail_title` | Lembrete | Detail |
| `detail_kicker` | Este lembrete volta | Detail |
| `label_saved` | Guardado | Detail |
| `label_completed_at` | Concluído em | Detail |
| `label_should_return` | Devia voltar | Detail |
| `duplicate_open_existing` | Abrir lembrete existente | Duplicate |
| `duplicate_save_anyway` | Guardar mesmo assim | Duplicate |
| `settings_theme` | Tema | Settings |
| `theme_system` | Sistema | Settings |
| `theme_light` | Claro | Settings |
| `theme_dark` | Escuro | Settings |
| `settings_date_format` | Formato de data | Settings |
| `date_format_system` | Sistema | Settings |
| `date_format_dmy` | Dia-mês-ano | Settings |
| `settings_default_time` | Hora predefinida | Settings |
| `welcome_title` | Bem-vindo ao Riffs | First run |
| `welcome_body` | Guarda uma música ou um álbum para voltares a ouvi-lo mais tarde. | First run |
| `backup_empty` | Ainda não exportaste nenhum backup. | Backup |
| `last_backup` | Último backup: {when} | Backup |
| `filter_all` | Todos | Filter |
| `filter_overdue` | Em atraso | Filter |
| `filter_today` | Hoje | Filter |
| `filter_upcoming` | Próximos | Filter |
| `content_type_music` | Música | Content type |
| `content_type_album` | Álbum | Content type |
| `content_type_playlist` | Playlist | Content type |
| `content_type_other` | Outro | Content type |
| `generic_error` | Não foi possível concluir a operação. Tenta novamente. | Generic error |
| `list_error` | Não foi possível carregar os lembretes. Tenta novamente. | List |
| `save_error` | Não foi possível guardar o lembrete. Tenta novamente. | Creation |
| `edit_error` | Não foi possível guardar as alterações. Tenta novamente. | Edit |
| `postpone_error` | Não foi possível adiar o lembrete. Tenta novamente. | Postpone |
| `delete_error` | Não foi possível eliminar o lembrete. Tenta novamente. | Detail |
| `retry` | Tentar novamente | Errors |
| `db_recover_title` | Não foi possível abrir os teus dados. | Recovery |
| `db_recover_body` | O ficheiro de dados locais está danificado. Podes tentar novamente ou apagar os dados locais. Um backup exportado pode ser importado depois. | Recovery |
| `db_unavailable_body` | O problema pode ser temporário e nada foi apagado. Liberta espaço no dispositivo, se for preciso, e tenta novamente. | Recovery |
| `opening_data` | A abrir os teus dados… | Recovery and list |
| `db_retry` | Tentar novamente | Recovery |
| `db_delete_title` | Apagar dados locais? | Recovery |
| `db_delete_body` | Todos os lembretes e preferências guardados neste dispositivo serão apagados. Esta ação não pode ser desfeita. | Recovery |
| `db_delete_confirm` | Apagar dados | Recovery |
| `db_delete_keep` | Manter dados | Recovery (filled safe button) |
| `db_migrate_title` | Atualização dos dados | Recovery |
| `db_migrate_body` | Esta versão precisa de converter os dados locais e pode não conseguir manter tudo. Exporta primeiro um backup e confirma a atualização. | Recovery |
| `db_migrate_export` | Exportar backup | Recovery |
| `db_migrate_confirm` | Atualizar dados | Recovery |
| `db_migrate_confirm_title` | Atualizar dados? | Recovery |
| `db_migrate_confirm_body` | Os dados atuais serão convertidos para o novo formato. Se algo não puder ser mantido, podes importar o backup depois. Se não confirmares, os dados ficam como estão. | Recovery |

### P1 — reserved copy

These keys belong to P1 screens and are not used in the MVP. They exist so prototypes do not invent copy before the phase opens.

| Key | Text | Where it is used |
|---|---|---|
| `filters` | Filtros | SCR-009 |
| `search_hint` | Pesquisar por título, artista ou link | SCR-009 |
| `clear_filters` | Limpar filtros | SCR-009 |
| `apply` | Aplicar | SCR-009 |
| `filter_active` | Ativos | SCR-009 |
| `import_body` | Escolhe um ficheiro de backup do Riffs. | SCR-013 |
| `import_pick` | Escolher ficheiro | SCR-013 |
| `import_incompat` | Este ficheiro foi criado por uma versão mais recente do Riffs. Os teus dados atuais não foram alterados. | SCR-013 |
| `import_invalid` | O ficheiro não é um backup do Riffs. Os teus dados atuais não foram alterados. | SCR-013 |
| `import_replaces` | Vão ser substituídos {n} lembretes atuais e as preferências (tema, hora predefinida e formato da data). | SCR-013 |
| `import_replaces1` | Vai ser substituído 1 lembrete atual e as preferências (tema, hora predefinida e formato da data). | SCR-013 |
| `delete_all_data` | Apagar todos os dados | Settings (P1) |
| `delete_all_data_title` | Apagar todos os dados? | Settings (P1) |
| `delete_all_data_body` | Todos os lembretes e preferências serão apagados. Esta ação não pode ser desfeita. | Settings (P1) |
| `delete_all_data_confirm` | Apagar tudo | Settings (P1) |
| `recurrence_monthly` | Todos os meses | Recurrence (P1) |
| `recurrence_monthly_summary` | Repetir todos os meses. | Rule summary (P1) |
| `recurrence_custom` | Personalizado | Recurrence (P1) |
| `nav_calendar` | Calendário | Navigation (P1) |
| `cal_prev` | Mês anterior | Calendar label (P1) |
| `cal_next` | Mês seguinte | Calendar label (P1) |
| `cal_today` | Hoje | Calendar shortcut (P1) |
| `cal_n` | {n} lembretes | Calendar day (P1) |
| `cal_n1` | 1 lembrete | Calendar day (P1) |
| `cal_n0` | sem lembretes | Calendar day (P1) |
| `cal_none` | Sem lembretes neste dia. | Calendar empty day (P1) |
| `cal_add` | Guardar lembrete para este dia | Calendar empty future day (P1) |
| `cal_projected` | {n} previstos | Calendar accessibility (P1) |
| `cal_projected1` | 1 previsto | Calendar accessibility (P1) |
| `cal_projected_note` | As marcas claras são previsões da repetição. | Calendar note (P1) |
| `cal_daily` | Todos os dias · {n} | Calendar month summary (P1) |

## 6. Errors and empty states

Each error follows three parts: **what happened**, **why** when it is known, **what to do next**.

Examples:
- «Não foi possível guardar o lembrete. Tenta novamente.»
- «Este link não parece ser válido. Verifica o endereço e tenta novamente.»
- «Não foi possível importar o ficheiro. Os teus dados atuais não foram alterados.»

Empty states explain the next action and never blame the user:
- List: «Ainda não tens lembretes» + «Guardar a primeira música».
- Filter: «Não existem lembretes nesta categoria.» + «Ver todos».
- Backup: «Ainda não exportaste nenhum backup.» + «Exportar dados».
