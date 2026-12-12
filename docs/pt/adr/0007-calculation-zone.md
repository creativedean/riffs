# A zona de cálculo é a zona atual do dispositivo

> [English](../../adr/0007-calculation-zone.md)


**Estado:** Aceite

## Contexto

O [ADR 0003](./0003-wall-clock-recurrence.md) fixa a hora de parede local e associa-lhe uma zona IANA. Ficou ambíguo se a zona guardada fixa a ocorrência ou se o cálculo usa a zona atual do dispositivo. A ambiguidade aparecia em três sítios: a arquitetura dizia que a zona era atualizada ao reagendar, a configuração dizia que era lida do sistema no cálculo, e o ADR 0003 rejeitava «usar apenas o fuso do dispositivo».

## Decisão

A hora local é a fonte. O cálculo usa sempre `TimeZoneSource.current()`, a zona atual do dispositivo.

O `zoneId` guardado no lembrete é a zona da última interpretação, não uma âncora. Quando a zona do dispositivo muda, a aplicação:
1. preserva a hora local;
2. atualiza `zoneId` para a zona atual;
3. recalcula o instante absoluto;
4. reagenda o alarme.

O instante absoluto nunca é guardado como fonte de verdade.

## Alternativas consideradas

- **Fixar a zona de criação:** viola a promessa «às 9h continua a ser às 9h» quando o utilizador viaja.
- **Não guardar zona nenhuma:** perde o contexto no backup e na auditoria, e torna o restauro dependente de adivinhação.
- **Guardar o instante UTC:** desloca a hora local na mudança de fuso, contra o ADR 0003.

## Consequências

Os testes usam `TimeZoneSource` fixo e cobrem mudança de fuso, primavera e outono. Uma mudança de fuso atualiza o `zoneId` guardado e o instante derivado, sem criar nem perder ocorrências.

O backup leva a hora local e o `zoneId` da última interpretação; o restauro preserva-os como metadados, e o primeiro cálculo usa a zona atual do dispositivo e atualiza o `zoneId`.
