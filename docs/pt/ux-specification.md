# Especificação de UX — Riffs

> [English](../ux-specification.md)

**Experiência do utilizador e interface**

| Campo | Definição |
|---|---|
| Produto | Riffs |
| Plataforma | Android |
| Documento de referência | [PRD](./prd.md) |
| Stack | [ADR 0005](./adr/0005-native-kotlin-stack.md) |
| Termos | [`CONTEXT.pt.md`](../../CONTEXT.pt.md) |

---

## 1. Objetivo do documento

Esta especificação define como o utilizador interage com a aplicação Riffs, desde o momento em que guarda um link de uma música ou álbum até ao momento em que recebe um lembrete e volta a ouvir esse conteúdo.

O documento serve como referência para:
- Criar os wireframes e protótipos no Figma.
- Definir a hierarquia visual e os componentes de interface.
- Implementar os ecrãs e comportamentos em Android.
- Garantir consistência entre navegação, notificações, agendamento e gestão de dados.
- Testar os principais fluxos de utilização.

A composição, as dimensões, as cores e a tipografia vivem no [`design-brief.md`](./design-brief.md).

## 2. Princípios de UX

### 2.1. Capturar primeiro, configurar depois

O principal objetivo é permitir guardar uma música ou um álbum com o mínimo de esforço. O utilizador não deve ser obrigado a preencher muitos campos antes de conseguir guardar um link.

### 2.2. O tempo é o elemento central

A aplicação organiza os conteúdos pela data em que devem regressar à atenção do utilizador. Não é, em primeiro lugar, uma biblioteca musical nem um reprodutor de música.

### 2.3. A próxima ação deve ser evidente

Em cada ecrã, deve ser claro o que o utilizador pode fazer a seguir: abrir um conteúdo, adiar um lembrete, concluir uma ocorrência ou criar um novo lembrete.

### 2.4. A recorrência deve ser previsível

Uma regra recorrente representa um padrão estável. Adiar uma ocorrência não altera esse padrão. A aplicação calcula e apresenta a próxima ocorrência de acordo com as regras definidas.

### 2.5. Os dados pertencem ao utilizador

Os lembretes devem continuar acessíveis sem ligação à Internet. A exportação e importação dos dados devem ser compreensíveis, e as integrações externas devem ser opcionais.

### 2.6. A interface deve ser leve

Evitar dashboards complexos, gráficos decorativos, funcionalidades sociais e elementos que desviem a atenção da lista de lembretes.

---

## 3. Modelo mental do utilizador

A aplicação deve apresentar três conceitos distintos:

**Lembrete:** o agendamento que determina quando um item volta à atenção do utilizador. Na interface, o cartão chama-se «lembrete» e mostra o item e a data efetiva.

**Ocorrência:** uma instância concreta desse lembrete, associada a uma data. Um lembrete recorrente pode originar várias ao longo do tempo; o MVP guarda apenas a próxima.

**Conteúdo:** o recurso externo identificado pelo link guardado. O item guarda o link e os dados do utilizador.

Exemplo:

- Lembrete: «Voltar a ouvir — Discovery, Daft Punk».
- Recorrência: todas as semanas.
- Ocorrência efetiva: 20 de novembro, adiada de 15 de novembro.
- Próxima ocorrência regular: 22 de novembro, calculada pela regra semanal.

O adiamento não desloca permanentemente o calendário. A aplicação guarda a data efetiva e a marca de adiada; a data regular é derivada da regra.

---

## 4. Arquitetura de informação

A navegação principal deve ser simples e centrada nos lembretes.

### 4.1. Navegação principal

A barra de navegação inferior tem três destinos. O calendário entra em P1 como segundo destino; o MVP entrega Lembretes e Definições.

1. **Lembretes** — vista cronológica principal, incluindo os lembretes em atraso, os próximos e os concluídos (MVP).
2. **Calendário** — vista mensal dos lembretes ativos, com os lembretes do dia selecionado e a secção de atrasados (P1).
3. **Definições** — preferências, notificações, exportação e informações da aplicação (MVP); importação (P1).

A pesquisa não é um destino: é uma ação no cabeçalho de Lembretes e abre o ecrã de pesquisa (SCR-009, P1).

A ação de adicionar está sempre disponível no cabeçalho de Lembretes.

Não é necessária uma secção de biblioteca musical no MVP. A informação musical aparece dentro dos cartões dos lembretes.

### 4.2. Hierarquia de navegação

```text
Lembretes
├── Criar lembrete
│   ├── Introduzir link
│   ├── Definir data
│   ├── Definir recorrência
│   └── Guardar
├── Pesquisa (P1)
│   ├── Filtros
│   └── Detalhe do lembrete
├── Detalhe do lembrete
│   ├── Abrir conteúdo
│   ├── Adiar ocorrência
│   ├── Concluir ocorrência
│   ├── Editar lembrete
│   └── Eliminar lembrete
├── Calendário (P1)
│   ├── Navegação do mês
│   ├── Lista do dia
│   ├── Secção de atrasados
│   └── Detalhe do lembrete
└── Definições
    ├── Notificações
    ├── Dados e backup
    └── Sobre (SCR-017)
```

O SCR-015 (recuperação de dados) é um estado de arranque bloqueante, não faz parte da hierarquia de navegação.

---

## 5. Ecrãs e especificações funcionais

Os textos entre «» são ilustrativos. A string exata e a chave vivem em [`ui-copy.md`](./ui-copy.md); quando divergirem, `ui-copy.md` vence.

### SCR-001 — Lembretes: vista cronológica

**Objetivo:** permitir ao utilizador perceber rapidamente o que deve revisitar, o que está atrasado e o que está previsto para breve.

**Elementos de interface:**

1. Cabeçalho com o título «Lembretes».
2. Acesso à pesquisa (P1; na navegação «Todos»).
3. Filtros rápidos (P1): «Todos», «Em atraso», «Hoje» e «Próximos».
4. Lista de lembretes organizada por grupos temporais.
5. Botão de criação de lembrete: o FAB estendido (`create`), acima da navegação inferior.
6. Navegação inferior.

**Agrupamento cronológico sugerido:**
- Em atraso.
- Hoje.
- Amanhã.
- Próximos 7 dias.
- Mais tarde.
- Concluídos, no fim da lista, com ações de abrir e eliminar.

Os grupos sem conteúdo podem ser omitidos. Cada cartão tem no máximo 3 linhas de texto e não tem altura fixa; cresce com a escala de texto, para a lista continuar fácil de percorrer.

**Conteúdo de cada cartão:**
- Capa do álbum (P3, quando disponível).
- Título, quando existir; caso contrário, o URL.
- Tipo de conteúdo, quando indicado, na linha abaixo do título, que passa a ocupar uma só linha.
- Artista (P3, quando conhecido).
- Data ou indicação temporal do lembrete.
- Indicador discreto de recorrência, quando aplicável.
- Acesso ao detalhe.

A data deve ser visualmente clara. O título, ou o URL quando não houver título, é o elemento textual mais destacado.

**O que volta a seguir:** o único cartão preenchido é o próximo lembrete a voltar, o primeiro que não está em atraso, e acrescenta o tempo relativo à linha da data (por exemplo «Hoje, às 14:00 · daqui a 3 h 30»). O grupo de atrasados é uma linha calada com a contagem e o título do primeiro lembrete em atraso; ao tocar, expande os cartões, e só abre sozinha quando não há mais nada pendente. Um cartão em atraso nunca é preenchido.

