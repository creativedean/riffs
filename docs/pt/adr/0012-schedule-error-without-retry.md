# Uma falha na reconstrução do agendamento após a importação não é repetida automaticamente

> [English](../../adr/0012-schedule-error-without-retry.md)


**Estado:** Aceite

## Contexto

A importação confirma os dados restaurados antes de reconstruir o agendamento das notificações. Os documentos do produto diziam que uma falha na reconstrução mantém os dados restaurados, devolve `schedule_error` e tenta novamente. O código devolve `ImportResult.RestoredWithoutSchedule` com `ImportError.SCHEDULE_ERROR`, e o módulo de agendamento que possui a recuperação em segundo plano chega com a 0.3.0.

## Decisão

Uma falha na reconstrução do agendamento depois de a importação confirmar mantém os dados restaurados e devolve `schedule_error` sem reverter. O MVP não repete a reconstrução automaticamente. O código `schedule_error` mapeia para `import_reschedule_error`, e a UI diz ao utilizador que os dados foram importados mas as notificações não foram reagendadas.

## Alternativas consideradas

- **Ciclo de novas tentativas imediato na importação:** esconde uma falha transitória, mas acrescenta tentativas e tempos que nenhum documento define e bloqueia o resultado da importação num adaptador que pode continuar avariado.
- **Nova tentativa em segundo plano através do `WorkManager`:** é o caminho de recuperação certo quando o módulo de agendamento o possui, mas o `WorkManager` não está ligado na 0.2.x e este trabalho antecede o marco do agendamento.
- **Reverter a importação:** contradiz a decisão de produto de manter os dados restaurados quando só o agendamento derivado falha.

## Consequências

- Os documentos, os critérios FR-BKP-005 e D-018 do PRD, os testes e os textos da UI deixam de prometer uma nova tentativa automática.
- O utilizador mantém os dados restaurados e pode voltar a importar o backup; o marco do agendamento pode acrescentar uma reconstrução em segundo plano sem alterar os dados confirmados.
