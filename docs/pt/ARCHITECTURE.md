# Arquitetura

> [English](../ARCHITECTURE.md)


O vocabulário vive em [`CONTEXT.pt.md`](../../CONTEXT.pt.md). As decisões difíceis de reverter vivem em [`adr/`](./adr/). Os dados vivem em [`data-model.md`](./data-model.md), o contrato do backup em [`api.md`](./api.md) e os pontos de extensão em [`extending.md`](./extending.md).

## Forma

Riffs é uma aplicação Android de um só processo. Guarda tudo numa base Room local e não tem backend.

Fora da fronteira:

- **O utilizador**, através da interface e da folha de partilha do Android.
- **O sistema Android**, que entrega intents de partilha, notificações, alarmes, eventos de arranque e de mudança de hora, e o seletor de ficheiros.
- **Um destino de ficheiro**, escolhido pelo utilizador para exportar e importar o backup.
- **Spotify e Google Drive**, integrações futuras e opcionais; nenhuma é necessária para o MVP.

```
┌──────────────┐   intent de partilha   ┌──────────────────────────────┐
│ Outras apps  │ ─────────────────────> │                              │
└──────────────┘                        │            Riffs             │
┌──────────────┐      notificação       │  UI ── módulos ── Room       │
│ Android OS   │ <───────────────────── │        │                     │
└──────────────┘                        │        └── AlarmManager      │
┌──────────────┐      ficheiro JSON     │                              │
│ Seletor      │ <────────────────────> │                              │
└──────────────┘                        └──────────────────────────────┘
```

## Pilha

| Assunto | Escolha | Decisão |
|---|---|---|
| Linguagem e runtime | Kotlin sobre a JVM/ART | [ADR 0005](./adr/0005-native-kotlin-stack.md) |
| Interface | Jetpack Compose com Material 3 | [ADR 0005](./adr/0005-native-kotlin-stack.md) |
| Armazenamento | Room sobre SQLite | [ADR 0005](./adr/0005-native-kotlin-stack.md) |
| Apresentação | UDF: `ViewModel` + `UiState` imutável | [ADR 0005](./adr/0005-native-kotlin-stack.md) |
| Injeção de dependências | Manual por construtor, `AppContainer` | [ADR 0005](./adr/0005-native-kotlin-stack.md) |
| Build | Gradle, Kotlin DSL, version catalog | [ADR 0005](./adr/0005-native-kotlin-stack.md) |
| Tempo | `java.time` | [ADR 0003](./adr/0003-wall-clock-recurrence.md) |
| Agendamento | `AlarmManager.setAndAllowWhileIdle` + recuperação | [ADR 0006](./adr/0006-inexact-alarm-scheduling.md) |
| Backup | JSON versionado + `kotlinx.serialization` | [ADR 0005](./adr/0005-native-kotlin-stack.md) |
| Testes | JUnit 4, Truth, Turbine, Compose UI test, Robolectric, testes instrumentados | [ADR 0005](./adr/0005-native-kotlin-stack.md) |

`minSdk` é 26. O `targetSdk` acompanha o estável mais recente na altura de implementar. As versões das bibliotecas vivem no version catalog, nunca em prosa.

A pilha de testes mantém-se em JUnit 4 com Truth, Turbine e Robolectric até ao 0.5.0; o JUnit 5/6 é reavaliado na consolidação do MVP ([ADR 0005](./adr/0005-native-kotlin-stack.md)).

O build começa como um único módulo Gradle (`:app`); os módulos abaixo são pacotes com as fronteiras deste documento. O [ADR 0010](./adr/0010-module-layout.md) registra a decisão e o gatilho para dividir em mais módulos Gradle.

## Módulos

Os módulos são profundos: uma interface pequena que esconde muito. O nome de um módulo é um identificador inglês estável, curto e sem sufixos genéricos; quando corresponde a um termo do `CONTEXT.md`, usa o identificador desse termo. O pacote pode ser a forma plural ou curta (`items` para `Item`, `recurrence` para `RecurrenceRule`). Nomes técnicos de módulos (`capture`, `share`, `schedule`, `preferences`, `ui`) estão na estrutura do repositório e não são termos do domínio; `notification` corresponde ao termo `Notification`. Nunca `utils`, `common`, `helpers`, `manager` ou `service`.

### `capture`

- **Propósito:** transformar texto partilhado ou escrito num link validado e detetar um link equivalente já guardado, na criação e na edição.
- **Interface:** `capture(raw: String, allowUnknownDomain: Boolean = false): CaptureResult` — `Accepted(url, duplicateOf: ItemId?, navigationWarning: Boolean)`, `NeedsDomainConfirmation(url)` ou `Rejected(urlError)`; `extract(text, html, decodeHtml): SharedContent` — `Link(url)`, `NoLink(text)` ou `TooLarge`, para um texto partilhado.
- **Possui:** nada persistido.
- **Depende de:** `reminders` para procurar duplicados e gravar o que os casos de uso escrevem, `recurrence` para a escolha de repetição que os formulários guardam, `items` para o estado do item que os casos de uso leem, `schedule` para o `AlarmSync` (os formulários pedem que o alarme seja alinhado depois de uma escrita) e `database` para `StorageFailure`.
- **Esconde:** extração do URL, espaços, regras de caixa no esquema e domínio, comparação de duplicados.
- **Estado:** o ecrã manual de criação usa `Accepted(url, navigationWarning)`; o aviso de duplicado não faz parte de `Accepted`: `Capture.isSameLink` guarda a comparação e `Duplicates.find(url, excludingItemId)` lê as ligações guardadas através de `reminders` (`items` fica por trás), pelo que criar e editar avisam da mesma forma e uma edição nunca coincide com o próprio item. O campo Link vazio é reportado como `link_required` pelo formulário, não por `capture`. Os casos de uso por trás dos formulários (`CreateReminder`, `EditReminder`, a verificação do formulário) vivem neste pacote, sem tipos de UI do `android.*`; os view models apenas os chamam.