**Interações:**
- Tocar num cartão: abre o detalhe do lembrete.
- Tocar no FAB: inicia a criação. Recolhe para o ícone enquanto a lista desliza e sobe acima da snackbar.
- Deslizar um cartão para a direita: conclui a ocorrência; para a esquerda: adia-a para amanhã. Ambos mostram Anular. É um atalho opcional (ver abaixo).
- Tocar num filtro: altera os itens apresentados.
- Abrir a pesquisa: permite encontrar um lembrete pelo título, artista, link ou tag, se esta existir.

As ações de adiar, concluir e eliminar não devem depender de gestos: estão sempre disponíveis no detalhe. Deslizar um cartão é um atalho opcional para concluir (direita) e adiar para amanhã (esquerda), e o TalkBack expõe as mesmas duas ações como ações personalizadas do cartão. Eliminar não tem gesto. Um item concluído não se desliza; só estão disponíveis abrir e eliminar.

**Estado vazio:**

Título: «Ainda não tens lembretes»

Texto: «Guarda uma música ou um álbum para voltares a ouvi-lo mais tarde.»

Sem dados, este é também o primeiro arranque (SCR-014): o ecrã acrescenta `welcome_title` e a ação principal é `save_first`.

**Estado sem resultados de filtro:**

Texto: «Não existem lembretes nesta categoria.»

Ação secundária: «Ver todos»

**Critérios de aceitação:**
- Os lembretes estão ordenados de acordo com a data efetiva da ocorrência.
- Os itens em atraso são facilmente identificáveis.
- Uma ocorrência adiada aparece na sua nova data efetiva.
- A lista atualiza-se depois de criar, editar, adiar ou concluir um lembrete.
- A interface distingue claramente um lembrete pontual de um recorrente.
- Uma secção de concluídos vazia mostra `completed_empty`.

### SCR-002 — Criar lembrete

**Objetivo:** guardar um conteúdo e definir quando deve voltar a aparecer.

O fluxo deve funcionar tanto quando o utilizador começa dentro da aplicação como quando partilha um link de outra aplicação.

**Campos e controlos:**

**A. Conteúdo**
- Campo «Link».
- Ação «Colar», quando existir texto na área de transferência e for apropriado.
- Campo opcional «Nome»; sem ele a lista mostra o URL.
- Campo opcional «Artista»: P3, metadados.
- Pré-visualização da capa: P3, metadados.

**B. Agendamento**
- Campo «Primeiro lembrete».
- Seletor de data.
- Seletor de hora, caso a hora seja configurável.
- Opção «Repetir».
- «Tipo» opcional: música, álbum, playlist ou outro. No máximo um; tocar de novo no selecionado deixa-o por indicar.

Data e hora podem usar rótulos separados (`field_date`, `field_time`) ou o rótulo combinado `field_first_reminder`. O «Nome» segue o link; o «Tipo» e as «Notas» ficam depois de «Repetir», para os campos opcionais não empurrarem o agendamento para fora do ecrã. Os rótulos são `field_name`, `field_type` e `field_notes`.

**C. Ação final**
- Botão principal «Guardar lembrete», na barra de ações fixa na base do formulário (CMP-014), por isso visível sem deslizar.
- Ação secundária para cancelar ou voltar atrás.

**Comportamento esperado:**
- O link é obrigatório. Nome, tipo e notas são opcionais e nunca impedem guardar; o nome e as notas são guardados sem espaços à volta. O nome aceita até 200 caracteres e as notas até 10 000; o que for escrito ou colado além disso fica de fora, e o texto que já lá está mantém-se.
- A aplicação valida o formato do link e informa o utilizador quando este não é válido.
- A ausência de metadados não impede a criação, desde que exista um link válido.
- A recorrência é opcional.
- Os valores introduzidos devem ser preservados se ocorrer um erro de validação.
- O botão de guardar mostra um estado de processamento enquanto a gravação decorre.
- Quando a validação falha, o formulário desliza até ao primeiro campo inválido e a barra de ações mostra um resumo de uma linha desse erro.

**Data inicial:**

A hora predefinida vem de `defaultReminderTime`. A data é hoje se essa hora ainda não passou; caso contrário, é amanhã. Não é imposta uma recorrência.

A aplicação impede a escolha de uma data passada e mostra a mensagem `past_date`. A data de hoje só é aceite se a hora ainda não passou.

**Validação do link:**

Se o utilizador introduzir um link inválido, apresentar:

«Este link não parece ser válido. Verifica o endereço e tenta novamente.»

Não apagar o texto introduzido. O campo Link aceita no máximo 64 KiB; acima disso mostra `invalid_url` e não guarda. Se o link estiver vazio, mostrar `link_required`; se faltar a data, mostrar `date_required`; uma hora inválida mostra `time_invalid`. Os seletores de data e hora confirmam com `ok`.

**Domínio fora dos serviços suportados:**

Se o host não constar da lista de serviços suportados, mostrar uma confirmação que apresenta o link, incluindo o host. Só guardar depois de uma confirmação explícita; cancelar mantém o formulário e não guarda nada. A confirmação é pedida em cada link e não é memorizada.

**Caminho de navegação:**

Se o caminho for uma página inicial, feed, pesquisa ou resultados, mostrar um aviso não bloqueante e permitir guardar.

**Link repetido:**

Se o link já existir, apresentar um aviso não bloqueante:

«Este conteúdo já está guardado.»

A interface deve permitir abrir o lembrete existente (botão contornado) ou continuar (botão de texto), caso o utilizador queira guardar uma configuração diferente para o mesmo conteúdo. O Guardar fixo continua a ser o único botão preenchido.

A comparação é conservadora: ignora espaços à volta e a caixa no esquema e no domínio; preserva o caminho, os parâmetros e o fragmento.

**Critérios de aceitação:**
- É possível criar um lembrete com apenas um link válido e uma data.
- É possível guardar sem metadados automáticos.
- Os erros não fazem perder os dados preenchidos.
- Guardar abre o detalhe do novo lembrete.
- Cancelar não cria um lembrete incompleto.
- Um host desconhecido só é guardado depois de confirmação explícita, e a confirmação volta a ser pedida no link seguinte.
- Um caminho de navegação avisa e pode continuar a ser guardado.

### SCR-003 — Receber um link através da partilha Android

**Objetivo:** permitir guardar conteúdos a partir de aplicações como Spotify, YouTube ou um navegador, sem copiar e colar manualmente.

**Fluxo:**
1. O utilizador abre o menu de partilha da aplicação de origem.
2. Seleciona Riffs.
3. A aplicação abre o formulário de criação.
4. O campo «Link» é preenchido com o URL recebido.
5. O utilizador confirma ou ajusta os dados e o agendamento.
6. Guarda o lembrete.
7. A aplicação abre o detalhe do novo lembrete.

