# Textos da interface

> [English](../ui-copy.md)


Textos, termos, datas e números mostrados às pessoas.

## 1. Idiomas

Apenas português (pt-PT) no MVP. Não há camada de tradução nem seletor de idioma; acrescentar um idioma segue a mesma tabela de chaves e uma revisão de tradução.

## 2. Tom

Direto, calmo e pessoal. Usar a segunda pessoa do singular («tu»), nunca a terceira pessoa («o utilizador») nem «você». Sem exclamações, sem hype, sem gamificação. Dizer o que aconteceu e o que fazer a seguir.

| Bom | Mau |
|---|---|
| «Lembrete guardado.» | «Boa! Mais uma música na tua coleção!» |
| «Não foi possível importar. Os teus dados não foram alterados.» | «Erro 0x80070005.» |
| «A notificação pode chegar por volta das 9h.» | «Notificação garantida às 9h em ponto.» |

## 3. Termos

Os termos da interface seguem [`CONTEXT.pt.md`](../../CONTEXT.pt.md).

- **Lembrete** é o agendamento; na interface, o cartão mostra o item e a data efetiva.
- **Conteúdo** é o recurso externo a que o link aponta; o item guarda o link e os dados do utilizador.
- **Ocorrência** usa-se apenas quando a distinção entre a série e uma ocorrência concreta importa.
- **Adiar** e **Concluir** são as ações; nunca «snooze», «terminar» ou «fechar».
- **Em atraso** é o estado visível de `overdue`; **Adiado** é o de `postponed`.

### Rótulos visíveis

O glossário define o termo; esta tabela traduz para a interface.

| Termo (`CONTEXT.pt.md`) | Rótulo visível |
|---|---|
| `Reminder` | «Lembrete» |
| `Content` | «Conteúdo» |
| `Occurrence` | «Ocorrência» (só quando a distinção for necessária) |
| `pending` | «Pendente» |
| `overdue` | «Em atraso» |
| `postponed` | «Adiado» |
| `occurrenceCompleted` | «Concluída» (ocorrência) |
| `completed` (estado do item) | «Concluído» (item) |
| `RecurrenceRule` | «Repetir» |
| `Backup` | «Backup» |
| `Notification` | «Notificação» |
| `nextOccurrence` | «Próxima ocorrência» |
| `postpone` | «Adiar» |
| `complete` | «Concluir» |
| `title` | «Nome» |
| `contentType` | «Tipo» |
| `notes` | «Notas» |

## 4. Formatos

- **Datas:** «Hoje, às 18:00», «Amanhã, às 09:00», «15 nov. 2026».
- **Hora:** relógio de 24 horas, `HH:mm`.
- **Durações relativas:** «daqui a 7 dias», «daqui a 1 semana». Para um lembrete que vence mais tarde hoje, o cartão do próximo lembrete acrescenta «daqui a 45 min» ou «daqui a 3 h 30» (minutos abaixo de uma hora; horas e depois minutos quando não são zero); não se acrescenta nada se estiver em atraso ou for noutro dia.
- **Números:** agrupamento e vírgula decimal pt-PT.
- **Fuso:** nunca é mostrado; a aplicação usa a hora local do dispositivo.
- **Aproximação:** quando a janela de entrega importa, dizer «por volta das 9h».
- **Truncagem:** um título ou URL sem título do utilizador é truncado a 48 caracteres com reticências; o domínio fica visível.
- **Placeholders:** `{nome}` é substituído na apresentação e o nome nunca é traduzido. `{when}` é uma data/hora formatada por esta secção; `{app}` é o nome da aplicação de origem, ou o texto de `shared_from_unknown` quando não estiver disponível; `{n}` é um número inteiro de lembretes, formatado com agrupamento pt-PT.

## 5. Strings

As chaves seguem a tabela de nomenclatura da [`conventions.md`](./conventions.md) §1.18: `snake_case` com prefixo de área (`app_`, `nav_`, `action_`, `field_`, `group_`, `settings_`, `recurrence_chip_`).