### `items`

- **Propósito:** ser dono da vida de um `Item`: inserir, ler, editar, concluir e eliminar.
- **Interface:** `observeAll(): Flow<List<Item>>`, `get(id): Item?`, `update(id, change)`, `complete(id)`, `delete(id)`.
- **Portas internas:** `insert(url, details: ItemDetails): ItemId`, só para `reminders.createWithItem`; `restoreAll(items: List<Item>)`, só para `backup.import`.
- **Possui:** a tabela `items`, incluindo `Item.status`.
- **Depende de:** Room, `Clock`, `IdGenerator`.
- **Esconde:** persistência, mapeamento, transições de estado, regras de cascata.

`insert` e `restoreAll` não são chamados pela UI. A criação passa por `reminders.createWithItem`; o restauro passa por `backup.import`. `restoreAll` substitui a tabela e preserva `id`, `createdAt`, `updatedAt` e `status`. `complete` é o único caminho de domínio que escreve `Item.status = completed`; `restoreAll` repõe o valor exportado numa importação.

### `reminders`

- **Propósito:** ser dono do lembrete, da regra de recorrência e da única ocorrência efetiva; expor a criação, adiar e concluir.
- **Interface:** `createWithItem(url, firstLocal: LocalDateTime, zoneId, rule: RecurrenceRule?, details: ItemDetails): ItemId`, `edit(itemId, draft: ItemDraft, firstLocal, zoneId, rule: RecurrenceRule?): Boolean`, `postpone(itemId, untilLocal, zoneId)`, `complete(itemId)`, `state(itemId): OccurrenceState`, `observeAgenda(): Flow<List<AgendaEntry>>`, `observeDetail(itemId): Flow<ReminderDetail?>`, `rescheduleAll()`, `onAlarm(itemId, occurrenceLocal: LocalDateTime): AgendaEntry?`, `nextEvent(itemId): LocalDateTime?`.
- **Porta interna:** `restoreAll(reminders: List<Reminder>, rules: List<RecurrenceRule>)`, só para `backup.import`.
- **Possui:** as tabelas `reminders` e `recurrence_rules`, incluindo a data local efetiva, a marca de adiada e a última conclusão.
- **Depende de:** `items`, `recurrence`, `Clock`, `TimeZoneSource`, Room.
- **Esconde:** o invariante de uma só ocorrência efetiva, o avanço em calendário fixo e a regra de que a ocorrência adiada nunca coexiste com a regular.
- **Ordem da agenda:** `observeAgenda` junta cada item ao seu lembrete e à frequência da sua regra (`observeDetail` faz o mesmo) e não ordena. A regra da lista aplica-se em Kotlin: as entradas ativas ordenam-se pelo instante que a data local efetiva designa, da mais próxima para a mais distante, e agrupam-se em em atraso, hoje, amanhã, próximos 7 dias e mais tarde, lendo cada dia na zona da própria entrada; as entradas concluídas vêm no fim, da conclusão mais recente para a mais antiga (FR-MGT-001, FR-MGT-002).
- **Detalhe:** `observeDetail` junta um item ao seu lembrete (URL, título, tipo de conteúdo, notas, estado, data local efetiva e zona, marca de adiado, última conclusão e o instante em que foi guardado) e emite nulo quando o item não existe ou foi eliminado. O estado da ocorrência mostrado no detalhe (pendente, em atraso, adiado ou concluído) deriva-se em Kotlin no momento da leitura: um item concluído está concluído; uma data local efetiva já atingida na zona do próprio lembrete está em atraso, mesmo adiada; caso contrário está adiado ou pendente (FR-MGT-003).
- **Eliminação:** o detalhe pede confirmação (SCR-008) e depois chama `delete(itemId)`, que remove o item, o seu lembrete e a sua regra numa única transação; a linha do lembrete também vai com o item pela cascata da chave estrangeira, pelo que não fica histórico de ocorrências (FR-MGT-005). Uma falha de armazenamento deixa as duas linhas no lugar e o detalhe mostra `delete_error`; no sucesso, `observeDetail` emite nulo e o detalhe regressa à lista. Depois de a eliminação ser confirmada, o contentor cancela o alarme do item e retira a sua notificação através de `Alarms.cancel`; um alarme que ainda dispare para um item eliminado não apresenta nada (ver Concorrência).