**Comportamento:**
- O link partilhado deve ser preservado. Quando a aplicação de origem estiver disponível, mostrar `shared_from`; caso contrário, mostrar `shared_from_unknown`.
- O texto partilhado segue a precedência do FR-CAP-003: `EXTRA_TEXT`, depois o `EXTRA_HTML_TEXT` descodificado; retira-se o primeiro URL `http(s)` e remove-se a pontuação final.
- O host é verificado contra os serviços suportados. Um host fora da lista mostra uma confirmação que nomeia o host; só uma confirmação explícita guarda, e cancelar mantém o formulário com os dados já introduzidos.
- Um texto partilhado acima de 64 KiB é rejeitado com `share_too_large`; o formulário não é preenchido. Abre apenas um diálogo (`share_too_large_title`, `share_too_large`), e `ok` regressa à aplicação de origem.
- Um caminho de navegação mostra um aviso não bloqueante e permite guardar.
- O utilizador deve conseguir cancelar sem criar um registo.
- Se o texto partilhado contiver um URL, ele é extraído; se não contiver, o texto recebido preenche o campo Link e `invalid_url` é mostrado, para o utilizador o corrigir sem perder o texto.
- O fluxo de partilha não deve exigir autenticação Spotify no MVP.
- A aplicação deve aceitar conteúdo partilhado mesmo que os metadados não possam ser obtidos.

**Critérios de aceitação:**
- Riffs aparece como destino de partilha para os tipos de conteúdo suportados.
- O formulário recebe o link corretamente.
- A aplicação não cria duplicados silenciosamente.
- O utilizador pode terminar o fluxo sem perder o link recebido.
- Um link fora dos serviços suportados só é guardado depois de confirmação.
- Um caminho de navegação avisa e pode continuar a ser guardado.

### SCR-004 — Configurar a recorrência

**Objetivo:** permitir que o utilizador defina quando o conteúdo deve voltar a aparecer.

A recorrência deve estar dentro do formulário de criação e do formulário de edição.

**Opções do MVP:**
- Não repetir.
- Todos os dias.
- Todas as semanas.

Recorrência mensal e intervalo personalizado são P1 e não aparecem no MVP. A opção «Personalizada» só entra quando essa fase for aberta.

**Apresentação:**

Quando não há repetição, mostrar `recurrence_none_summary`. O resumo da regra deve ser escrito em linguagem natural, por exemplo:

«Repetir todas as semanas.»

**Regra fundamental:**

A próxima ocorrência é calculada automaticamente a partir da regra, sem o utilizador ter de criar um novo lembrete. Existe no máximo uma ocorrência efetiva por item.

Em **Calendário fixo**, concluir uma ocorrência não cria uma segunda: a próxima já está determinada pela regra. Num lembrete pontual, concluir termina o ciclo do item.

**Tratamento de datas:**
- A recorrência é hora de parede local: «às 9h» continua às 9h depois de mudar de fuso.
- Na primavera, uma hora inexistente passa para a primeira hora válida seguinte; no outono, uma hora ambígua usa a primeira ocorrência.
- A recorrência mensal (P1) preserva o dia-âncora: 31 → último dia do mês curto → 31.
- Uma ocorrência concluída não reaparece como pendente.
- A regra de recorrência mantém-se separada de qualquer adiamento temporário.

**Critérios de aceitação:**
- O resumo da regra corresponde aos valores selecionados.
- O utilizador consegue distinguir «Não repetir» de uma regra recorrente.
- A próxima ocorrência é calculada automaticamente.
- O adiamento não altera o padrão regular.
- Mudar de fuso não desloca a hora local.
- Os casos-limite de calendário são testados.

### SCR-005 — Detalhe do lembrete

**Objetivo:** apresentar toda a informação relevante sobre um lembrete e disponibilizar as suas ações principais.

**Elementos:**
- Capa do conteúdo, se disponível (P3).
- Título; caso contrário, o URL.
- Tipo de conteúdo e notas, quando indicados, com os rótulos `field_type` e `field_notes`.
- Artista ou informação adicional, quando conhecida (P3).
- Link original.
- Data em que o item foi guardado.
- Próxima data efetiva do lembrete.
- Regra de recorrência, se existir.
- Estado da ocorrência atual.
- Ações principais.

Os rótulos das secções usam `label_next_occurrence`, `label_recurrence`, `label_state` e `label_original_link`; um item concluído mostra `item_completed`.

**Ações principais:**
1. «Concluir» (preenchido) e «Adiar» (contornado), na barra de ações fixa na base do detalhe (CMP-014); um item concluído não tem barra.
2. «Abrir conteúdo», como a linha do link da lista de factos, com um ícone de abrir.
3. «Editar».
4. «Eliminar», dentro de um menu secundário ou de uma área menos proeminente.
5. «Tentar novamente» o agendamento, quando a última tentativa falhou.

Num item concluído, só ficam «Abrir conteúdo» e «Eliminar». Para revisitar o conteúdo, criar um novo item; uma ação dedicada «Rever» é P1.

**Abrir conteúdo:**
- Tenta abrir o URL na aplicação correspondente ou através do Android.
- Se não houver uma aplicação compatível, o sistema pode abrir o link num navegador.
- Se não for possível abrir o conteúdo, apresentar uma mensagem útil e manter o lembrete intacto.
- Se não houver ligação à Internet, apresentar `open_content_offline`.

**Falha de agendamento:**
- Quando a última tentativa de agendamento falhou, o detalhe mostra `schedule_error` e uma ação «Tentar novamente».
- Uma nova tentativa com sucesso mostra `reschedule_success` e limpa a falha.

**Concluir:**
- Marca a ocorrência atual como vivida e guarda a data da última conclusão.
- Num lembrete recorrente em calendário fixo, a próxima ocorrência regular já está determinada; concluir não cria uma segunda.
- Num lembrete pontual, o item fica concluído e não gera ocorrências futuras.
- A interface confirma a ação de forma discreta.

**Critérios de aceitação:**
- Título, data efetiva, estado e ações principais estão no ecrã de detalhe.
- As ações destrutivas não são confundidas com a ação principal.
- Concluir uma ocorrência não guarda histórico (fora do MVP).
- Concluir duas vezes não cria duas ocorrências futuras.
- O detalhe é atualizado depois de qualquer alteração.

### SCR-006 — Adiar ocorrência

**Objetivo:** permitir que o utilizador escolha outra data para uma ocorrência sem alterar a regra permanente do lembrete. Título do ecrã: `postpone_title`.

**Fluxo:**
1. Tocar em «Adiar».
2. Tocar numa opção rápida: aplica-se logo. Anular depois de uma opção rápida fica para depois, quando a aplicação tiver uma snackbar. Para uma data personalizada, tocar em «Escolher data», escolher a data e a hora e confirmar; o Confirmar só aparece depois de escolhida uma data.
3. A ocorrência passa para a nova data efetiva.

**Opções rápidas propostas:**
- Mais tarde hoje: daqui a três horas, arredondado para a hora cheia seguinte; só é oferecido enquanto cair no mesmo dia.
- Amanhã, à hora predefinida do lembrete.
- Daqui a 7 dias, à hora predefinida do lembrete.
- Escolher data.

As opções rápidas são adaptadas à data e hora atuais; uma data escolhida no passado é rejeitada com a mensagem `past_date`.

**Regra de negócio:**

O adiamento afeta apenas a ocorrência efetiva. Não altera o intervalo, a data-base nem o padrão futuro da recorrência. Mostrar `postpone_keeps` para explicar que só esta ocorrência se desloca.

