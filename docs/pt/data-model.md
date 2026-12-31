# Modelo de dados

> [English](../data-model.md)


Os termos vivem em [`CONTEXT.pt.md`](../../CONTEXT.pt.md). As regras de nomes e migrações vivem em [`conventions.md`](./conventions.md). O contrato do backup vive em [`api.md`](./api.md).

## 1. Princípios

- **Os dados de origem são mutáveis; os derivados são reconstruíveis.** A origem é o item, o lembrete, a regra de recorrência e as preferências. Os estados `Pendente`, `Atrasada` e `Adiada`, a data regular seguinte, o agendamento da notificação e o documento de backup são derivados. `Item.status` é origem e pertence a `items`.
- **Cada entidade tem um módulo dono** que é o único a escrevê-la. Os outros módulos leem através da interface do dono.
- **O MVP não guarda histórico de ocorrências.** Existe uma ocorrência efetiva por item; as ocorrências passadas não são guardadas.
- **Os identificadores são estáveis.** Sobrevivem ao backup e ao restauro e nunca são reutilizados.
- **Os tempos são hora de parede local com fuso.** O instante absoluto é derivado no momento de agendar.

## 2. Entidades

### `Item`

- **Propósito:** o conteúdo guardado: uma música, álbum, playlist ou outro link.
- **Dono:** `items`.
- **Tipo:** origem.
- **Chave:** `id` (UUID v4, interno e público no backup).
- **Campos:**

| Campo | Tipo | Obrigatório | Significado |
|---|---|---|---|
| `id` | UUID | Sim | Identificador estável |
| `url` | texto | Sim | URL original, sem espaços à volta; parâmetros preservados |
| `title` | texto | Não | Escrito pelo utilizador, até 200 caracteres; obtê-lo dos metadados fica para o futuro |
| `contentType` | enum `music`, `album`, `playlist`, `other` | Não | Escolhido pelo utilizador; nulo quando desconhecido |
| `notes` | texto | Não | Escritas pelo utilizador, até 10 000 caracteres; nulo quando não há |
| `status` | enum `active`, `completed` | Sim | `suspended` e `archived` são P1 |
| `createdAt` | instante (UTC) | Sim | Criação |
| `updatedAt` | instante (UTC) | Sim | Última alteração |

- **Invariantes:** `url` é um URL absoluto válido com esquema `http` ou `https`; `id` nunca muda; `title` tem no máximo 200 caracteres e `notes` no máximo 10 000, contados em code points Unicode; `updatedAt >= createdAt`; um item eliminado é removido, não marcado. No MVP, todo o item tem exatamente um lembrete. `status = completed` se e só se o lembrete é pontual, `effectiveLocal` é nulo e `lastCompletedAt` não é nulo; `status = active` se e só se `effectiveLocal` não é nulo. Nenhuma outra combinação é válida. `items` é o único módulo que escreve `status`. A allow-list de serviços suportados e o limite de 64 KiB do link (PRD FR-CAP-001 e FR-CAP-007) são políticas de captura, não invariantes de armazenamento: um link confirmado explicitamente pelo utilizador pode apontar para qualquer host `http(s)`, e um caminho de navegação é aceite com aviso.
- **Relações:** exatamente um `Lembrete` no MVP, criado por `reminders.createWithItem`. Uma versão futura pode admitir zero lembretes, mas esse estado exige um estado próprio e não existe no MVP.

### `Lembrete`

- **Propósito:** o agendamento que traz um item de volta, incluindo a única ocorrência efetiva.
- **Dono:** `reminders`.
- **Tipo:** origem (a data efetiva é origem porque o adiamento a pode mudar; a data regular é derivada).
- **Chave:** `itemId` (um lembrete por item, único).
- **Campos:**

| Campo | Tipo | Obrigatório | Significado |
|---|---|---|---|
| `itemId` | UUID | Sim | Item dono; único |
| `ruleId` | UUID | Não | Nulo num lembrete pontual |
| `effectiveLocal` | data e hora local | Não | A única ocorrência seguinte, em hora de parede; nula quando um lembrete pontual é concluído |
| `zoneId` | fuso IANA | Sim | Zona da última interpretação; atualizada para a zona atual do dispositivo na mudança, preservando a hora local |
| `isPostponed` | booleano | Sim | Verdadeiro enquanto a data efetiva difere da regular |
| `lastCompletedAt` | instante (UTC) | Não | Última conclusão |
| `createdAt` | instante (UTC) | Sim | Criação |
| `updatedAt` | instante (UTC) | Sim | Última alteração |