`createWithItem` é o único caminho de criação do MVP. Abre uma transação Room, chama `items.insert` e escreve o lembrete e a regra; se qualquer parte falhar, tudo volta atrás. Não existe um caminho público que crie um item sem lembrete. `edit` é o único caminho que altera o conteúdo e o agendamento de um item existente (FR-MGT-004, FR-SCH-007): numa só transação Room chama `items.updateContent` e substitui a data local efetiva e o fuso do único lembrete, pelo que uma falha mantém ambos como estavam e uma edição nunca acrescenta um lembrete. O identificador, a data de guardado e a conclusão mantêm-se; `updatedAt` avança nas duas linhas. A mesma transação grava a regra que o formulário pede, ancorada na nova data: enquanto nem a data nem a frequência mudarem, a regra guardada e a marca de adiado mantêm-se, pelo que editar só o conteúdo nunca desloca a série. Caso contrário a regra é criada, atualizada no lugar (mesmo identificador) ou removida; uma regra reescrita volta a fazer da data uma ocorrência regular, pelo que a marca de adiado é apagada. O ecrã de edição mostra `edit_rule_notice` antes de uma alteração destas à repetição. Uma regra que o MVP não suporta é um erro de programação: `createWithItem` e `edit` rejeitam-na com `IllegalArgumentException` antes de escrever. Manter o agendamento guardado é válido mesmo que já esteja no passado, para que um lembrete em atraso possa ter o link editado. **Um item concluído não é editável** (decisão de produto): não tem data local efetiva, pelo que uma edição guardaria um agendamento num item `completed`, estado que o validador do backup rejeita como `invalid_state` na importação. O detalhe esconde a ação Editar nesse caso, `EditReminder` devolve `NotEditable` sem guardar nada, e o ecrã de edição mostra `edit_completed_notice` se for alcançado na mesma. Para voltar a agir sobre um item concluído, cria-se um novo lembrete. `restoreAll` substitui as tabelas e preserva todos os campos exportados, incluindo IDs, `isPostponed`, `zoneId` e `lastCompletedAt`. Uma escrita que a base de dados recusa sai de `createWithItem` e `edit` como `StorageFailure` do pacote `database`, pelo que os casos de uso em `capture` a convertem num erro de armazenamento sem importar `android.*`.

`complete` (SCR-005, FR-OCC-002) abre uma transação Room, define `lastCompletedAt` como agora, limpa `isPostponed`, regista o fuso do dispositivo e, num lembrete pontual, limpa `effectiveLocal` e chama `items.complete` para fechar o item; num recorrente, define `effectiveLocal` como a primeira ocorrência regular após agora, comparada como instante, e mantém o item ativo. Concluir antes de a ocorrência regular vencer mantém por isso a sua data, e concluir outra vez nunca salta uma. Devolve falso, sem gravar nada, quando o item não tem lembrete ou já está concluído. As duas tabelas fazem commit ou rollback juntas. Depois do commit, o contentor cancela o alarme atual e remove a notificação através de `Alarms.cancel`, e agenda o evento seguinte com `Alarms.sync`. O detalhe confirma com `complete_success`; uma escrita falhada mostra `complete_error` e deixa o item e a ocorrência como estavam.

`postpone` (SCR-006, FR-OCC-001) abre uma transação Room e move apenas a ocorrência efetiva: define `effectiveLocal` como o momento escolhido, `isPostponed` como verdadeiro e `zoneId` como o fuso do dispositivo em que o momento foi lido (o fuso da última interpretação, [ADR 0007](./adr/0007-calculation-zone.md)) e move `updatedAt`; a regra e a última conclusão ficam como estavam, pelo que nunca existe uma segunda ocorrência. Devolve falso, sem gravar nada, quando o item não tem lembrete ou está concluído. O caso de uso `PostponeReminder`, em `capture`, valida primeiro o momento com a mesma regra do primeiro lembrete (um momento passado é `past_date`, uma data em falta é `date_required`), grava-o e sincroniza o alarme do item, de modo que o alarme acompanha a nova data. As opções rápidas do ecrã vêm da função pura `postponeOptions`: «mais tarde hoje» é daqui a três horas arredondado para a hora cheia seguinte e só é oferecido enquanto cair no mesmo dia; «amanhã» e «daqui a 7 dias» usam a hora predefinida do lembrete. Anular depois de uma opção rápida fica para depois: precisa de uma snackbar que a aplicação ainda não tem.

Um lembrete recorrente **avança** sem ação do utilizador: quando a ocorrência regular mais recente já alcançada é posterior a `effectiveLocal`, ou chegou depois de um adiamento (o `updatedAt` do lembrete marca quando ele foi feito), ela substitui `effectiveLocal`, limpa `isPostponed`, grava o fuso do dispositivo e move `updatedAt`. Um adiamento feito depois que essa ocorrência chegou é mantido. Um lembrete avulso nunca avança.

`onAlarm` recebe a **chave local** da ocorrência, não um instante. Avança o lembrete e devolve a entrada atual quando a chave é a data efetiva, a armazenada antes do avanço ou a de depois:

- uma ocorrência efetiva sem regular mais nova devolve a própria entrada; se for uma adiada anterior à regular, `nextEvent` agenda a regular;
- a chave de uma regular que acaba de chegar devolve a entrada dela. A regular vence sempre que chega, mesmo que a adiada seja posterior; não existe um segundo alarme para a adiada, porque o `Scheduler` guarda sempre um só alarme por item;
- a chave de uma adiada entregue com atraso, depois que uma regular chegou, devolve a entrada da regular.