A aplicação mantém:
- A data efetiva após o adiamento.
- A marca de que a ocorrência foi adiada.
- A regra de recorrência, inalterada.

A data regular é derivada da regra; não é guardada uma segunda data. Não há histórico nem momento do adiamento no MVP.

**Exemplo:**

Um lembrete repete-se todas as semanas, com uma ocorrência planeada para 15 de novembro. O utilizador adia-a para 20 de novembro.

O resultado é:
- Ocorrência efetiva: 20 de novembro.
- Regra de recorrência: continua a ser semanal.
- Próxima ocorrência regular: 22 de novembro, calculada a partir do calendário original, não do adiamento.

Se a ocorrência regular seguinte chegar antes de a adiada ser concluída, a regular substitui a adiada. O utilizador vê uma única ocorrência, não duas.

**Critérios de aceitação:**
- O utilizador consegue adiar para uma data personalizada.
- A ocorrência surge na lista cronológica na nova data.
- A regra de recorrência mantém-se intacta.
- A ocorrência original não aparece simultaneamente como pendente na data anterior.
- Se a regular seguinte chegar primeiro, só ela fica pendente.
- O adiamento fica persistido após fechar ou reiniciar a aplicação.

### SCR-007 — Editar lembrete

**Objetivo:** permitir alterar o conteúdo e a configuração sem perder o controlo das ocorrências existentes. Título do ecrã: `edit_title`.

**Campos editáveis:**
- Link.
- Nome.
- Tipo.
- Notas.
- Artista, quando aplicável.
- Data efetiva.
- Hora.
- Recorrência.

**Tratamento das alterações:**

Ao editar um lembrete recorrente, a aplicação deve deixar claro que a alteração da regra afeta as próximas ocorrências. O MVP não guarda ocorrências passadas; guarda apenas a data da última conclusão.

Se houver uma ocorrência atualmente adiada, a interface deve evitar alterar a sua data sem o utilizador perceber o efeito. Quando a repetição mudar, mostrar `edit_rule_notice`; ao editar uma ocorrência adiada, mostrar `edit_postponed_notice`.

Se o link editado for equivalente a outro link guardado, mostrar o mesmo aviso de duplicado não bloqueante da criação e permitir guardar. O campo Link mantém o limite de 64 KiB e mostra `invalid_url` acima dele.

**Confirmação:**

Botão principal: «Guardar alterações».

Após guardar, regressar ao detalhe atualizado.

**Critérios de aceitação:**
- É possível alterar o link, a data, a hora e a recorrência; também o nome, o tipo e as notas.
- As alterações persistem depois de sair do ecrã.
- Alterações de recorrência são refletidas nas ocorrências futuras de forma consistente.
- Editar para um URL equivalente mostra o aviso de duplicado e permite guardar.
- Um link acima de 64 KiB mostra `invalid_url` e não é guardado.

### SCR-008 — Eliminar lembrete

**Objetivo:** evitar a eliminação acidental de dados.

Ao selecionar «Eliminar», apresentar uma confirmação.

**Texto sugerido:**

Título: «Eliminar lembrete?»

Descrição: «Este lembrete e a ocorrência efetiva serão removidos. Esta ação não pode ser desfeita.»

Ações:
- «Manter lembrete» (`delete_keep`): o botão preenchido, com o primeiro foco.
- «Eliminar»: um botão contornado, nunca o preenchido.

O MVP não guarda histórico de ocorrências. Eliminar um lembrete remove o item e a ocorrência efetiva.

A aplicação não deve eliminar ficheiros exportados nem dados guardados fora da aplicação.

### SCR-009 — Pesquisa e filtros

**Objetivo:** localizar rapidamente qualquer lembrete ativo, mesmo que esteja agendado para uma data distante.

**Elementos:**
- Campo de pesquisa.
- Lista de lembretes.
- Filtros por estado.
- Ordenação por data.
- Acesso ao detalhe.

**Pesquisa:**
- Título.
- Artista.
- Link.
- Tags, se forem implementadas.

**Filtros propostos:**
- Todos.
- Ativos.
- Em atraso.
- Concluídos (P1).

A pesquisa deve funcionar localmente e sem ligação à Internet.

**Estado sem resultados:**

«Não encontrámos lembretes que correspondam à pesquisa.»

Ação: «Limpar pesquisa».

### SCR-010 — Notificações

**Objetivo:** avisar o utilizador quando uma ocorrência está prevista.

A notificação deve conter:
- Título ou, se não existir, o URL truncado.
- Informação temporal relevante.
- Ação para abrir o conteúdo ou o lembrete.
- Acesso às ações rápidas, se forem suportadas de forma fiável.

**Ações possíveis:**
- «Abrir».
- «Adiar», P1, se a implementação suportar uma ação direta segura.
- «Concluir», P1, se os testes confirmarem que não cria ambiguidades.

**Comportamento:**
- A entrega é aproximada; a notificação pode chegar depois da hora efetiva e não promete o minuto. Se o dispositivo estiver desligado ou a entrega for atrasada, o MVP não envia notificação de recuperação; a ocorrência aparece como atrasada na abertura seguinte. Um único resumo de recuperação é P1.
- Uma falha de agendamento não produz notificação; o detalhe mostra `schedule_error` e a ação «Tentar novamente» (SCR-005).
- Quando o utilizador cria o primeiro lembrete, a aplicação mostra o racional e só depois pede `POST_NOTIFICATIONS`. O canal é `reminders`, com importância predefinida e privado no ecrã bloqueado. O ecrã do racional usa `notification_rationale_title`, `notification_rationale`, `continue` e `not_now`; as definições mostram `notification_status_on`, `notification_status_off` ou `notification_status_unset`, e `notification_lock_note` junto de `notification_public`.
- No ecrã bloqueado, a versão pública mostra `notification_public` sem o título.
- Tocar na notificação abre o detalhe do lembrete.
- Uma notificação referente a uma ocorrência já concluída ou eliminada não deve executar uma ação obsoleta.
- As notificações devem respeitar as preferências do utilizador e as permissões do Android.
- Se a permissão estiver desativada, a aplicação deve explicar como a ativar nas definições do sistema.
- O agendamento deve ser reconstruído quando necessário, incluindo após reinício do dispositivo e mudanças de hora ou fuso, dentro dos limites e regras da plataforma Android.

**Estado sem permissão:**

«As notificações estão desativadas. Podes ativá-las nas definições do dispositivo para receberes os teus lembretes.»

Ação: «Abrir definições».

A interface não deve afirmar que um lembrete foi entregue apenas porque foi agendado.

### SCR-011 — Definições

**Objetivo:** reunir preferências e operações administrativas num único local.

Os valores de tema usam `theme_system`, `theme_light` e `theme_dark`; os valores de formato de data usam `date_format_system` e `date_format_dmy`.

**Secções propostas:**

**Notificações**
- Consultar o estado das permissões do Android e abrir as definições do sistema quando necessário. Mostrar `notification_status_on`, `notification_status_off` ou `notification_status_unset`.
- Definir a hora predefinida dos lembretes, se aplicável.

**Dados e backup**
- Exportar dados.
- Importar dados.
- Informação sobre a localização e privacidade dos dados. A última exportação mostra `last_backup`; sem backup, mostrar `backup_empty`. O texto sobre dados locais usa `data_local`.

