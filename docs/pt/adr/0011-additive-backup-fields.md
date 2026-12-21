# Campos aditivos do backup são ignorados dentro de uma versão do esquema

> [English](../../adr/0011-additive-backup-fields.md)


**Estado:** Aceite

## Contexto

[`api.md`](../api.md) §5 promete que um novo campo opcional é compatível dentro de `schemaVersion = 1` e que o leitor o ignora. O descodificador rejeitava chaves desconhecidas e [`api/backup.schema.json`](../../../api/backup.schema.json) definia `additionalProperties: false` em todos os objetos, pelo que um leitor antigo recusava um documento aditivo. O contrato tinha de escolher entre leituras aditivas compatíveis com versões futuras e um formato estrito que obriga a subir a versão.

## Decisão

Um documento da versão 1 mantém o mesmo `schemaVersion` quando uma alteração só acrescenta campos opcionais. O leitor ignora propriedades desconhecidas em todos os níveis do objeto, o esquema permite propriedades adicionais e a exportação escreve apenas os campos que a versão atual conhece.

Remover, renomear, mudar o tipo ou o significado de um campo, ou tornar obrigatório um campo opcional, continua a subir o `schemaVersion`. Uma `schemaVersion` desconhecida continua a ser rejeitada com `unsupported_schema_version`.

Os campos ignorados não são preservados numa exportação posterior. Um campo cuja ausência altera a interpretação dos dados conhecidos não é, por isso, aditivo e tem de subir o `schemaVersion`.

## Alternativas consideradas

- **Esquema estrito:** manter `additionalProperties: false` e rejeitar campos desconhecidos. Apanha gralhas em campos opcionais e não deixa cair um campo não reconhecido na exportação, mas cada campo aditivo exige um novo `schemaVersion`, e um leitor antigo rejeita um documento de um escritor mais recente que continua a declarar a versão 1.
- **Preservar os campos desconhecidos através da importação:** mantê-los e escrevê-los novamente na exportação. Evita a perda, mas a aplicação substitui o estado entidade a entidade e não tem onde guardar dados desconhecidos antes de existirem os campos de domínio correspondentes; faria transbordar o formato do ficheiro para o domínio.

## Consequências

- Os testes cobrem propriedades desconhecidas ao nível do documento, item, lembrete e preferências, e um golden do esquema inclui um documento aditivo.
- Uma gralha num campo opcional é ignorada em vez de rejeitada; os testes de validação e o esquema continuam a guardar os campos conhecidos.
- Importar um backup aditivo mais recente numa versão antiga e exportá-lo novamente perde os campos que essa versão não conhecia.
