# Riffs

> [English](CONTEXT.md)


Aplicação Android local-first que guarda links musicais e faz regressar cada um ao utilizador na data escolhida.

O glossário é a única fonte das palavras do domínio. Os termos de código são em inglês e aparecem ao lado do termo português; o código usa sempre o identificador inglês. O código, os documentos, os textos da interface e os commits usam estes termos exatamente. Um termo novo entra aqui antes de qualquer outro ficheiro. Este ficheiro não é especificação: âmbito e requisitos vivem no PRD.

## Linguagem

### Conteúdo guardado

**Item** (`Item`):
Registo guardado na aplicação: uma música, álbum, playlist ou outro conteúdo, com link, título e notas. Um item tem no máximo um lembrete.
_Evitar_: favorito, entrada, música (quando se fala do registo)

**Conteúdo** (`Content`):
O recurso externo a que um item aponta: música, álbum, playlist ou outro. O item guarda o link e os dados do utilizador; o conteúdo vive no serviço de origem.
_Evitar_: ficheiro, música (quando se fala do item)

**Item ativo** (`active`, estado):
Item com lembrete que ainda participa no ciclo normal de lembretes.
_Evitar_: pendente (para o item)

**Item concluído** (`completed`, estado):
Item cujo lembrete pontual foi concluído e que não tem ocorrências futuras.

**Item sem lembrete** (sem identificador de código):
Item guardado sem lembrete associado. Uma versão futura poderá admiti-lo; o MVP não oferece um caminho de criação nesse estado.
_Evitar_: caixa de entrada, inbox

**Item suspenso** (`suspended`, P1):
Item que existe, mas não gera notificações temporariamente. P1, fora do MVP.
_Evitar_: pausado

**Item arquivado** (`archived`, P1):
Item conservado, mas fora dos lembretes ativos. P1, fora do MVP.
_Evitar_: apagado

**Metadados** (`Metadata`):
Informação descritiva de um conteúdo: título, artista, álbum, ano, capa. Integração futura.

### Tempo

**Lembrete** (`Reminder`):
Agendamento que determina quando um item volta à atenção do utilizador. Cada item tem no máximo um lembrete. O ecrã principal chama-se «Lembretes».
_Evitar_: alarme, tarefa

**Recorrência** (`RecurrenceRule`):
Regra que determina quando um lembrete se repete: diária, semanal, mensal ou intervalo personalizado. A hora da regra é a hora local de quem a definiu: «às 9h» continua a ser às 9h depois de uma mudança de fuso ou de hora legal. No MVP só há diária e semanal; mensal e intervalo personalizado são P1.
_Evitar_: repetição. Código: `RecurrenceRule`; módulo: `recurrence`.

**Política de avanço** (`AdvancePolicy`):
Escolha, por item, de como a recorrência decide a data da próxima ocorrência: **Calendário fixo** ou **Após conclusão**. No MVP só existe **Calendário fixo**; **Após conclusão** é P2.

**Calendário fixo** (`fixed`):
Política de avanço por omissão. A série segue a regra e a próxima ocorrência existe quer a atual seja concluída ou não. Se uma ocorrência vencer sem ação e a ocorrência regular seguinte chegar, a anterior é substituída e deixa de estar pendente.

**Após conclusão** (`afterCompletion`):
Política de avanço em que a próxima ocorrência conta a partir do momento em que a atual é concluída. Enquanto a ocorrência atual não for concluída, a série não avança. P2, fora do MVP.

**Ocorrência** (`Occurrence`):
Cada vez concreta em que um lembrete dispara. No MVP não é guardada como registo: existe apenas a próxima ocorrência efetiva. O estado apresentado é derivado da data efetiva e da ação do utilizador.
_Evitar_: evento, disparo

**Ocorrência prevista** (`projectedOccurrence`):
Data futura derivada da regra de recorrência e mostrada no calendário. Não é guardada, agendada nem notificada: o agendador só conhece a próxima ocorrência. Uma ocorrência adiada toma o lugar da data regular prevista para esse ciclo.
_Evitar_: ocorrência agendada, evento futuro

**Pendente** (`pending`):
Estado derivado de uma ocorrência cuja data efetiva ainda não passou.

**Atrasada** (`overdue`):
Estado derivado de uma ocorrência cuja data efetiva já passou sem ter sido concluída nem substituída pela ocorrência regular seguinte. Um lembrete pontual permanece atrasado até ser concluído, adiado ou eliminado.

**Adiada** (`postponed`):
Estado derivado de uma ocorrência pendente cuja data efetiva foi deslocada para mais tarde. A regra de recorrência não muda.
_Evitar_: snooze, reagendar

**Concluída** (`occurrenceCompleted`):
Estado de uma ocorrência que o utilizador marcou como vivida, ou de um item pontual que já não tem ocorrências futuras. Num recorrente, a próxima regular continua ativa.

