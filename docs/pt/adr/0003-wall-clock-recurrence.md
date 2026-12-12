# Recorrência em hora de parede local

> [English](../../adr/0003-wall-clock-recurrence.md)


**Estado:** Aceite; clarificado por [0007](./0007-calculation-zone.md)

## Contexto

O produto promete que «às 9h» continua a ser às 9h depois de uma mudança de fuso ou de hora legal. O Android agenda instantes absolutos. É preciso escolher o que é dado de origem e o que é derivado, e o que acontece nas horas que existem duas vezes ou não existem.

## Decisão

A data e a hora de origem são **hora de parede local** com o fuso associado (zona IANA). O instante absoluto é derivado no momento de agendar.

- Mudar de fuso não desloca a hora local da recorrência.
- Na primavera, uma hora inexistente (por exemplo 02:30) passa para a primeira hora válida seguinte.
- No outono, uma hora ambígua (por exemplo 02:30) usa a primeira ocorrência.
- A recorrência mensal preserva o dia-âncora: 31 → último dia do mês curto → 31.

## Alternativas consideradas

- **Guardar o instante UTC:** é simples de agendar, mas faz «9h» passar a «10h» quando o utilizador muda de fuso, contra o produto.
- **Guardar uma offset fixa:** funciona até à mudança de hora legal e depois desloca a ocorrência.
- **Usar apenas o fuso do dispositivo sem guardar zona:** não distingue uma viagem de uma alteração de configuração, perde o contexto no backup e torna os testes dependentes da máquina. O ADR 0007 guarda a zona e usa a zona atual no cálculo.

## Consequências

O cálculo precisa de uma biblioteca de fusos e de testes próprios para primavera, outono, mudança de fuso e meses curtos. Os agendamentos são recalculados quando o fuso ou a hora do sistema mudam, sem criar nem perder ocorrências.

A interface mostra sempre a hora local; o instante absoluto nunca é apresentado ao utilizador.