**Integrações**
- Estado da integração Spotify, quando existir.
- Estado da integração Google Drive, quando existir.
- Uma integração opcional não ligada mostra `integration_off`.

**Aplicação**
- Versão.
- Informação sobre o produto e sobre os dados locais.

As integrações Spotify e Google Drive devem ser apresentadas como funcionalidades opcionais, não como requisitos para o funcionamento básico.

**Na versão atual:** o estado das notificações, com `open_settings`; depois, `data_local`, `last_backup`/`backup_empty`, exportar, importar, a versão e o Sobre. O estado é `notification_status_unset` enquanto as notificações estão desativadas e o pedido do sistema nunca foi mostrado; antes do Android 13 não há pedido, pelo que desativadas é `notification_status_off`. A hora predefinida, o tema e o formato de data ainda não existem; não há integrações para mostrar.

### SCR-012 — Exportar dados

**Objetivo:** permitir ao utilizador criar um backup que possa guardar num serviço à sua escolha.

**Fluxo:**
1. Selecionar «Exportar dados».
2. A aplicação prepara o ficheiro.
3. O Android apresenta a interface de gravação ou partilha apropriada.
4. O utilizador escolhe o destino.
5. A aplicação confirma `export_success` apenas quando o ficheiro foi escrito; se o resultado não for conhecido, não afirma sucesso.
6. Se uma escrita direta falhada não conseguir eliminar o ficheiro parcial no destino, mostra `export_partial_warning`.

O estado vazio usa `export_no_data`; durante a preparação, mostrar `export_preparing`; a nota de destino local usa `export_local_only`; o sucesso usa `export_success`.

**Formato proposto para o MVP:** JSON versionado, com codificação UTF-8. O nome sugerido do ficheiro é `riffs-AAAA-MM-DD-HHmm.json`, com a hora local do dispositivo, e a exportação declara `application/json`.

O ficheiro deve incluir os itens, as regras de recorrência, a próxima data efetiva, a marca de adiada, a data da última conclusão e as definições relevantes que possam ser exportadas com segurança.

**Texto informativo:**

«O ficheiro exportado contém os teus dados e não está encriptado. Guarda-o num local seguro.»

A interface deve distinguir exportação local de sincronização na nuvem. Exportar um ficheiro não significa que os dados estejam automaticamente sincronizados.

### SCR-013 — Importar dados

**Objetivo:** recuperar dados de um backup anterior.

**Fluxo:**
1. Selecionar «Importar dados».
2. Escolher um ficheiro através do seletor do Android, que aceita `application/json` e `text/plain`; o conteúdo é validado independentemente do tipo MIME declarado.
3. A aplicação valida o formato e a versão.
4. Apresenta um resumo do conteúdo que será substituído.
5. O utilizador confirma.
6. A aplicação importa os dados e apresenta o resultado.

**A importação não substitui dados existentes sem confirmação.**

A primeira importação (P1) tem uma única política: **substituir**. O utilizador vê um resumo do que será substituído, incluindo as preferências, confirma, e a operação é atómica. Não existe opção de fundir nesta versão.

Se o ficheiro for inválido ou incompatível, a aplicação preserva a base de dados atual e explica o problema.

### SCR-014 — Primeiro arranque

**Objetivo:** explicar a utilidade da aplicação sem criar uma barreira inicial.

**Ecrãs propostos:**

1. **Boas-vindas:** explicar que a aplicação permite guardar música e receber lembretes para a revisitar.
2. **Ação principal:** «Guardar a primeira música».
3. **Notificações:** explicar o seu propósito antes de pedir a permissão, quando o primeiro lembrete for criado.

Não exigir uma conta, uma ligação Spotify ou uma configuração de backup para começar.

O utilizador deve conseguir criar o primeiro lembrete sem completar um tutorial obrigatório.

As boas-vindas são o que a lista de lembretes mostra enquanto não há dados: depois de instalar, depois de apagar os dados locais (SCR-015) e depois de eliminar o último lembrete. Não se guarda nada para distinguir estes casos. Mostra `welcome_title`, `empty_title`, `empty_body` (o mesmo texto de `welcome_body`) e `save_first`, com a navegação inferior, para que as Definições e a importação fiquem ao alcance.

### SCR-015 — Recuperação de dados

**Objetivo:** permitir ao utilizador recuperar quando a base de dados local não abre, sem perder dados em silêncio.

**Fluxo:**
1. O arranque falha ao abrir ou migrar a base de dados, ou uma consulta devolve `SQLITE_CORRUPT`/`SQLITE_NOTADB`.
2. Durante a abertura, mostrar `opening_data`. Se a falha for temporária (FR-BKP-007), o ecrã mostra `db_recover_title` e `db_unavailable_body` só com «Tentar novamente», e o fluxo termina aí; voltar à aplicação também tenta de novo. Caso contrário, o ecrã de recuperação explica que o ficheiro de dados local está danificado.
3. «Tentar novamente» reabre o mesmo ficheiro.
4. «Apagar dados locais» pede uma segunda confirmação explícita; remove a base de dados e as preferências.
5. Depois de apagar, a aplicação volta ao primeiro arranque e o utilizador pode importar um backup exportado (P1).
6. Uma migração destrutiva pendente é detetada antes de o ficheiro ser aberto: mostrar `db_migrate_title` e `db_migrate_body`. «Exportar backup» (`db_migrate_export`) abre o seletor do sistema e exporta o backup JSON do esquema antigo; quando termina com sucesso, «Atualizar dados» (`db_migrate_confirm`) pede uma segunda confirmação antes de a migração correr. «Manter dados» (`db_delete_keep`) fecha a confirmação e mantém o esquema antigo.

**Comportamento:**
- O ficheiro corrompido é mantido até o utilizador confirmar a eliminação.
- Uma migração destrutiva só corre depois de uma exportação de backup bem-sucedida e de uma confirmação explícita. Uma exportação falhada ou cancelada mantém o esquema antigo e mostra `export_error` ou `export_cancelled`; o backup é restaurado com a importação JSON.
- Uma falha temporária nunca diz que o ficheiro está danificado nem oferece apagar. Se a falha passar a temporária com a confirmação aberta, confirmar não remove nada.
- Cancelar a confirmação volta ao ecrã de recuperação.
- A aplicação nunca mostra uma lista vazia nem declara sucesso enquanto a base de dados não é legível. Um erro de consulta normal é mostrado como erro de operação, não como corrupção.
- Restaurar um backup é o caminho de recuperação P1; a reparação no local está fora do âmbito.

**Critérios de aceitação:**
- Tentar novamente não apaga nada.
- Uma falha temporária ao abrir mostra apenas tentar novamente.
- Apagar exige confirmação explícita e diz que a ação não pode ser desfeita.
- Cancelar mantém o ficheiro e o ecrã.
- Nenhuma mensagem de sucesso aparece depois de falhar a abertura ou a eliminação.
- A atualização corre só depois de a exportação do backup ser bem-sucedida e o utilizador confirmar.
- Manter o esquema antigo cancela a confirmação e não corre nenhuma migração.

### SCR-016 — Calendário: mês e dia (P1)

