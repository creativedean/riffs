# Ocorrências derivadas, não guardadas

> [English](../../adr/0002-derived-occurrences.md)


**Estado:** Aceite

## Contexto

O MVP não guarda histórico, tem uma única ocorrência efetiva por item e usa apenas **Calendário fixo**. A primeira versão precisa de mostrar se a ocorrência está pendente, atrasada ou adiada, mas não precisa de responder «o que aconteceu há três meses?».

Guardar uma linha por ocorrência obrigaria a criar, substituir e apagar registos que nunca são consultados, e abriria a porta a duas ocorrências ativas por engano.

## Decisão

O MVP guarda o item, a regra de recorrência, a próxima data efetiva, a marca de adiada e a data da última conclusão. Não guarda ocorrências como registos.

Os estados `pending`, `overdue` e `postponed` são derivados da data efetiva e da última ação. `occurrenceCompleted` é uma ação que atualiza a data da última conclusão. `notified`, `cancelled`, `ignored` e `missed` não existem como estados do MVP; `missed` só passa a ser registada quando o histórico existir (P2).

## Alternativas consideradas

- **Guardar uma ocorrência com estado:** aproxima o modelo de uma conceção anterior, mas duplica a próxima data e cria registos que são imediatamente substituídos.
- **Guardar o histórico completo:** é a solução correta para «quantas vezes ouvi isto?», mas está fora do MVP e não deve condicionar o modelo agora.
- **Guardar apenas a próxima data, sem marca de adiada:** perde a distinção entre a data regular e a data adiada que a interface precisa de mostrar.

## Consequências

O modelo fica pequeno e testável: as regras temporais calculam datas, não gerem linhas. A interface deriva o estado a partir da data efetiva. «Perdida» e «Ignorada» ficam ausentes até o histórico entrar.

Acrescentar histórico mais tarde exige uma tabela nova e uma migração, mas não quebra o modelo atual: a ocorrência efetiva continua a ser derivada da regra.

O agendador usa sempre o evento mais cedo entre a ocorrência efetiva e a próxima regular. Se a adiada for ignorada, o alarme da regular dispara e a substitui; a regular nunca deixa de ser agendada.
