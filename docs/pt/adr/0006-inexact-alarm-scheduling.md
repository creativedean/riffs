# Alarmes inexatos com recuperação

> [English](../../adr/0006-inexact-alarm-scheduling.md)


**Estado:** Aceite

## Contexto

A entrega é aproximada por decisão de produto ([ADR 0004](./0004-approximate-notification-delivery.md)). O Android oferece alarmes exatos, alarmes inexatos com janela e trabalho diferível. Alarmes exatos exigem permissão especial e são desencorajados para aplicações que não sejam relógios ou calendários. Em Doze, `setWindow()` é adiado para a janela de manutenção; `setAndAllowWhileIdle()` é a API recomendada para entrega aproximada enquanto o dispositivo está inativo.

## Decisão

O agendamento principal usa `AlarmManager.setAndAllowWhileIdle()` com `RTC_WAKEUP`, um `PendingIntent` único por item e chave local da ocorrência, e sem permissão de alarmes exatos. A notificação leva o item e a chave local, para que uma ação antiga possa ser validada antes de executar; a chave local sobrevive a uma mudança de fuso.

A aplicação reconstrói os agendamentos quando:
- O dispositivo reinicia (`BOOT_COMPLETED`).
- A hora do sistema muda (`TIME_SET`).
- O fuso horário muda (`TIMEZONE_CHANGED`).
- A aplicação é atualizada (`MY_PACKAGE_REPLACED`).
- A aplicação retoma e deteta que a permissão de notificações mudou.
- O utilizador cria, edita, adia, conclui ou elimina um item.

`WorkManager` fica reservado para manutenção e tentativas de recuperação; não é o temporizador principal.

## Alternativas consideradas

- **`setWindow()` com 15 minutos:** respeita melhor a janela em condições normais, mas é adiado em Doze e o mínimo da janela é 10 minutos. Perde fiabilidade exatamente quando o dispositivo está parado.
- **`setExactAndAllowWhileIdle()`:** mais preciso, mas exige `SCHEDULE_EXACT_ALARM` e contraria o ADR 0004.
- **WorkManager como temporizador principal:** usa `JobScheduler`, que é adiado em Doze; não serve para uma hora-alvo.
- **Serviço em primeiro plano:** garante execução, mas mostra uma notificação permanente e gasta bateria para um lembrete pessoal.

## Referências

Verificado na documentação Android: `setAndAllowWhileIdle()` entrega dentro de uma hora no Android 12+ quando não há restrições de bateria; `setWindow()` é adiado em Doze. <https://developer.android.com/training/scheduling/alarms>.

## Consequências

Em condições normais, a notificação chega perto da hora efetiva. Em Doze, o Android pode atrasar a entrega; no Android 12+, um alarme inexato pode chegar até cerca de uma hora depois. A interface não promete o minuto.

O custo é um recetor de arranque e de mudança de hora, `PendingIntent`s únicos e testes de reconstrução. A ausência de permissão de alarmes exatos reduz a fricção e as restrições de distribuição.