Um alarme antigo que não corresponda a nenhuma das duas datas é ignorado.

`nextEvent` devolve a data local **futura** mais cedo entre a efetiva e a próxima regular; um lembrete avulso cuja data já passou não tem nenhuma. Nunca devolve uma data no passado, para não reagendar em ciclo.

`rescheduleAll` avança cada lembrete recorrente antes de agendar, de modo que um dispositivo desligado durante várias ocorrências fica na mais recente, com a próxima agendada e sem notificação retroativa. Também corre quando a aplicação é mostrada pela primeira vez num processo.

Tipos de transporte entre módulos: `ItemDraft` (`url`, `details`), `ItemDetails` (`title?`, `contentType?`, `notes?`), `RecurrenceDraft` (`frequency`, `interval`, `anchorLocalDate`, `anchorLocalTime`) e `AgendaEntry` (`itemId`, `url`, `status`, `effectiveLocal?`, `zoneId`, `isPostponed`, `lastCompletedAt?`, `frequency?`, `title?`, `contentType?`).

`capture` prefere `EXTRA_TEXT`; quando falta, usa o `EXTRA_HTML_TEXT` descodificado, retira o primeiro URL `http(s)`, remove a pontuação final `.,;:!?)]}` e rejeita entradas acima de 64 KiB com `share_too_large`. Um host fora da allow-list devolve `NeedsDomainConfirmation`; a UI pergunta e, se confirmar, chama `capture` com `allowUnknownDomain = true`. Quando não encontra um URL, devolve `Rejected(invalid_url)` e a UI preenche o campo Link com o texto recebido para o utilizador o corrigir. O mesmo limite de 64 KiB aplica-se ao campo Link manual, devolvendo `Rejected(invalid_url)` acima dele. A mesma comparação de duplicados corre quando uma edição altera o link. Um caminho de navegação devolve `Accepted` com `navigationWarning = true`; guardar continua permitido.

### `recurrence`

- **Propósito:** calcular datas a partir de uma regra, sem tocar no armazenamento.
- **Interface:** `next(rule, after: LocalDateTime, zone: ZoneId): Result<LocalDateTime>`, `regularAt(rule, at: LocalDateTime, zone: ZoneId): LocalDateTime?`, `isValid(rule): Boolean`.
- **Forma da regra:** `RecurrenceRule(frequency: DAILY | WEEKLY, interval, anchorLocalDate, anchorLocalTime)`. `next` é a primeira ocorrência estritamente depois de `after`, contada a partir da âncora e nunca de um resultado anterior; `isValid` aceita apenas `interval = 1` no MVP, e `next` devolve uma falha (`InvalidRecurrenceRule`) para qualquer outra regra, sem lançar exceção nem entrar em laço. Uma hora inexistente na primavera passa para o primeiro horário válido depois da lacuna (02:00 em Europe/Lisbon). `regularAt` é a última ocorrência não posterior a `at`, ou nulo antes da âncora ou para uma regra não suportada. `RecurrenceChoice` (`NONE | DAILY | WEEKLY`) é o que o SCR-004 oferece e constrói a regra a partir da primeira ocorrência; a seção é um grupo de rádio embutido nos formulários de criar e editar (CMP-011), não guarda estado; `CreateReminder` e `EditReminder` guardam a escolha como regra através de `reminders`.
- **Possui:** nada persistido.
- **Depende de:** `java.time`.
- **Esconde:** aritmética diária e semanal, o dia-âncora mensal (P1), a hora inexistente na primavera e a ambígua no outono, mudanças de fuso.

### `share`

- **Propósito:** receber intents de partilha do Android e entregar o conteúdo a `capture`.
- **Interface:** uma atividade exportada que aceita `ACTION_SEND` de texto e devolve o ecrã de captura pré-preenchido.
- **Possui:** nada persistido.
- **Depende de:** `capture`, o formulário de criação em `ui`, o intent de abrir lembrete de `notification`, APIs de intent do Android.
- **Esconde:** leitura do intent, MIME, cancelamento e arranque a frio.
- **Comportamento:** a `ShareActivity` aceita `text/plain` e `text/html` e aloja o formulário de criação, com `shared_from` a nomear a aplicação de origem (referrer) ou `shared_from_unknown`. O HTML alternativo é descodificado sem ser renderizado: o `href` de um link conta como parte do seu texto, e um `EXTRA_TEXT` em branco conta como ausente. Guardar, ou abrir o duplicado, inicia a `MainActivity` no detalhe desse lembrete; cancelar e voltar regressam à aplicação de origem. Uma partilha acima de 64 KiB mostra o diálogo `share_too_large`, que fecha a atividade.

### `schedule`

- **Propósito:** traduzir o evento seguinte — a ocorrência efetiva ou a regular, o que vier primeiro — num alarme da plataforma e cancelá-lo quando muda.
- **Interface:** `Scheduler.schedule(itemId, occurrenceLocal: LocalDateTime)`, `cancel(itemId)`, `rescheduleAll()`; um recetor para alarme, arranque e mudanças de hora.
- **Possui:** o `PendingIntent` atual de cada item e o registo de alarmes; nenhum dado de domínio.
- **Depende de:** `AlarmManager`, `WorkManager` (manutenção e tentativas), `reminders`, `notification`.
- **Esconde:** semântica de alarme inexato, Doze, request codes e recuperação após arranque.