- **Invariantes:** uma linha por item; um lembrete ativo tem sempre `effectiveLocal`; `isPostponed` só é verdadeiro quando `effectiveLocal` não é nulo; a ocorrência efetiva e a regular nunca coexistem.
- **Relações:** pertence a um `Item`; zero ou uma `Recorrência`.

### `Recorrência`

- **Propósito:** a regra que calcula a ocorrência regular.
- **Dono:** `reminders`.
- **Tipo:** origem.
- **Chave:** `id` (UUID v4).
- **Campos:**

| Campo | Tipo | Obrigatório | Significado |
|---|---|---|---|
| `id` | UUID | Sim | Identificador estável |
| `frequency` | enum `daily`, `weekly` | Sim | `monthly` e `custom` são P1 |
| `interval` | inteiro | Sim | 1 no MVP; 1–99 quando a P1 abrir |
| `anchorLocalDate` | data local | Sim | Primeira data; fixa o dia da semana no semanal |
| `anchorLocalTime` | hora local | Sim | Hora de parede, por exemplo 09:00 |
| `anchorDayOfMonth` | inteiro 1–31 | Não | Só mensal (P1) |
| `advancePolicy` | enum `fixed` | Sim | `afterCompletion` é P2 |
| `createdAt` | instante (UTC) | Sim | Criação |
| `updatedAt` | instante (UTC) | Sim | Última alteração |

- **Invariantes:** as regras diária e semanal têm `interval = 1` no MVP; a hora-âncora é válida; uma regra mensal tem `anchorDayOfMonth`; a política é explícita.
- **Relações:** pertence a um `Lembrete`; é eliminada com ele.

### `Preferências`

- **Propósito:** preferências locais que mudam a apresentação e a hora predefinida, e o que este dispositivo regista sobre si próprio.
- **Dono:** `preferences`.
- **Tipo:** origem.
- **Chave:** singleton (`id = 1`).
- **Campos:**

| Campo | Tipo | Obrigatório | Significado |
|---|---|---|---|
| `theme` | enum `system`, `light`, `dark` | Sim | Por omissão `system` |
| `dateFormat` | enum `system`, `dmy` | Sim | Por omissão `system` |
| `defaultReminderTime` | hora local | Sim | Por omissão `09:00` |
| `updatedAt` | instante (UTC) | Sim | Última alteração |
| `notificationsRequested` | booleano | Sim | O pedido de permissão do sistema já foi mostrado; por omissão é falso |
| `lastBackupAt` | instante (UTC) | Não | Última exportação bem-sucedida; nulo quando não há nenhuma |

- **Guardado hoje:** `notificationsRequested` e `lastBackupAt`. São factos sobre este dispositivo, pelo que o backup não os leva e uma importação mantém-nos. `theme`, `dateFormat`, `defaultReminderTime` e `updatedAt` ainda não são guardados; a exportação escreve os seus valores por omissão.
- **Invariantes:** valores fora do intervalo voltam ao valor por omissão e são registados como código, nunca com dados pessoais.

## 3. Diagrama de relações

```
Item 1 ──── 1 Reminder (MVP) ──── 0..1 RecurrenceRuleRule
  │
  └── status: active | completed

Preferences (singleton)

Derivado, não guardado:
  OccurrenceState = pending | overdue | postponed | occurrenceCompleted
  RegularOccurrence (from the rule)
  NotificationSchedule (from the effective occurrence + zone)
```

## 4. Derivação e reconstrução

Esta secção descreve a derivação técnica; o comportamento de produto está no PRD, secção 7.

**Nomes.** `nextOccurrence` é o conceito do domínio; o valor local persistido é `effectiveLocal`; `nextEvent` é a consulta do agendador que devolve a data local futura mais cedo, que pode ser a ocorrência efetiva ou a regular seguinte.