**Objetivo:** mostrar quantos lembretes caem em cada dia de um mês e o que volta nos meses seguintes, sem transformar a aplicação numa aplicação de calendário.

**Elementos da interface:**

1. Cabeçalho com o mês e o ano.
2. Controlos de mês anterior e seguinte, e «Hoje» quando o mês no ecrã não é o atual.
3. Secção de atrasados acima da grelha, com as mesmas ocorrências do ecrã Lembretes.
4. Grelha mensal, semanas a começar na segunda-feira, uma célula por dia.
5. Cada célula mostra o número do dia e o número de lembretes ativos; o fundo da célula segue o nível de densidade.
6. Uma marca oca nos dias com uma ocorrência prevista.
7. Uma linha sob o título do mês a resumir as recorrências diárias, quando existem.
8. Uma linha condicional sob a grelha a explicar a marca oca, quando o mês tem projeções.
9. A lista do dia selecionado abaixo da grelha.
10. A ação de adicionar no cabeçalho.

**Comportamento:**

- Só os lembretes ativos são contados, pela data efetiva. Os itens concluídos não aparecem.
- A ocorrência efetiva é a única data acionável. Uma recorrência semanal mostra também as datas regulares futuras como ocorrências previstas: derivadas da regra, nunca guardadas, agendadas nem notificadas.
- Uma ocorrência prevista não é contada e nunca é acionável; abrir um dia lista apenas as ocorrências efetivas desse dia.
- Uma recorrência diária é resumida como «Todos os dias · N» sob o título do mês e não é projetada em todos os dias.
- O controlo de mês anterior para no mês atual; os meses passados não são navegáveis. O horizonte é o mês atual e os onze seguintes.
- O mês sem lembretes ativos mostra a grelha com células vazias e o estado vazio do painel do dia.
- Selecionar um dia lista os lembretes ativos desse dia; abrir um abre o detalhe.
- Um dia futuro vazio oferece «Guardar lembrete para este dia», que abre o formulário de criação com a data preenchida e a mesma validação da criação. Um dia passado não oferece criação.
- A grelha nunca apresenta uma data prevista como agendada ou notificada.

**Estado vazio:**

Dia sem lembretes: «Sem lembretes neste dia.» e, num dia futuro, a ação de criação.

**Acessibilidade:**

- Cada dia é um botão cujo nome acessível é o dia da semana, a data, «hoje» quando é hoje, o número de lembretes e, quando existem, o número de ocorrências previstas.
- O título do mês é anunciado uma vez; a grelha é um grupo rotulado pelo mês.
- O número é escrito na célula, por isso a densidade nunca depende só da cor.

**Critérios de aceite:**

- A contagem corresponde aos lembretes ativos pela data efetiva.
- Uma ocorrência adiada aparece na nova data e não na regular.
- As projeções semanais seguem a regra, são visualmente distintas e não são contadas.
- «Hoje» regressa ao mês atual e seleciona hoje.
- O controlo de mês anterior para no mês atual.
- O TalkBack lê a frase completa de cada dia.
- Criar a partir de um dia abre o formulário com essa data e a mesma validação da criação.
- Nenhuma data prevista é apresentada como agendada ou notificada.

### SCR-017 — Sobre

**Objetivo:** dizer o que a aplicação faz, o que não faz e onde ficam os dados, sem acrescentar um passo de configuração.

**Elementos:**

1. Título «Sobre o Riffs».
2. A versão da aplicação, lida da aplicação instalada.
3. Três parágrafos curtos: o que o Riffs guarda, que funciona sem Internet e sem conta, e que não reproduz música nem é uma rede social.

**Comportamento:**

- O ecrã é alcançado a partir das Definições, na secção Aplicação.
- Não tem ações além da navegação de volta; não pede permissões nem abre links externos.

**Critérios de aceite:**

- A versão corresponde à aplicação instalada.
- O texto corresponde ao `ui-copy.md` e não promete reprodução, sincronização nem conta.
- O ecrã funciona sem ligação à Internet.

---

## 6. Fluxos de utilização prioritários

### Fluxo A — Guardar a partir do Spotify

1. O utilizador abre um álbum no Spotify.
2. Seleciona «Partilhar».
3. Escolhe Riffs.
4. Confirma o link e o nome.
5. Define a data e a recorrência, se desejar.
6. Guarda.
7. O lembrete aparece na lista cronológica.

**Resultado esperado:** guardar um álbum sem ter de introduzir manualmente o URL.

### Fluxo B — Receber e adiar um lembrete

1. O Android apresenta a notificação.
2. O utilizador abre o lembrete.
3. Seleciona «Adiar».
4. Escolhe «Amanhã».
5. Confirma.
6. A ocorrência passa para amanhã.
7. A regra de recorrência mantém-se inalterada.

**Resultado esperado:** o utilizador controla a ocorrência atual sem ter de reconfigurar o lembrete.

### Fluxo C — Concluir um lembrete recorrente

1. O utilizador abre a ocorrência.
2. Seleciona «Concluir».
3. A aplicação regista a conclusão.
4. A próxima ocorrência regular é calculada automaticamente; concluir não cria uma segunda ocorrência.
5. A lista apresenta a próxima data prevista.

**Resultado esperado:** não é necessário recriar o lembrete nem ativar manualmente a próxima repetição.

### Fluxo D — Fazer backup

1. O utilizador abre as definições.
2. Seleciona «Exportar dados».
3. Escolhe onde guardar o ficheiro.
4. Confirma a operação.
5. O ficheiro fica disponível no destino selecionado.

**Resultado esperado:** os dados podem ser guardados fora da aplicação sem depender de uma integração de nuvem específica.

---

## 7. Sistema visual e componentes de UI

A identidade visual está definida no ficheiro de design. O objetivo desta secção é garantir uma base consistente entre ecrãs.

### 7.1. Direção visual

A aplicação deve transmitir:
- Cor de palco e movimento calmo: o roxo é forte, o layout e as transições são quietos, sem texturas, gradientes ou animações decorativas.
- Clareza e foco no conteúdo.
- Uma relação visual direta com a música, através da marca de riff e da cor primária.
- Confiança no tratamento de datas e dados pessoais.

Recomenda-se uma interface limpa, com poucos elementos concorrentes e capas de álbuns usadas como elementos visuais secundários.

### 7.2. Componentes

A lista de componentes, os identificadores `CMP-*` e as variantes vivem em [`design-brief.md`](./design-brief.md), secção 4. A UX não mantém um inventário próprio.

### 7.3. Design tokens

Os tokens de cor, tipografia, espaçamento, raio, elevação e movimento vivem em [`design-brief.md`](./design-brief.md), secção 3. A aplicação usa o tema claro, escuro ou do sistema, conforme `theme` em [`configuration.md`](./configuration.md).

### 7.4. Adaptação ao ecrã

A interface deve funcionar em ecrãs Android pequenos e grandes, sem depender de dimensões fixas.

Os formulários devem ser utilizáveis com o teclado aberto. A lista deve permitir deslocamento vertical. Os elementos importantes não podem ficar escondidos atrás da navegação do sistema ou de áreas reservadas ao dispositivo.

---

## 8. Acessibilidade e usabilidade

A aplicação deve seguir as recomendações de acessibilidade do Android.

