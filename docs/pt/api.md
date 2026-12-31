# Interfaces públicas e de ficheiro

> [English](../api.md)


O Riffs não tem API HTTP nem servidor. O seu contrato público é o **ficheiro de backup**: um documento JSON que o utilizador exporta e importa. O contrato legível por máquina é [`api/backup.schema.json`](../../api/backup.schema.json).

## 1. Princípios

- **Formato:** JSON UTF-8, um documento, sem compressão. UTF-8 malformado é rejeitado em vez de substituído.
- **Versionamento:** `schemaVersion` é um inteiro. O MVP lê e escreve a versão `1`; uma versão desconhecida é rejeitada. Novas frequências de recorrência (mensal ou personalizada) ou políticas de conclusão também exigem um novo `schemaVersion`.
- **Identificadores:** strings UUID canónicas em minúsculas, estáveis entre exportação e restauro.
- **Tempos:** instantes em RFC 3339 UTC (`2026-11-15T18:00:00Z`); valores de hora de parede em ISO local sem offset (`2026-11-15T18:00:00`) mais um `zoneId` IANA quando a entidade o exige.
- **Sem segredos:** o ficheiro não contém credenciais nem tokens.
- **Tamanho:** o importador lê no máximo 5 MiB, rejeitando um ficheiro maior antes de o analisar e sem o carregar por inteiro.

## 2. Erros

O importador usa códigos estáveis, legíveis por máquina. A interface mapeia-os para [`ui-copy.md`](./ui-copy.md); o código bruto é registado sem o conteúdo do ficheiro.

| Código | Causa | Resultado | Chave UI |
|---|---|---|---|
| `invalid_json` | O ficheiro não é JSON válido ou não é UTF-8 válido | Nenhum dado muda | `import_error` |
| `unsupported_schema_version` | `schemaVersion` falta ou não é `1` | Nenhum dado muda | `import_error` |
| `invalid_document` | O documento falha o JSON Schema | Nenhum dado muda | `import_error` |
| `duplicate_id` | Duas entidades partilham um ID | Nenhum dado muda | `import_error` |
| `dangling_reference` | Um lembrete aponta para um item ou regra inexistente | Nenhum dado muda | `import_error` |
| `invalid_state` | Item ativo sem `effectiveLocal`, item concluído com `effectiveLocal`, item sem lembrete ou `status` incoerente | Nenhum dado muda | `import_error` |
| `file_too_large` | O ficheiro tem mais de 5 MiB | Nenhum dado muda | `import_too_large` |
| `io_error` | O ficheiro não pode ser lido ou escrito | Nenhum dado muda | `import_error` |
| `schedule_error` | Os dados foram restaurados, mas a reconstrução do agendamento das notificações falhou | Dados restaurados; sem reversão | `import_reschedule_error` |

Uma mensagem de erro nunca contém o caminho do ficheiro, o URL, o título ou as notas.

Todos os códigos exceto `schedule_error` rejeitam o ficheiro antes de a transação confirmar, pelo que nenhum dado muda. O `schedule_error` é devolvido depois do commit como `RestoredWithoutSchedule`; os dados restaurados mantêm-se e a reconstrução não é repetida automaticamente ([ADR 0012](./adr/0012-schedule-error-without-retry.md)).

## 3. Autenticação e autorização

Não aplicável. O ficheiro é escolhido pelo utilizador através do Storage Access Framework do Android. A aplicação não pede acesso à rede no MVP.

## 4. Operações

### Exportar

- **Propósito:** escrever um backup completo das entidades de origem.
- **Entrada:** o URI de destino; o seletor sugere `riffs-AAAA-MM-DD-HHmm.json`, com a hora local do dispositivo, e a exportação declara `application/json`.
- **Saída:** um documento JSON que cumpre o schema, com o mesmo limite de 5 MiB da importação. A aplicação lê itens e lembretes numa única transação Room e serializa e valida o documento completo com o mesmo validador da importação antes de abrir o destino, pelo que nunca escreve um documento que a aplicação recusaria restaurar. Escreve um ficheiro temporário, copia-o para o URI escolhido e elimina o temporário; quando não há temporário disponível, escreve diretamente e valida o resultado. Uma falha ao escrever o ficheiro temporário ou ao abrir o destino deixa intacto um backup existente; só uma falha depois de o destino ser aberto elimina o ficheiro parcial no destino. Falhas da plataforma, como uma permissão do Storage Access Framework revogada (`SecurityException`), são mapeadas para `export_error` ou `io_error` e nunca escapam. Uma falha de escrita no destino é reportada como `export_error` e a aplicação não afirma que o backup foi escrito. Se a escrita direta de recurso falhar depois de abrir o destino, o ficheiro parcial no destino é eliminado; quando a eliminação também falha, o erro avisa que pode ter ficado um ficheiro parcial.
- **Erros:** `io_error`, `file_too_large`, mais `export_error` quando o instantâneo falha a mesma validação da importação (nenhum ficheiro é escrito). Se o documento exceder 5 MiB, a exportação falha e não escreve um ficheiro parcial. A UI mapeia-os para `export_error` e `export_too_large`; quando pode ter ficado um ficheiro parcial, mostra também `export_partial_warning`.
- **Antes do seletor:** a interface consulta `readiness`, para que não se crie nenhum ficheiro quando não há dados, o documento excede o limite ou falha a validação; `export` repete as verificações de tamanho e validação.
- **Idempotente:** sim; o mesmo estado produz o mesmo documento, exceto `exportedAt`. Os arrays são ordenados por ID estável (itens por `id`, lembretes por `itemId`, regras por `id`).