| Chave | Texto | Onde é usada |
|---|---|---|
| `app_name` | Riffs | Ecrã inicial, título |
| `list_title` | Lembretes | Ecrã principal |
| `nav_reminders` | Lembretes | Navegação |
| `nav_settings` | Definições | Navegação |
| `field_link` | Link | Formulário |
| `action_paste` | Colar | Formulário |
| `shared_from` | Recebido de {app} | Partilha |
| `shared_from_unknown` | Recebido de outra aplicação | Partilha |
| `field_name` | Nome | Formulário (P1) |
| `field_artist` | Artista | Formulário (P3) |
| `field_first_reminder` | Primeiro lembrete | Formulário |
| `field_date` | Data | Formulário |
| `field_time` | Hora | Formulário |
| `field_type` | Tipo | Formulário (P1) |
| `field_notes` | Notas | Formulário (P1) |
| `field_repeat` | Repetir | Formulário |
| `group_completed` | Concluídos | Lista |
| `completed_empty` | Ainda não há lembretes concluídos. | Concluídos |
| `action_open` | Abrir | Notificação |
| `action_back` | Voltar | Navegação |
| `action_close` | Fechar | Formulários |
| `action_undo` | Anular | Snackbar |
| `recurrence_chip_daily` | Diário | Chip de recorrência |
| `recurrence_chip_weekly` | Semanal | Chip de recorrência |
| `settings_notifications` | Notificações | Definições |
| `settings_data_backup` | Dados e backup | Definições |
| `settings_integrations` | Integrações | Definições |
| `integration_off` | Não ligado | Definições > Integrações |
| `settings_app` | Aplicação | Definições |
| `label_version` | Versão | Definições |
| `label_about` | Informação sobre o produto e sobre os dados locais | Definições |
| `data_local` | Os teus dados ficam guardados neste dispositivo. | Definições |
| `about_title` | Sobre o Riffs | Sobre |
| `about_1` | O Riffs guarda links de músicas, álbuns e playlists e faz-os voltar na data que escolheres. | Sobre |
| `about_2` | Funciona sem Internet e sem conta. Os teus dados ficam neste dispositivo e podes exportá-los quando quiseres. | Sobre |
| `about_3` | O Riffs não reproduz música nem é uma rede social: só te lembra de voltar. | Sobre |
| `empty_title` | Ainda não tens lembretes | Lista vazia |
| `empty_body` | Guarda uma música ou um álbum para voltares a ouvi-lo mais tarde. | Lista vazia |
| `create` | Criar lembrete | Ação principal (FAB, lista com lembretes) |
| `save` | Guardar lembrete | Formulário de criação/edição |
| `cancel` | Cancelar | Formulários e diálogos |
| `discard_title` | Descartar alterações? | Alterações por guardar |
| `discard_body` | As alterações que fizeste ainda não foram guardadas. | Alterações por guardar |
| `discard_keep` | Continuar a editar | Alterações por guardar |
| `discard_confirm` | Descartar | Alterações por guardar |
| `ok` | OK | Seletor de data/hora |
| `edit` | Editar | Detalhe |
| `edit_title` | Editar lembrete | Editar |
| `delete` | Eliminar | Detalhe e diálogo destrutivo (botão contornado) |
| `postpone` | Adiar | Barra de ações do detalhe, deslizar no cartão e notificação |
| `postpone_title` | Adiar ocorrência | Adiar |
| `complete` | Concluir | Barra de ações do detalhe, deslizar no cartão e notificação |
| `open_content` | Abrir conteúdo | Linha do link no detalhe e notificação |
| `recurrence_none` | Não repetir | Seletor de recorrência |
| `recurrence_daily` | Todos os dias | Seletor de recorrência |
| `recurrence_weekly` | Todas as semanas | Seletor de recorrência |
| `recurrence_daily_summary` | Repetir todos os dias. | Resumo da regra |
| `recurrence_weekly_summary` | Repetir todas as semanas. | Resumo da regra |
| `recurrence_none_summary` | Não se repete. | Resumo da regra |
| `postpone_later_today` | Mais tarde hoje | Adiar |
| `postpone_tomorrow` | Amanhã | Adiar |
| `postpone_week` | Daqui a 7 dias | Adiar |
| `postpone_pick` | Escolher data | Adiar |
| `postpone_keeps` | Adiar muda só esta ocorrência. A repetição mantém-se. | Adiar |
| `duplicate_title` | Este conteúdo já está guardado. | Aviso de duplicado |
| `duplicate_body` | Podes abrir o lembrete existente ou guardar mesmo assim. | Aviso de duplicado |
| `invalid_url` | Este link não parece ser válido. Verifica o endereço e tenta novamente. | Validação |
| `link_required` | Indica o link. | Validação |
| `date_required` | Escolhe uma data. | Validação |
| `time_invalid` | Indica uma hora válida, entre 00:00 e 23:59. | Validação |
| `domain_unknown_title` | Este serviço não está na lista de serviços suportados. | Domínio desconhecido |
| `domain_unknown_body` | O link não é de um serviço de música conhecido. Queres guardá-lo mesmo assim? | Domínio desconhecido |
| `domain_unknown_confirm` | Guardar mesmo assim | Domínio desconhecido |
| `navigation_warning` | Este link parece ser uma página inicial ou de pesquisa. Podes guardá-lo na mesma. | Aviso de navegação |
| `share_too_large_title` | Partilha demasiado grande | Partilha |
| `share_too_large` | O texto partilhado é demasiado grande para ser tratado. Copia apenas o link e tenta novamente. | Partilha |
| `past_date` | Escolhe uma data futura. A data de hoje só é aceite se a hora ainda não passou. | Validação |
| `save_error` | Não foi possível guardar o lembrete. Tenta novamente. | Validação |
| `save_success` | Lembrete guardado. | Confirmação |
| `save_changes` | Guardar alterações | Editar |
| `edit_rule_notice` | Mudar a repetição altera as próximas ocorrências. Para mudar só a data desta ocorrência, usa Adiar. | Edição |
| `edit_postponed_notice` | Esta ocorrência foi adiada. Ao guardar, a data indicada passa a ser a data efetiva. | Edição |
| `edit_completed_notice` | Este lembrete está concluído e não pode ser editado. | Edição |
| `save_first` | Guardar a primeira música | Primeiro arranque e lista vazia (SCR-014) |
| `updated_success` | Lembrete atualizado. | Confirmação |
| `export_data` | Exportar dados | Definições |
| `export_no_data` | Ainda não tens lembretes para exportar. | Exportação |
| `export_preparing` | A preparar o ficheiro… | Exportação |
| `import_data` | Importar dados | Definições |
| `search` | Pesquisar | Pesquisa |
| `postpone_success` | Lembrete adiado. | Confirmação |
| `complete_success` | Ocorrência concluída. | Confirmação |
| `complete_error` | Não foi possível concluir a ocorrência. O lembrete mantém-se. Tenta novamente. | Erro ao concluir |
| `delete_title` | Eliminar lembrete? | Diálogo destrutivo |
| `delete_body` | Este lembrete e a ocorrência efetiva serão removidos. Esta ação não pode ser desfeita. | Diálogo destrutivo |
| `delete_keep` | Manter lembrete | Diálogo destrutivo (botão seguro preenchido) |
| `overdue` | Em atraso | Grupo da lista |
| `today` | Hoje | Grupo da lista |
| `tomorrow` | Amanhã | Grupo da lista |
| `next_7_days` | Próximos 7 dias | Grupo da lista |
| `later` | Mais tarde | Grupo da lista |
| `no_results` | Não existem lembretes nesta categoria. | Estado vazio de filtro |
| `view_all` | Ver todos | Estado vazio de filtro |
| `notifications_off` | As notificações estão desativadas. Podes ativá-las nas definições do dispositivo para receberes os teus lembretes. | Aviso de permissão |
| `notification_status_on` | Ativadas | Definições > Notificações |
| `notification_status_off` | Desativadas | Definições > Notificações |
| `notification_status_unset` | Por ativar | Definições > Notificações |
| `notification_rationale_title` | Receber avisos | Racional da permissão |
| `notification_rationale` | O Riffs precisa de te enviar notificações para te lembrar da data que escolheres. | Racional da permissão |
| `continue_action` | Continuar | Racional da permissão |
| `not_now` | Agora não | Racional da permissão |
| `notification_approx` | A notificação pode chegar por volta da hora indicada. | Definições de notificação |
| `notification_public` | «Tens um lembrete.» | Notificação (ecrã bloqueado) |
| `notification_lock_note` | No ecrã bloqueado, a notificação mostra apenas o texto público. | Definições > Notificações |
| `backup_warning` | O ficheiro exportado contém os teus dados e não está encriptado. Guarda-o num local seguro. | Exportação |
| `export_local_only` | O ficheiro fica apenas no destino que escolheres. | Exportação |
| `export_too_large` | Os dados são demasiado grandes para um único ficheiro de backup. Não foi criado nenhum ficheiro. | Exportação |
| `export_error` | Não foi possível exportar os teus dados. Tenta novamente. | Exportação |
| `export_cancelled` | Exportação cancelada. Nada foi guardado. | Exportação |
| `export_partial_warning` | A exportação falhou e pode ter ficado um ficheiro incompleto no destino. Verifica e elimina-o. | Exportação |
| `import_summary` | Vais substituir os dados atuais e as preferências pelos do backup. | Confirmação de importação |
| `import_confirm` | Substituir dados | SCR-013 |
| `export_success` | O ficheiro foi guardado no destino que escolheste. | Exportação |
| `import_success` | Dados importados. | Resultado da importação |
| `import_too_large` | O ficheiro é demasiado grande para ser importado. Os teus dados atuais não foram alterados. | Importação |
| `import_error` | Não foi possível importar o ficheiro. Os teus dados atuais não foram alterados. | Erro de importação |
| `schedule_error` | Não foi possível agendar a notificação. O lembrete foi guardado e será tentado novamente. | Falha de agendamento |
| `reschedule_success` | Aviso reagendado. | Agendamento |
| `import_reschedule_error` | Os dados foram importados, mas não foi possível reagendar as notificações. Tenta novamente. | Importação |
| `open_content_error` | Não foi possível abrir o conteúdo. O lembrete mantém-se. | Detalhe |
| `open_content_offline` | Sem ligação à Internet. Não foi possível abrir o conteúdo agora. O lembrete mantém-se. | Detalhe |
| `open_settings` | Abrir definições | Permissão |
| `search_no_results` | Não encontrámos lembretes que correspondam à pesquisa. | Pesquisa |
| `clear_search` | Limpar pesquisa | Pesquisa |
| `notification_message` | Está na hora de voltares a este conteúdo. | Notificação |
| `notification_obsolete` | Este lembrete já foi concluído, alterado ou eliminado. Nada foi feito. | Notificação (obsoleta) |
| `channel_reminders_name` | Lembretes | Canal de notificação |
| `channel_reminders_description` | Avisos dos teus lembretes. | Canal de notificação |
| `state_pending` | Pendente | Estado |
| `state_overdue` | Em atraso | Estado |
| `state_postponed` | Adiado | Estado |
| `state_completed` | Concluída | Estado |
| `item_completed` | Concluído | Detalhe |
| `label_state` | Estado | Detalhe |
| `label_next_occurrence` | Próxima ocorrência | Detalhe |
| `label_recurrence` | Repetição | Detalhe |
| `label_original_link` | Link original | Detalhe (a linha do link tem o rótulo `open_content`) |
| `last_completed` | Última conclusão | Detalhe |
| `detail_title` | Lembrete | Detalhe |
| `detail_kicker` | Este lembrete volta | Detalhe |
| `label_saved` | Guardado | Detalhe |
| `label_completed_at` | Concluído em | Detalhe |
| `label_should_return` | Devia voltar | Detalhe |
| `duplicate_open_existing` | Abrir lembrete existente | Duplicado |
| `duplicate_save_anyway` | Guardar mesmo assim | Duplicado |
| `settings_theme` | Tema | Definições |
| `theme_system` | Sistema | Definições |
| `theme_light` | Claro | Definições |
| `theme_dark` | Escuro | Definições |
| `settings_date_format` | Formato de data | Definições |
| `date_format_system` | Sistema | Definições |
| `date_format_dmy` | Dia-mês-ano | Definições |
| `settings_default_time` | Hora predefinida | Definições |
| `welcome_title` | Bem-vindo ao Riffs | Primeiro arranque |
| `welcome_body` | Guarda uma música ou um álbum para voltares a ouvi-lo mais tarde. | Primeiro arranque |
| `backup_empty` | Ainda não exportaste nenhum backup. | Backup |
| `last_backup` | Último backup: {when} | Backup |
| `filter_all` | Todos | Filtro |
| `filter_overdue` | Em atraso | Filtro |
| `filter_today` | Hoje | Filtro |
| `filter_upcoming` | Próximos | Filtro |
| `content_type_music` | Música | Tipo de conteúdo |
| `content_type_album` | Álbum | Tipo de conteúdo |
| `content_type_playlist` | Playlist | Tipo de conteúdo |
| `content_type_other` | Outro | Tipo de conteúdo |
| `generic_error` | Não foi possível concluir a operação. Tenta novamente. | Erro genérico |
| `list_error` | Não foi possível carregar os lembretes. Tenta novamente. | Lista |
| `save_error` | Não foi possível guardar o lembrete. Tenta novamente. | Criação |
| `edit_error` | Não foi possível guardar as alterações. Tenta novamente. | Editar |
| `postpone_error` | Não foi possível adiar o lembrete. Tenta novamente. | Adiar |
| `delete_error` | Não foi possível eliminar o lembrete. Tenta novamente. | Detalhe |
| `retry` | Tentar novamente | Erros |
| `db_recover_title` | Não foi possível abrir os teus dados. | Recuperação |
| `db_recover_body` | O ficheiro de dados locais está danificado. Podes tentar novamente ou apagar os dados locais. Um backup exportado pode ser importado depois. | Recuperação |
| `db_unavailable_body` | O problema pode ser temporário e nada foi apagado. Liberta espaço no dispositivo, se for preciso, e tenta novamente. | Recuperação |
| `opening_data` | A abrir os teus dados… | Recuperação e lista |
| `db_retry` | Tentar novamente | Recuperação |
| `db_delete_title` | Apagar dados locais? | Recuperação |
| `db_delete_body` | Todos os lembretes e preferências guardados neste dispositivo serão apagados. Esta ação não pode ser desfeita. | Recuperação |
| `db_delete_confirm` | Apagar dados | Recuperação |
| `db_delete_keep` | Manter dados | Recuperação (botão seguro preenchido) |
| `db_migrate_title` | Atualização dos dados | Recuperação |
| `db_migrate_body` | Esta versão precisa de converter os dados locais e pode não conseguir manter tudo. Exporta primeiro um backup e confirma a atualização. | Recuperação |
| `db_migrate_export` | Exportar backup | Recuperação |
| `db_migrate_confirm` | Atualizar dados | Recuperação |
| `db_migrate_confirm_title` | Atualizar dados? | Recuperação |
| `db_migrate_confirm_body` | Os dados atuais serão convertidos para o novo formato. Se algo não puder ser mantido, podes importar o backup depois. Se não confirmares, os dados ficam como estão. | Recuperação |