O `Scheduler` guarda no máximo um alarme por item. `schedule` cancela o alarme atual do item e agenda a nova chave local, convertendo-a para instante com `TimeZoneSource.current()` lido no momento do agendamento, pelo que uma mudança de fuso é seguida na escrita seguinte; `cancel(itemId)` cancela o alarme atual. O `PendingIntent` é identificado pelo item (o id é o dado da intenção, pelo que dois itens nunca colidem e o mesmo item resolve sempre para o mesmo) e leva a chave local nos extras, para que uma mudança de fuso não o invalide e um processo novo ainda o possa cancelar. O `AndroidAlarmScheduler` usa `setAndAllowWhileIdle` em `RTC_WAKEUP`, com uma intenção imutável para um recetor não exportado, e converte uma recusa da plataforma em `ScheduleFailure`, cancelando antes o alarme do item para que um alarme recusado nunca deixe um intent com uma ocorrência que a plataforma não aceitou; a mesma suíte de contrato corre contra o `InMemoryScheduler` e contra o adaptador.

O `Alarms` é a orquestração sobre a costura `Scheduler`. `sync(itemId)` pede `reminders.nextEvent` e agenda-o, ou cancela o alarme quando não há evento, e responde `Scheduled`, `NothingToSchedule` ou `Failed`; uma falha nunca toca no lembrete guardado, pelo que o item se mantém e o `sync` pode repetir-se. O `CreateReminder` e o `EditReminder` chamam-no depois de uma escrita bem-sucedida e devolvem `scheduleFailed` no resultado. O `Alarms` também recorda, enquanto o processo vive, os itens cujo último `sync` foi recusado (`scheduleFailed(itemId)`); o detalhe do lembrete mostra `schedule_error` com uma ação de repetir para esses, e uma repetição bem-sucedida mostra `reschedule_success`. O `CreateReminder` devolve `firstReminder` quando a lista estava vazia antes da escrita. `Alarms.cancel(itemId)` retira o alarme e a notificação.

O `rescheduleAll()` reconstrói os alarmes (FR-NOT-005, FR-NOT-007). Regista o fuso do dispositivo em todos os lembretes, mantendo a hora local e o `updatedAt` ([ADR 0007](./adr/0007-calculation-zone.md)), e volta a colocar o alarme de cada ocorrência futura; cada item continua com um só alarme, pelo que nada é duplicado. Uma data avulsa já atingida não é tocada: um alarme apenas atrasado ainda é entregue e um alarme perdido não é recuperado (D-035). Um alarme recusado não interrompe os restantes: o item fica marcado como `scheduleFailed` e a `ScheduleFailure` é lançada no fim. Corre a partir de um recetor não exportado em `BOOT_COMPLETED`, `MY_PACKAGE_REPLACED`, `TIME_SET` e `TIMEZONE_CHANGED`, depois de uma importação e através de `onForeground()`, quando a aplicação é mostrada pela primeira vez num processo ou retomada depois de a permissão de notificações mudar. Não há outras repetições: um alarme recusado espera por um destes eventos ou pela ação de repetir do detalhe. O `nextEvent` compara instantes, pelo que uma hora saltada na primavera continua no futuro até ao momento para onde passa e uma hora repetida no outono só conta da primeira vez. Um lembrete recorrente é avançado primeiro (ver `reminders`), pelo que o seu alarme passa para a próxima ocorrência regular, mesmo que um alarme atrasado da data atingida ainda estivesse pendente.

Quando o alarme dispara, o recetor chama `reminders.onAlarm(itemId, occurrenceLocal)`. Se devolver uma entrada, o recetor pede primeiro `reminders.nextEvent(itemId)` e agenda-o; só depois chama `notification.post(entry)`. Se a apresentação falhar, o evento seguinte já está agendado e a notificação pode ser tentada novamente. `reminders` não depende de `schedule` nem de `notification`.

### `notification`

- **Propósito:** construir e apresentar a notificação de uma ocorrência e validar ações de notificações antigas.
- **Interface:** `post(entry: AgendaEntry)`, `handleAction(itemId, occurrenceLocal: LocalDateTime, action): Boolean`. A ação leva sempre o item e a chave local da ocorrência; se a chave já não for a atual, não executa.
- **Possui:** o canal de notificação e as identidades das notificações.
- **Depende de:** `reminders`, APIs de notificação do Android.
- **Esconde:** configuração do canal, conteúdo, validação da ação e estado da permissão.