O documento inclui `items`, `reminders`, `recurrenceRules` e `preferences`. Não inclui o agendamento das notificações nem histórico de ocorrências. As regras de recorrência são exportadas do armazenamento; os valores do bloco `preferences` ainda não são guardados, pelo que uma exportação leva os valores predefinidos documentados. O que o dispositivo regista sobre si próprio (permissão de notificações pedida, último backup) não faz parte do documento.

### Importar

- **Propósito:** restaurar um backup **substituindo** os dados operacionais atuais.
- **Entrada:** um documento JSON de um seletor que aceita `application/json` e `text/plain`; o tipo MIME declarado não é tido como certo.
- **Saída:** o estado restaurado e o agendamento reconstruído.
- **Erros:** todos os códigos da secção 2.
- **Idempotente:** sim; importar o mesmo documento duas vezes deixa o mesmo estado.

A importação corre numa transação: validar o schema, validar o estado semântico, substituir os dados operacionais atuais, fazer commit e reconstruir o agendamento. Uma falha antes do commit volta atrás; uma falha depois do commit mantém os dados restaurados e devolve `schedule_error` sem repetir automaticamente ([ADR 0012](./adr/0012-schedule-error-without-retry.md)). O utilizador vê um resumo antes de confirmar; `check` lê e valida o ficheiro primeiro, pelo que um ficheiro inutilizável é recusado sem perguntar, e `import` volta a validá-lo.

O importador restaura `items`, `reminders` e `recurrence_rules`. A tabela `preferences` ainda não guarda os valores do seu bloco, pelo que o bloco é validado mas não é persistido, e o que o dispositivo regista sobre si próprio fica como está. Esse limite desaparece quando os valores das preferências forem guardados. Os campos opcionais do item (`title`, `contentType` e `notes`) são exportados e restaurados tal como foram escritos. `title` tem no máximo 200 code points e `notes` no máximo 10 000 (`maxLength` no schema); a importação rejeita um ficheiro acima de qualquer um dos limites com `invalid_document` e deixa os dados inalterados.

A validação semântica cobre o que o JSON Schema não consegue ver entre arrays: um item ativo tem um lembrete com `effectiveLocal`; um item concluído tem `effectiveLocal` nulo, `lastCompletedAt` preenchido e `ruleId` nulo; `isPostponed = true` exige `effectiveLocal` não nulo; o MVP aceita apenas `interval = 1` e rejeita `anchorDayOfMonth`; cada regra é referenciada por exatamente um lembrete; `updatedAt >= createdAt` em itens, lembretes e regras; `lastCompletedAt` não está no futuro; o `zoneId` é uma zona IANA válida (um identificador de região, não um offset fixo); datas e horas locais são válidas; não há item sem lembrete; o `ruleId` de um lembrete resolve para uma regra; cada URL é um URL absoluto `http(s)` com host, com o esquema comparado sem diferenciar a caixa, e tem no máximo 64 KiB em bytes UTF-8, e a allow-list de captura não é aplicada; um URL maior ou sem host rejeita o ficheiro com `invalid_document` (o `maxLength` do JSON Schema conta code points, por isso o importador aplica o limite de 64 KiB em bytes UTF-8 à parte); os IDs são UUID canónicos em minúsculas, únicos, e as referências resolvem.

## 5. Compatibilidade

- **Alteração aditiva:** um novo campo opcional é compatível dentro de `schemaVersion = 1`. O esquema permite propriedades adicionais e o leitor ignora campos desconhecidos em todos os níveis do objeto. A exportação escreve apenas os campos que a versão atual conhece, pelo que os campos ignorados não são preservados ([ADR 0011](./adr/0011-additive-backup-fields.md)).
- **Alteração disruptiva:** remover um campo, renomear, mudar o tipo, mudar o significado ou tornar obrigatório um campo opcional sobe o `schemaVersion`. Um campo cuja ausência altera a interpretação dos dados conhecidos não é aditivo.
- **Versão desconhecida:** rejeitada com `unsupported_schema_version`; a aplicação nunca adivinha.
- **Verificação do schema:** o CI valida o ficheiro de schema e um conjunto de documentos golden. Uma alteração ao schema e aos golden é revista como código.
- **Envelope encriptado (P2):** não faz parte do `schemaVersion = 1`; o importador do MVP rejeita-o com `invalid_document`.