### P1 — copy reservada

Estas chaves pertencem a ecrãs P1 e não são usadas no MVP. Existem para que os protótipos não inventem texto antes de a fase abrir.

| Chave | Texto | Onde é usada |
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
| `delete_all_data` | Apagar todos os dados | Definições (P1) |
| `delete_all_data_title` | Apagar todos os dados? | Definições (P1) |
| `delete_all_data_body` | Todos os lembretes e preferências serão apagados. Esta ação não pode ser desfeita. | Definições (P1) |
| `delete_all_data_confirm` | Apagar tudo | Definições (P1) |
| `recurrence_monthly` | Todos os meses | Recorrência (P1) |
| `recurrence_monthly_summary` | Repetir todos os meses. | Resumo da regra (P1) |
| `recurrence_custom` | Personalizado | Recorrência (P1) |
| `nav_calendar` | Calendário | Navegação (P1) |
| `cal_prev` | Mês anterior | Calendário, rótulo (P1) |
| `cal_next` | Mês seguinte | Calendário, rótulo (P1) |
| `cal_today` | Hoje | Calendário, atalho (P1) |
| `cal_n` | {n} lembretes | Calendário, dia (P1) |
| `cal_n1` | 1 lembrete | Calendário, dia (P1) |
| `cal_n0` | sem lembretes | Calendário, dia (P1) |
| `cal_none` | Sem lembretes neste dia. | Calendário, dia vazio (P1) |
| `cal_add` | Guardar lembrete para este dia | Calendário, dia futuro vazio (P1) |
| `cal_projected` | {n} previstos | Calendário, acessibilidade (P1) |
| `cal_projected1` | 1 previsto | Calendário, acessibilidade (P1) |
| `cal_projected_note` | As marcas claras são previsões da repetição. | Calendário, nota (P1) |
| `cal_daily` | Todos os dias · {n} | Calendário, resumo do mês (P1) |

## 6. Erros e estados vazios

Cada erro segue três partes: **o que aconteceu**, **porquê** quando é conhecido, **o que fazer a seguir**.

Exemplos:
- «Não foi possível guardar o lembrete. Tenta novamente.»
- «Este link não parece ser válido. Verifica o endereço e tenta novamente.»
- «Não foi possível importar o ficheiro. Os teus dados atuais não foram alterados.»

Os estados vazios explicam a próxima ação e nunca culpam o utilizador:
- Lista: «Ainda não tens lembretes» + «Guardar a primeira música».
- Filtro: «Não existem lembretes nesta categoria.» + «Ver todos».
- Backup: «Ainda não exportaste nenhum backup.» + «Exportar dados».