O identificador do canal é `reminders`, com importância predefinida e visibilidade privada no ecrã bloqueado; a versão pública nunca mostra o título. O `Notifications` é o adaptador Android da costura `Notifier` (`post`, `dismiss`): a notificação é identificada pelo item (etiqueta), pelo que um segundo `post` substitui o primeiro, o título é o nome do item (`itemName`: o título escrito pelo utilizador ou, sem ele, o link cortado aos 48 carateres mantendo o domínio, como na lista e no detalhe), o texto é `notification_message` e o `post` devolve falso, sem apresentar nada, quando o sistema tem as notificações desativadas. O `Notifier.canPost()` diz se o sistema mostraria uma notificação; o canal é criado com a aplicação, pelo que já existe quando o pedido do sistema aparece. O toque abre o detalhe do próprio item: o intent de conteúdo é um intent explícito e imutável para a `MainActivity` cujos dados são `riffs://reminder/<itemId>` (pelo que cada notificação tem o seu `PendingIntent`) e cujo único extra a atividade valida (docs/conventions.md §1.14). Quando o utilizador cria o primeiro lembrete com as notificações desativadas, o ecrã de criação mostra o racional (`notification_rationale_title`, `notification_rationale`, `continue`, `not_now`) e só depois pede `POST_NOTIFICATIONS`, registando em `preferences` que o pedido foi mostrado, e abrindo então o detalhe; recusar não altera o que é guardado. Enquanto as notificações estão desativadas, a lista mostra `notifications_off` com `open_settings`, relido sempre que o utilizador volta a ela. O MVP não pede permissão de alarmes exatos.

### `backup`

- **Propósito:** exportar e importar o backup JSON.
- **Interface:** `export(destination: FileLocation): ExportResult`, `import(source: FileLocation): ImportResult`, mais `readiness()` e `check(source)`, que respondem se cada um seria recusado sem escrever nada; o seletor de ficheiros vive no adaptador de UI e passa o URI escolhido.
- **Possui:** o codec JSON e a versão do esquema.
- **Depende de:** `items`, `reminders`, `preferences`, `schedule`, `database`, `FileGateway`.
- **Esconde:** validação, integridade referencial, substituição atómica e compatibilidade de esquema.

`export(destination)` lê itens, lembretes e regras de recorrência numa única transação Room e corre o mesmo `BackupValidator` da importação antes de tocar no destino, pelo que nunca escreve um documento que a aplicação recusaria restaurar. Uma exportação bem-sucedida regista o seu instante em `preferences`; falhar esse registo não transforma a exportação num erro. Serializa o documento inteiro e delega os bytes no `FileGateway`, que escreve um ficheiro temporário, o copia para o URI escolhido e elimina o temporário; quando não há temporário disponível, escreve diretamente e valida o resultado. Uma escrita falhada do temporário ou um destino que não pode ser aberto deixa intacto um backup existente; só uma falha depois de o destino ser aberto o marca como tocado, e `backup` elimina o ficheiro parcial no destino; quando a eliminação também falha, o erro avisa que pode ter ficado um ficheiro parcial. Falhas do adaptador, incluindo uma `SecurityException` por permissão revogada, são mapeadas para erros de exportação/importação e nunca escapam. Uma escrita falhada é mapeada por `backup` para `export_error` e nunca declara sucesso.

`import` ignora campos desconhecidos dentro de `schemaVersion = 1` e `export` escreve apenas os campos que a versão atual conhece ([ADR 0011](./adr/0011-additive-backup-fields.md)). Abre uma transação Room e chama `items.restoreAll` e `reminders.restoreAll`, que substituem as tabelas e preservam IDs e todos os campos exportados; o bloco de preferências é validado mas não é persistido, e `preferences` fica como está. A transação confirma antes de `schedule.rescheduleAll()` correr, pelo que uma falha no reagendamento mantém os dados restaurados e devolve `schedule_error` sem reverter e sem nova tentativa automática ([ADR 0012](./adr/0012-schedule-error-without-retry.md)). Os dois métodos são internos ao grafo e não são chamados pela UI.

### `preferences`

- **Propósito:** ser dono das preferências: tema, formato de data e hora predefinida, e o que este dispositivo regista sobre si próprio (permissão de notificações pedida, último backup).
- **Interface:** `observe(): Flow<Preferences>`, `update(change)`.
- **Porta interna:** `restore(preferences: Preferences)`, só para `backup.import`; chega com o primeiro valor guardado que o backup leva (ver [`data-model.md`](./data-model.md)).
- **Possui:** a tabela `preferences`.
- **Depende de:** Room.
- **Esconde:** valores por omissão, validação e fallback.

### `ui`

- **Propósito:** ecrãs Compose, navegação e view models.
- **Interface:** ecrãs e um `UiState` por ecrã.
- **Possui:** apenas estado transitório de interface.
- **Depende de:** todos os módulos de domínio.
- **Esconde:** layout, semântica de acessibilidade, textos e navegação.
- **Tempo e falhas:** o estado que depende da hora do dia (em atraso, hoje, amanhã, adiado) é derivado do `Clock` injetado e derivado de novo a cada minuto, e não apenas quando os dados guardados mudam. Um guardar que falha com qualquer coisa que não seja cancelamento termina no estado de erro de armazenamento, nunca num `saving` preso.

A navegação é uma `BackStack` imutável de `Destination` (lista, criar, detalhe, editar, adiar, definições, sobre) cuja base é sempre a lista. Uma barra de navegação inferior alterna entre a lista e as Definições e só aparece nesses dois ecrãs. O `RiffsApp` aloja-a: é guardada entre reinícios do processo, Voltar retira o topo, um lembrete criado substitui o formulário pelo seu detalhe e um eliminado remove todos os seus ecrãs. O `ScreenStores` dá a cada ecrã da pilha o seu próprio `ViewModelStore`, para que um ecrã mantenha o estado enquanto outro está por cima e um ecrã novo nunca herde um formulário que o utilizador deixou. Os ecrãs reportam o que o utilizador fez; só o `RiffsApp` sabe para onde ir.