Requisitos:
- Contraste de pelo menos 4,5:1 entre texto e fundo.
- Texto redimensionável.
- Áreas de toque confortáveis.
- Etiquetas acessíveis para ícones sem texto.
- Compatibilidade com TalkBack.
- Estados que não dependam exclusivamente da cor.
- Erros descritos em linguagem clara.
- Ordem de foco lógica.
- Suporte a nomes de álbuns e artistas longos.
- Capas decorativas sem descrições redundantes, quando o título já fornece a informação necessária.

Evitar gestos obrigatórios. Deslizar um cartão só é permitido como atalho para concluir e adiar; todas as ações principais devem estar disponíveis através de controlos identificáveis, e o TalkBack expõe os atalhos do cartão como ações personalizadas.

---

## 9. Estados globais da aplicação

A experiência deve contemplar os seguintes estados:

**Carregamento:** qualquer operação com mais de 100 ms mostra um estado de carregamento.

**Sem dados:** primeira utilização, sem lembretes guardados.

**Sem resultados:** pesquisa ou filtros sem correspondências.

**Erro de validação:** link, data ou ficheiro inválido.

**Erro de operação:** falha ao guardar, importar ou exportar. Os erros específicos usam `list_error`, `save_error`, `edit_error` e `delete_error`, com `retry`.

**Permissão em falta:** notificações desativadas ou não autorizadas.

**Sem ligação à Internet:** a lista, os lembretes e os dados locais continuam disponíveis. As funcionalidades que dependem de serviços externos devem indicar a limitação sem bloquear as restantes operações. Não existe um aviso global de offline; a limitação aparece na ação que falha.

**Dados externos indisponíveis:** se o Spotify ou outro serviço não devolver metadados, o utilizador pode continuar com o link e o nome manual.

**Notificação obsoleta:** se uma ocorrência tiver sido concluída, alterada ou eliminada, a ação recebida através da notificação deve ser validada antes de ser executada.

Todos os erros devem preservar os dados já introduzidos sempre que tecnicamente possível.

### 9.1. Matriz de estados

`—` significa que o ecrã não tem esse estado: por exemplo, um formulário não tem lista vazia e uma eliminação bem-sucedida volta à lista. Os ecrãs marcados P1 estão listados para revisão e não fazem parte do MVP. A recuperação em segundo plano usa o estado `schedule_error` do SCR-010 e os testes de recuperação em [`testing.md`](./testing.md).

| Ecrã | Vazio | Carregamento | Erro | Parcial | Sucesso |
|---|---|---|---|---|---|
| SCR-001 Lembretes | Lista vazia | Abrir com muitos itens | Falha de armazenamento | Concluídos no fim | Lista atualizada |
| SCR-002 Criar | Formulário vazio | Guardar > 100 ms | `invalid_url`, `past_date`, armazenamento | Aviso de duplicado, confirmação de domínio, aviso de navegação | `save_success` |
| SCR-003 Partilha | Sem URL | A receber o intent | Link inválido, `share_too_large` | Texto sem URL | Formulário preenchido |
| SCR-004 Recorrência | Não repetir | — | — | — | Resumo atualizado |
| SCR-005 Detalhe | — | A abrir | `open_content_error`, `open_content_offline`, `complete_error` | — | Detalhe atualizado |
| SCR-006 Adiar | — | — | `past_date` | — | `postpone_success` |
| SCR-007 Editar | — | Guardar > 100 ms | `invalid_url`, armazenamento | Aviso de duplicado | `updated_success` |
| SCR-008 Eliminar | — | — | Falha de armazenamento | — | Item removido |
| SCR-010 Notificações | — | — | `schedule_error`; permissão negada | Notificação obsoleta | Notificação emitida |
| SCR-011 Definições | — | — | Definições inválidas | — | Preferência guardada |
| SCR-012 Exportar | Sem dados | A preparar | `export_too_large`, `export_error` | `export_partial_warning` | `export_success` |
| SCR-014 Primeiro arranque | Sem dados | — | Permissão negada | — | Primeiro lembrete criado |
| SCR-015 Recuperação | — | A abrir | Base de dados corrompida; falha temporária ao abrir | — | Aberta após nova tentativa ou primeiro arranque após apagar |
| SCR-016 Calendário | Sem lembretes ativos | A abrir | Falha de armazenamento | Projeções | Lista do dia atualizada |

---

## 10. Regras de interação transversais

### 10.1. Feedback após ações

As ações bem-sucedidas devem produzir uma confirmação discreta. Não é necessário abrir um diálogo para todas as operações.

Exemplos:
- «Lembrete guardado.»
- «Lembrete adiado.»
- «Lembrete atualizado.»
- «Dados exportados.»

### 10.2. Confirmações

Pedir confirmação para operações potencialmente destrutivas, como eliminar um lembrete ou substituir dados durante uma importação.

Não pedir confirmação repetidamente para ações reversíveis e de baixo risco.

### 10.3. Persistência

Qualquer alteração confirmada deve ficar guardada localmente antes de a interface comunicar sucesso.

A aplicação deve recuperar os lembretes e as ocorrências após ser fechada ou o dispositivo ser reiniciado.

### 10.4. Datas e horas

As datas devem ser apresentadas em formato natural e localizado para português de Portugal.

Exemplos:
- «Hoje, às 18:00».
- «Amanhã, às 09:00».
- «15 nov. 2026».

A aplicação deve distinguir:
- Data efetiva da próxima ocorrência.
- Data da última conclusão, quando exista, com o rótulo `last_completed`.
- Indicação de que a data efetiva foi adiada.

Não apresentar datas ambíguas nem assumir que uma ocorrência está concluída só porque passou a sua data.

A hora mostrada é a hora local. A entrega da notificação é aproximada: a interface diz «por volta das 9h» e não promete o minuto.

Só a ocorrência efetiva é apresentada como agendada. Uma ocorrência prevista no calendário é uma previsão derivada da regra e nunca é apresentada como agendada ou notificada.

### 10.5. Comportamento do botão voltar

O botão voltar do Android deve:
- Fechar primeiro um diálogo ou menu aberto.
- Regressar ao ecrã anterior.
- Alertar para alterações não guardadas quando exista risco real de perda de dados. O aviso usa `discard_title`, `discard_body`, `discard_keep` e `discard_confirm`.

---

## 11. Regras de consistência entre ocorrências

Este é um dos pontos mais importantes da experiência. A tabela descreve a apresentação; o comportamento está no PRD, secção 7.

| Ação | Ocorrência efetiva | Regra de recorrência |
|---|---|---|
| Criar lembrete recorrente | Pendente, na primeira data calculada | Criada |
| Concluir ocorrência | Desaparece; num recorrente, a próxima regular já está determinada. Num pontual, o item fica concluído. | Mantida |
| Adiar ocorrência | Data efetiva deslocada; continua a ser a única | Mantida |
| A regular seguinte chega antes da adiada | Substitui a adiada; fica uma só ocorrência | Mantida |
| Editar recorrência | Recalculada para o futuro | Alterada explicitamente |
| Mostrar uma ocorrência prevista | Não é guardada; a ocorrência efetiva continua a ser a única | Mantida |
| Eliminar lembrete | Removida | Removida |
| Abrir notificação antiga | Estado validado antes da ação | Mantida |