- **Ocorrência regular:** `recurrence.regularAt(rule, at, zone)` calcula a próxima data e hora local regular a partir da âncora, da frequência e do intervalo.
- **Ocorrência efetiva:** guardada em `Lembrete.effectiveLocal`. É igual à regular até o utilizador a adiar. Quando a ocorrência regular seguinte chega antes de uma ação, substitui a efetiva; a anterior desaparece (não há histórico).
- **Evento seguinte:** o agendador usa sempre o mais cedo entre `effectiveLocal` e a próxima ocorrência regular, mas só se for futuro. Se a adiada for 20 de novembro e a regular seguinte for 22 de novembro, agenda 20; quando 20 dispara sem ação, `nextEvent` devolve 22 e o alarme é reagendado; quando 22 dispara, `onAlarm` substitui `effectiveLocal` por 22, limpa `isPostponed` e devolve a entrada de 22; `nextEvent` agenda a regular seguinte. Se a adiada for posterior à regular (25 contra 22), `nextEvent` devolve 22; o único alarme do item é o das 22 e nunca chega a existir um alarme às 25. Quando 22 dispara, substitui a adiada. Se ambas já passaram, `rescheduleAll` normaliza para a regular mais recente e agenda a próxima futura. Isto garante que a regular nunca deixa de ser agendada.
- **Chave do alarme:** a ocorrência é identificada pela data e hora local (`effectiveLocal`), não por um instante. A conversão para instante acontece só no `Scheduler`, com a zona atual. Uma mudança de fuso não muda a chave local.
- **Concluir:** conclui cedo ou depois da data devida. Define `lastCompletedAt` como agora; um pontual limpa `effectiveLocal` e conclui o item; um recorrente define `effectiveLocal` como a primeira ocorrência regular após agora e limpa `isPostponed`. O alarme é substituído e a notificação removida.
- **Estado:** derivado na leitura a partir de `effectiveLocal`, `isPostponed`, `lastCompletedAt` e `now`:
  - `Pendente`: `effectiveLocal > now`.
  - `Atrasada`: `effectiveLocal <= now` e a ocorrência regular ainda não a substituiu.
  - `Adiada`: `Pendente` com `isPostponed = true`.
  - `Concluída`: o lembrete pontual foi concluído; num recorrente, a próxima regular já é a efetiva.
- **Agendamento da notificação:** derivado do evento seguinte; nunca é guardado como segunda fonte de verdade. É reconstruído no arranque, na mudança de hora, na mudança de fuso, na atualização da aplicação, na mudança de permissão e na importação.
- **Backup:** o documento exportado é derivado das entidades de origem; não é lido de volta como armazenamento vivo. A importação substitui as entidades de origem e reconstrói o agendamento.

## 5. Migrações e backup

Os nomes das tabelas são `snake_case` no plural e as colunas são `camelCase`, seguindo a [`conventions.md`](./conventions.md) §1.18.