## Costuras

Uma costura é onde o comportamento muda sem editar o chamador: um adaptador para algo fora do processo, ou uma estratégia substituível. Só costuras reais têm interface; os testes só usam falsos nas costuras.

| Costura | Implementações hoje | Falsa nos testes |
|---|---|---|
| `Scheduler` | `AlarmManager` do Android | Registo em memória |
| `Clock` | Relógio UTC do sistema | Relógio fixo |
| `TimeZoneSource` | Fuso predefinido do sistema | Fuso fixo |
| `FileGateway` | Storage Access Framework | Ficheiro em memória |
| `ContentOpener` | `ACTION_VIEW` sobre o link guardado | Abridor que regista |
| `IdGenerator` | UUID v4 | Sequência determinística |
| `MetadataProvider` | Nenhuma no MVP | Falsa quando o Spotify entrar |
| `Logger` | Log do Android | Destino em memória |

## Fluxo de dados

1. **Captura:** intent de partilha ou UI → `capture` extrai o URL, verifica o esquema, o serviço suportado e os duplicados → `reminders.createWithItem` cria item e lembrete numa transação → `reminders` calcula a ocorrência efetiva → `schedule` agenda.
2. **Alarme:** recetor de `schedule` → `reminders.onAlarm(itemId, occurrenceLocal)` devolve a entrada ou nulo → `reminders.nextEvent` calcula a próxima chave futura → `schedule` agenda → `notification.post` apresenta.
3. **Adiar ou concluir:** UI ou ação da notificação → `reminders` atualiza a data efetiva ou a última conclusão → `schedule` pergunta `reminders.nextEvent(itemId)` e agenda essa chave, substituindo o alarme atual.
4. **Arranque, atualização ou mudança de hora:** recetor de `schedule` → `schedule.rescheduleAll()` → `reminders` regista o fuso atual e lista os itens → `schedule` reconstrói cada alarme a partir de `reminders.nextEvent(itemId)`.
5. **Backup:** `backup` lê através dos módulos donos numa única transação, valida o documento com o mesmo validador da importação → JSON → `FileGateway`; a importação valida → substitui e confirma → `schedule` reconstrói; se a reconstrução falhar, os dados restaurados mantêm-se e `schedule_error` é devolvido sem nova tentativa automática.

A base de dados é a fonte de verdade. Os alarmes e as notificações são uma representação reconstruível, nunca armazenamento.

### Raiz de composição

O `RiffsApplication` guarda o `database.LocalData`, dono da base de dados aberta, e um `AppContainer` sobre essa instância, criado por `AppContainer.create(context, database)` a partir das costuras reais (relógio e fuso do dispositivo, UUID v4, abertor `ACTION_VIEW`, gateway do Storage Access Framework); os testes constroem a mesma classe com falsos. O `MainActivity` é a atividade de arranque e aloja o `RiffsApp`; com a `share.ShareActivity` é um dos dois componentes exportados, e ambos leem o contentor da aplicação. A base de dados é `RiffsDatabase.open(context)`: o ficheiro privado `riffs.db`, todas as migrações aditivas registadas, as migrações destrutivas registadas só depois do backup e da confirmação, sem recurso destrutivo e sem apagar em caso de corrupção; o `RiffsApplication` também cria o `MigrationBackup` que lê o ficheiro do esquema antigo sem o Room. As duas atividades mostram os seus ecrãs através do `DataRecoveryGate`, que abre o ficheiro primeiro, por isso os caminhos de falha abaixo começam aí. O relógio é um `DeviceClock`, que lê o fuso em cada chamada; o `Alarms` é o `ScheduleRebuilder` da importação; o `Scheduler` e o `Notifier` são criados a partir do `AndroidAlarmScheduler` e do `Notifications`, e o backup ainda não tem ecrã: ambos estão ligados mas sem chamador na UI.

### Arranque e recuperação

Ao abrir, uma base de dados que não pode ser lida ou migrada, ou uma consulta que devolve `SQLITE_CORRUPT`/`SQLITE_NOTADB`, nunca é apagada em silêncio nem apresentada como uma lista vazia. Por omissão, a plataforma apaga um ficheiro corrompido; o auxiliar de abertura do `RiffsDatabase` substitui esse tratamento por um que apenas assinala o dano. O `database.LocalData` distingue o dano de uma falha temporária pelo tipo da exceção: armazenamento cheio, E/S, impossibilidade de abrir, bloqueio, só de leitura, permissão e memória são temporários, mesmo durante uma migração; qualquer outra falha é dano. Numa falha temporária, a aplicação mostra apenas **Tentar novamente**, volta a tentar ao ser retomada e não remove nada; a recuperação dos alarmes corre quando os dados voltam a ser lidos. Em caso de dano, mostra um ecrã de recuperação com **Tentar novamente**, que reabre o mesmo ficheiro, e **Apagar dados locais**, que é destrutivo e exige uma segunda confirmação explícita. O ficheiro corrompido é mantido até essa confirmação; cancelar volta ao ecrã de recuperação. A instância só é fechada enquanto continuar ilegível, e o ficheiro só é removido enquanto continuar danificado, para que uma nova tentativa ou uma confirmação deixada aberta numa atividade não desfaça o que a outra recuperou. Depois de o SQLite assinalar o dano, os caminhos dos alarmes, que correm sem ecrã, não escrevem nada; antes dessa primeira sinalização um processo não o pode saber. A eliminação confirmada remove a base de dados e as preferências e retira as notificações mostradas, pelo que a aplicação volta ao primeiro arranque; as preferências vivem nessa base de dados, pelo que desaparecem com ela. O Room não consegue reabrir uma instância que fechou, pelo que Tentar novamente e Apagar fazem o `LocalData` abrir uma nova e o `AppContainer` é criado outra vez sobre ela; as atividades acompanham essa instância e descartam os ecrãs criados sobre a anterior e, depois de apagar, também a navegação guardada. Um erro de consulta normal é mostrado como erro de operação, não como corrupção, e o MVP não corre `PRAGMA quick_check` em cada arranque. Restaurar um backup é o caminho de recuperação P1 depois de apagar; o MVP não repara o ficheiro no local.