O sistema evita ocorrências duplicadas quando o dispositivo reinicia, quando uma notificação é reagendada ou quando o utilizador conclui um lembrete em dois pontos diferentes da interface.

O agendamento visível na interface corresponde ao estado persistido. Não há duas ocorrências efetivas em simultâneo.

Uma ocorrência prevista nunca é uma ocorrência efetiva: existe apenas enquanto o calendário desenha o mês.

---

## 12. Modelo de conteúdo para a interface

A interface deve separar os dados essenciais dos dados opcionais.

**Obrigatórios no MVP**
- Identificador do lembrete.
- URL.
- Data efetiva.
- Estado.
- Informação necessária para calcular a recorrência, quando aplicável.

**Opcionais**
- Título.
- Artista.
- Capa.
- Serviço de origem.
- Data em que o item foi guardado.
- Etiquetas.
- Notas pessoais.

Se não houver título, a interface mostra o URL truncado, acompanhado do link. O utilizador pode atribuir um nome próprio ao lembrete, que é opcional.

O título, a capa e o artista nunca devem ser requisitos para o agendamento funcionar.

---

## 13. Plano de prototipagem no Figma

A prototipagem deve começar pelos fluxos mais frequentes, antes de investir em animações ou detalhes decorativos.

### Fase 1 — Estrutura

Criar wireframes de:
- Lembretes.
- Criar lembrete.
- Configurar recorrência.
- Detalhe.
- Adiar.
- Calendário.
- Definições.

### Fase 2 — Componentes

Criar os componentes reutilizáveis e respetivos estados:
- Cartões.
- Botões.
- Campos.
- Seletores.
- Diálogos.
- Mensagens de feedback.

### Fase 3 — Protótipo interativo

Ligar os ecrãs para simular:
1. Criar um lembrete manualmente.
2. Partilhar um link.
3. Adiar uma ocorrência.
4. Concluir uma ocorrência recorrente.
5. Editar a recorrência.
6. Exportar dados.
7. Abrir o calendário e consultar um dia.

### Fase 4 — Testes com utilizadores

Pedir a algumas pessoas que realizem as tarefas sem instruções passo a passo.

Observar:
- Se percebem a diferença entre adiar e alterar a recorrência.
- Se encontram os lembretes de hoje em ≤ 2 s.
- Se conseguem guardar um link sem ajuda.
- Se entendem o que acontece ao concluir uma ocorrência.
- Se identificam a opção de backup.
- Se entendem que uma data prevista é uma previsão, não uma notificação agendada.
- Se encontram o dia com mais lembretes.

Registar dificuldades observadas antes de alterar o design.

---

## 14. Critérios de aceitação de UX

São verificações de revisão registadas, não linhas de aceitação automáticas; as linhas testáveis vivem no PRD e em [`testing.md`](./testing.md).

A experiência pode avançar para implementação quando os seguintes critérios forem cumpridos:

- [ ] O utilizador consegue compreender a finalidade da aplicação no primeiro arranque.
- [ ] Consegue criar um lembrete sem precisar de preencher metadados musicais.
- [ ] Consegue guardar um link recebido através da partilha Android.
- [ ] A lista principal é cronológica e distingue lembretes em atraso.
- [ ] Consegue encontrar e editar um lembrete existente.
- [ ] Consegue adiar uma ocorrência sem alterar a recorrência e vê uma só data efetiva.
- [ ] Consegue concluir uma ocorrência e perceber quando regressará, ou que o item terminou.
- [ ] A próxima ocorrência de um lembrete recorrente é calculada automaticamente.
- [ ] A interface comunica que a notificação é aproximada e não promete o minuto.
- [ ] As ações destrutivas são confirmadas.
- [ ] Os estados vazios, erros e permissões em falta têm mensagens úteis.
- [ ] A aplicação continua utilizável sem Internet para as operações locais.
- [ ] A exportação é acessível a partir das definições; a importação entra na P1.
- [ ] A interface é utilizável com texto ampliado e leitor de ecrã.
- [ ] Consegue ver a densidade do mês e abrir os lembretes de um dia.
- [ ] Entende que as datas previstas são previsões, não notificações agendadas.
- [ ] Consegue criar um lembrete a partir de um dia futuro vazio com a data preenchida.
- [ ] O próximo lembrete a voltar é o único cartão preenchido, e os lembretes em atraso não competem com ele.
- [ ] Consegue concluir ou adiar um lembrete a partir do detalhe sem deslizar.
- [ ] Os protótipos não contêm interações visuais sem comportamento definido.

---

## 15. Fora do âmbito da primeira versão de UX

Para manter o MVP simples, ficam fora do âmbito inicial, salvo decisão posterior:
- Recorrência mensal e intervalo personalizado (P1).
- Recorrência após conclusão (P2).
- Histórico de ocorrências (P2).
- Importação com fusão (P2).
- Pesquisa, filtros e arquivo (P1).
- Reprodução de música dentro da aplicação.
- Sistema de recomendações musicais.
- Funcionalidades sociais.
- Partilha de lembretes entre utilizadores.
- Estatísticas avançadas de audição.
- Integração obrigatória com Spotify.
- Sincronização obrigatória com Google Drive.
- Personalização visual extensa de cada lembrete.

Estas funcionalidades poderão ser introduzidas depois de validar a experiência central.

---

## 16. Decisões de produto fechadas

As decisões de produto vivem na secção 18 do [PRD](./prd.md) e no `CONTEXT.pt.md`. As que mais afetam a experiência:

1. A próxima ocorrência é calculada automaticamente e existe no máximo uma ocorrência efetiva.
2. Adiar desloca apenas a ocorrência efetiva; a regra não muda e não ficam duas datas pendentes.
3. A experiência principal é uma lista cronológica de lembretes.
4. A data do lembrete é obrigatória no MVP; não há item criado sem data.
5. Uma ocorrência que passa sem ação permanece **Atrasada** até ser concluída, adiada ou substituída pela regular seguinte.
6. Um lembrete pontual concluído fica **Concluído**; não passa automaticamente para arquivo no MVP.
7. Não existe data de fim para regras recorrentes no MVP.
8. A importação P1 só substitui; fundir fica para P2/P3.
9. A entrega de notificações é aproximada e a interface não promete o minuto.
10. O calendário é P1; conta apenas ocorrências efetivas e mostra as datas regulares semanais como projeções.
11. Uma ocorrência prevista é derivada, nunca guardada, agendada ou notificada.
12. O calendário cobre o mês atual e os onze seguintes; os meses passados não são navegáveis.

Estas decisões não voltam a ser questões em aberto. Uma alteração exige um novo ADR ou uma revisão explícita do PRD.

---

## 17. Resultado esperado

O Riffs deve parecer uma ferramenta simples e fiável para reencontrar música ao longo do tempo. O utilizador guarda um conteúdo, escolhe quando quer voltar a ele e deixa a aplicação tratar das ocorrências seguintes.

A experiência principal deve continuar centrada na lista cronológica. A recorrência deve ser automática e previsível; o adiamento, temporário; e a gestão dos dados, transparente.

Os wireframes de **Lembretes, Criar lembrete, Detalhe e Adiar** seguem os ecrãs e fluxos desta especificação; o desenho visual usa o [`design-brief.md`](./design-brief.md).
