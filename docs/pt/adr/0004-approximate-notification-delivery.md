# Entrega aproximada de notificações

> [English](../../adr/0004-approximate-notification-delivery.md)


**Estado:** Aceite

## Contexto

O produto é uma aplicação pessoal, local-first, com captura de baixa fricção. A entrega ao minuto no Android exige alarmes exatos, uma permissão especial, negociação com restrições de fabricantes e, mesmo assim, não é garantida. Prometer o minuto cria uma expectativa que a aplicação não controla.

A versão mínima é a API 26 ([ADR 0005](./0005-native-kotlin-stack.md)) e o mecanismo concreto está no [ADR 0006](./0006-inexact-alarm-scheduling.md); esta decisão fixa o comportamento.

## Decisão

O MVP usa entrega aproximada. A aplicação pede ao Android para apresentar a notificação por volta da hora efetiva. O alvo é 15 minutos em condições normais; não é uma janela garantida pela API. Não são pedidas permissões de alarmes exatos no MVP.

A interface diz «por volta das 9h», não «às 9h em ponto».

## Alternativas consideradas

- **Alarmes exatos:** cumprem melhor a hora, mas acrescentam uma permissão especial, fragilidade entre fabricantes e uma promessa que continua a não ser absoluta.
- **Sem notificações, só lista:** elimina o problema técnico, mas falha o ciclo do produto, que depende de a ocorrência chegar ao utilizador.
- **Notificação imediata a cada abertura:** não cumpre o agendamento e transforma o lembrete num aviso passivo.

## Consequências

A entrega pode chegar depois da hora efetiva; os testes verificam o agendamento e a comunicação, não o minuto. Em Doze, o Android pode adiar a entrega até à janela de manutenção seguinte, pelo que o alvo de 15 minutos não é uma garantia. A interface não promete o minuto.

Se a investigação com utilizadores mostrar que a janela incomoda, a decisão reabre-se com um novo ADR, não com uma alteração silenciosa.

A recuperação de agendamentos continua a ser obrigatória; a entrega aproximada não é uma desculpa para perder ocorrências.