Uma migração destrutiva pendente é um estado de arranque próprio: antes de o Room abrir o ficheiro, o `LocalData` compara o `user_version` do ficheiro com `RiffsDatabase.DESTRUCTIVE_MIGRATIONS` e devolve `MIGRATION_REQUIRED` sem o abrir. O ecrã lê o esquema antigo com SQLite simples, escreve o backup JSON versão 1 com o mesmo validador e pede confirmação. Só depois de a exportação ser bem-sucedida e o utilizador confirmar é que o `LocalData.migrate()` substitui a instância por uma que regista as migrações destrutivas; uma exportação cancelada ou falhada mantém o esquema antigo e mostra `export_error`. Enquanto a migração está pendente, os caminhos dos alarmes e das consultas não escrevem nada, e o backup exportado é restaurado com a importação JSON depois da migração.

## Regras transversais

- **Erros:** cada módulo devolve um `Result` com um `DomainError`; exceções não atravessam a fronteira de um módulo. A UI mapeia os erros para [`ui-copy.md`](./ui-copy.md).
- **Logs:** estruturados, com IDs de item e códigos de erro. Nunca URLs, títulos, notas, conteúdo de backup ou credenciais.
- **Tempo e aleatoriedade:** `Clock`, `TimeZoneSource` e `IdGenerator` são injetados. `java.time` é a única biblioteca de datas.
- **Fuso:** a hora local é a fonte e o cálculo usa `TimeZoneSource.current()`. O `zoneId` guardado é a zona da última interpretação; numa mudança de fuso, a hora local mantém-se, o `zoneId` é atualizado e o instante é recalculado antes de reagendar. Decisões: [ADR 0003](./adr/0003-wall-clock-recurrence.md) e [ADR 0007](./adr/0007-calculation-zone.md).
- **Concorrência:** corrotinas e `Flow`; transações Room para escritas de várias linhas; um escritor por tabela; I/O em `Dispatchers.IO`. Um alarme que dispara durante uma edição, adiamento, eliminação ou importação relê o item e a data efetiva: se o item foi eliminado ou a data mudou, não apresenta notificação; se ainda coincide, apresenta. A importação cancela e reconstrói os alarmes só depois do commit.
- **Fronteiras verificáveis:** as fronteiras de pacote deste documento são verificadas por um teste de arquitetura (Konsist na JVM, `make test`) que falha quando um pacote de domínio importa `android.*` ou quando um pacote depende de outro que não possui; apenas ficheiros de adaptador de plataforma com nome `Android*` podem importar `android.*`. Ver [`conventions.md`](./conventions.md) §1.17. Se o Konsist for rejeitado, uma regra de import equivalente do detekt corre em `make lint`.
- **Configuração:** [`configuration.md`](./configuration.md).
- **Segurança:** [`security.md`](./security.md).
- **Offline:** não há rede no MVP. Os fornecedores de metadados futuros são opcionais e falham sem bloquear as operações locais.

## Estrutura do repositório

```
app/
  src/main/kotlin/io/github/creativedean/riffs/
    capture/          extração, validação e comparação de links
    items/            ciclo de vida e persistência do Item
    reminders/        lembrete, regra, ocorrência efetiva, adiar/concluir
    recurrence/       aritmética de datas e DST
    share/            adaptador do intent de partilha
    schedule/         adaptador do AlarmManager e recetores
    notification/     conteúdo e ações da notificação
    backup/           codec JSON, exportação e importação
    preferences/      preferências
    ui/               ecrãs Compose, navegação e view models
    AppContainer.kt   grafo de dependências manual
  src/test/kotlin/io/github/creativedean/riffs/          testes unitários e de integração
  src/androidTest/kotlin/io/github/creativedean/riffs/   testes instrumentados
api/
  backup.schema.json                  contrato do backup
docs/
```

`io.github.creativedean.riffs` é o pacote da aplicação. Fica fixo antes da primeira release; mudá-lo mais tarde é uma renomeação, não uma migração de dados.

## Testes na arquitetura

Ver [`testing.md`](./testing.md). A interface de um módulo é a sua superfície de teste. As regras temporais testam-se através de `recurrence` com relógio e fuso fixos; o agendamento através da costura `Scheduler`; o backup através de um round-trip e de uma suite de ficheiros inválidos.