**Concluir** (`complete`):
Marcar a ocorrência atual como vivida. Em **Calendário fixo**, a série segue a regra e a próxima ocorrência regular já está determinada. Num lembrete pontual, o item fica concluído. O MVP não guarda histórico.
_Evitar_: terminar, fechar

**Adiar** (`postpone`):
Mover a ocorrência efetiva para mais tarde. Afeta só essa ocorrência, não a regra de recorrência. Existe no máximo uma ocorrência efetiva: a ocorrência adiada e a ocorrência regular seguinte nunca coexistem; a que chegar primeiro substitui a outra.
_Evitar_: snooze, reagendar

**Ignorar** (`ignore`):
Saltar uma ocorrência sem a concluir e sem eliminar o item. P2, fora do MVP: sem histórico, ignorar não produz um estado persistente distinto de deixar a ocorrência atrasar.

**Perdida** (`missed`):
Ocorrência substituída por uma mais recente sem ação do utilizador. Só é registada quando existir histórico (P2); no MVP a substituição não deixa vestígio.
_Evitar_: ignorada

**Próxima ocorrência** (`nextOccurrence`):
A única data e hora efetiva da ocorrência seguinte. É criada automaticamente e substituída quando a regra avança.

### Dados e entrada

**Partilha Android** (`AndroidShare`):
Mecanismo do sistema pelo qual outra aplicação (por exemplo o Spotify) envia um link para o Riffs.

**Backup** (`Backup`):
Exportação dos dados para um ficheiro JSON que permite recuperá-los.
_Evitar_: sincronização (o Riffs não sincroniza no MVP)

**Importar** (`import`):
Restaurar dados de um **Backup**. No primeiro import (P1) só existe **substituir** tudo, depois de validar o ficheiro; **fundir** fica para P2/P3, quando houver um segundo dispositivo que o justifique.
_Evitar_: sincronização

### Entrega

**Notificação** (`Notification`):
Forma como uma ocorrência chega ao utilizador. A entrega é aproximada: a aplicação pede ao Android para a apresentar por volta da hora efetiva e não garante o minuto.
_Evitar_: alarme

**MVP**:
Primeira versão: as funcionalidades P0 do PRD, com **Concluir** e **Adiar** incluídos. Fora do MVP: recorrência mensal e personalizada, **Após conclusão**, importação, pesquisa e filtros, arquivo, suspensão, histórico, tags, Spotify, Google Drive e sincronização.
_Evitar_: primeira fase, versão inicial

## Relações

Um **Item** tem no máximo um **Lembrete**. Um **Lembrete** tem uma **Recorrência** opcional e uma única **Próxima ocorrência**. Cada **Recorrência** tem uma **Política de avanço**; no MVP, **Calendário fixo**. **Concluir** uma ocorrência não cria uma segunda ocorrência: a próxima já está determinada pela regra. **Adiar** desloca a ocorrência efetiva, não a regra. Uma **Ocorrência prevista** existe apenas para apresentação; nunca se torna a ocorrência efetiva. Um **Backup** contém todos os **Itens**, **Lembretes** e **Recorrências**.

## Ambiguidades assinaladas

- **Recorrência** é o conceito; `RecurrenceRule` é a representação guardada; `recurrence` é o módulo.
- **`nextOccurrence`** é o conceito do domínio; `effectiveLocal` é o valor local persistido; `nextEvent` é a consulta do agendador que devolve o evento futuro mais cedo.
- Na interface, «lembrete» rotula o cartão; o termo do domínio continua a ser o agendamento.
- **`title`** é o campo guardado; a interface rotula-o «Nome».
- «Lembrete» designa o agendamento, não a notificação. A notificação é a forma como uma **Ocorrência** chega ao utilizador.
- «Item» é o conteúdo guardado e «Lembrete» o seu agendamento. O ecrã «Lembretes» lista itens pela data da próxima ocorrência.
- «Concluir» não é «Ignorar»: concluir assume que o conteúdo foi revisitado; ignorar não. No MVP só existe concluir.
- «Atrasada» não é «Perdida»: atrasada é uma ocorrência ainda pendente; perdida é uma ocorrência substituída, e só é registada quando existir histórico.
- «Adiada» não é uma alteração à recorrência: é uma alteração à ocorrência efetiva.
- «Adiada» (`postponed`) é o estado; `isPostponed` é a coluna booleana que o representa. O identificador do estado não é o nome da coluna.
- «Notificada» não é um estado do domínio: é um evento de entrega, não observável com garantia.
- Uma **Ocorrência prevista** não é uma **Ocorrência** para o agendador: é derivada para apresentação, nunca guardada e nunca recebe notificação.
- «Concluída» descreve uma ocorrência; «Item concluído» descreve o item pontual que já não tem ocorrências. O adjetivo não é usado sozinho. `occurrenceCompleted` é o estado da ocorrência; `completed` é o valor de `Item.status`.