- A versão do esquema Room começa em `1`. As migrações são numeradas, testadas contra uma base anonimizada, e uma migração publicada nunca é editada. A versão `1` contém `items`; a versão `2` acrescenta `reminders`, com chave `itemId`, chave estrangeira para o item e `ON DELETE CASCADE`; a versão `3` acrescenta `recurrence_rules` com chave `id`, e `reminders.ruleId` referencia-a (`null` num lembrete pontual); a versão `4` acrescenta `preferences`, de uma só linha; a versão `5` acrescenta a `items` as colunas anuláveis `title`, `contentType` e `notes`. Os formulários guardam `title` e `notes` sem espaços à volta e um campo em branco como nulo.
- O Room exporta o esquema para `app/schemas/` (`exportSchema = true`), e esse diretório é versionado. Uma alteração de esquema é revista como código. Os ficheiros são `app/schemas/<base de dados>/<versão>.json`, e a versão `1` é versionada com a primeira entidade. As migrações usam `room-testing`; `fallbackToDestructiveMigration` nunca é usado, e o detekt falha a compilação se aparecer.
- As migrações desde 0.2.0 (versões `2` a `5`) são aditivas e preservam todas as linhas existentes; cada uma tem um teste da sua versão antiga até ao esquema mais recente. O `RiffsDatabase` regista em `MIGRATIONS` todas as migrações aditivas e em `DESTRUCTIVE_MIGRATIONS` todas as que não preservam todas as linhas; `fallbackToDestructiveMigration` nunca substitui nenhuma delas.
- Uma migração destrutiva não corre dentro da abertura da base de dados. Antes de o Room abrir o ficheiro, o `LocalData` lê o `user_version` do ficheiro e verifica as migrações destrutivas que teriam de correr. Se houver uma pendente, a abertura devolve `MIGRATION_REQUIRED` e o ficheiro fica no esquema antigo. O ecrã de arranque lê o esquema antigo com SQLite simples, exporta o mesmo backup JSON versão 1 com o mesmo validador e pede confirmação. Só depois de a exportação ser bem-sucedida e o utilizador confirmar é que o `LocalData.migrate()` reabre o Room com as migrações destrutivas registadas. Se a exportação for cancelada ou falhar, a migração não corre, o esquema antigo mantém-se e o ecrã mostra `export_error` (`export_too_large` ou `export_partial_warning` quando aplicável). O backup exportado é o caminho de recuperação: é restaurado com a importação JSON depois da migração. Os caminhos dos alarmes e das consultas não tocam no ficheiro enquanto a migração está pendente.
- O backup JSON tem o seu próprio `schemaVersion`, independente da versão Room. A importação valida o documento contra [`api/backup.schema.json`](../../api/backup.schema.json) e depois valida o estado semântico (`invalid_state`) antes de tocar nos dados. Campos desconhecidos dentro de `schemaVersion = 1` são ignorados na importação ([ADR 0011](./adr/0011-additive-backup-fields.md)); a exportação escreve apenas os campos que a versão atual conhece. Os URLs são validados como absolutos `http(s)` com host, com o esquema comparado sem diferenciar a caixa, e limitados a 64 KiB em bytes UTF-8; um URL sem host ou maior é rejeitado com `invalid_document`. A allow-list de captura não é aplicada, para que um backup preserve links que o utilizador já confirmou.
- A importação é atómica até ao commit: validar, abrir uma transação, apagar os dados operacionais atuais e as preferências que o backup leva, inserir o backup e fazer commit. Uma falha antes do commit volta atrás; depois do commit, os dados restaurados mantêm-se e uma falha na reconstrução do agendamento é reportada como `schedule_error` sem reversão nem nova tentativa automática ([ADR 0012](./adr/0012-schedule-error-without-retry.md)). O importador restaura `items`, `reminders` e `recurrence_rules`; a tabela `preferences` ainda não guarda os valores do seu bloco, pelo que o bloco é validado mas não é persistido, e o que o dispositivo regista sobre si próprio fica como está. Os campos opcionais do item (`title`, `contentType` e `notes`) são exportados e restaurados como foram escritos; um valor de `contentType` desconhecido é rejeitado com `invalid_document`. Um `title` ou `notes` acima do limite é rejeitado com `invalid_document`; o formulário não o aceita, e o schema do backup declara-o como `maxLength`, que conta code points como o formulário e o importador. Uma regra com `interval = 1` no MVP, sem `anchorDayOfMonth`, referenciada por exatamente um lembrete, e o lembrete de um item concluído sem regra são verificações semânticas (`invalid_state`).
- A exportação inclui `schemaVersion`, `exportedAt`, `Item`, `Lembrete`, `Recorrência` e `Preferências`, com IDs estáveis e horas de parede locais. Não inclui o agendamento das notificações nem histórico de ocorrências.
- Uma base de dados que não abre ou não migra, ou uma consulta que devolve `SQLITE_CORRUPT`/`SQLITE_NOTADB`, nunca é apagada ou recriada em silêncio. Um erro de consulta normal é um erro de operação, não corrupção. Uma falha temporária ao abrir (FR-BKP-007) também não é corrupção: o ecrã oferece apenas tentar novamente e nada remove o ficheiro. O ecrã de recuperação oferece nova tentativa e uma eliminação destrutiva confirmada; o ficheiro corrompido é mantido até à confirmação, a eliminação remove a base de dados e as preferências, e restaurar um backup é o caminho de recuperação P1.
- Os enums são guardados como um valor de string estável, nunca como `ordinal`; o type converter é explícito e testado. O `ordinal` é posicional e quebra quando o enum é reordenado, e mudar um valor guardado é uma migração.

## 6. Retenção, exportação e eliminação

- **Retenção:** os dados ficam no dispositivo até o utilizador os apagar ou desinstalar a aplicação. Não há retenção num servidor.
- **Eliminar um item:** eliminar o lembrete e a regra na mesma transação, cancelar o alarme e remover a notificação.
- **Eliminar todos os dados:** a importação com «substituir» substitui os dados operacionais. Uma ação dedicada «apagar tudo» nas definições é P1; a eliminação destrutiva do ecrã de recuperação (FR-BKP-007) só existe quando a base de dados não abre.
- **Exportação:** iniciada pelo utilizador, para um destino escolhido através do Storage Access Framework. O ficheiro pode conter dados pessoais; a interface diz isso.
- **Desinstalação:** remove os dados locais. Só um backup exportado os pode restaurar.
- **Sem histórico:** as ocorrências concluídas não são retidas para além de `lastCompletedAt`; `Perdida` e `Ignorada` só voltam com o histórico (P2).
