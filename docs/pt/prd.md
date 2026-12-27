# PRD — Documento de Requisitos do Produto

> [English](../prd.md)

## Aplicação Android para Revisitação Musical

| Campo | Valor |
|---|---|
| Nome do projeto | Riffs |
| Tipo de documento | Documento de Requisitos do Produto |
| Plataforma | Android |
| Público-alvo | Utilizador individual |
| Idioma | Português (pt-PT) |
| Modelo de funcionamento | Local-first, sem conta obrigatória |
| Termos | [`CONTEXT.pt.md`](../../CONTEXT.pt.md) |
| Requisitos | Este documento (ADR 0001) |

---

# 1. Visão do produto

## 1.1. Resumo

O Riffs é uma aplicação Android destinada a guardar links de músicas, álbuns, playlists e outros conteúdos musicais, permitindo definir quando devem ser revisitados através de lembretes personalizados.

A aplicação deverá permitir guardar um link a partir de qualquer aplicação compatível com o mecanismo de partilha do Android, associar-lhe uma data e receber uma notificação quando chegar o momento de regressar ao conteúdo.

O sistema deverá privilegiar uma utilização rápida, armazenamento local, autonomia relativamente a serviços externos e capacidade de exportar os dados para backup.

## 1.2. Problema

Quando um utilizador encontra música que pretende voltar a ouvir, pode guardar o link numa nota, numa playlist, numa conversa ou nos favoritos de uma plataforma.

Estas soluções não oferecem necessariamente um mecanismo simples para definir quando esse conteúdo deve regressar à atenção do utilizador.

Como consequência, muitos conteúdos ficam esquecidos, apesar de terem sido guardados com a intenção de serem revisitados.

## 1.3. Solução proposta

Criar uma aplicação pessoal que transforme links guardados em lembretes temporais.

O fluxo central será:

1. Descobrir um conteúdo musical.
2. Partilhar o link com a aplicação.
3. Definir quando voltar a ouvi-lo.
4. Receber uma notificação.
5. Abrir o conteúdo original.
6. Decidir se pretende voltar a ser lembrado desse conteúdo.

## 1.4. Proposta de valor

**Guardar música é fácil. Voltar a descobri-la, no momento certo, também deverá ser.**

A aplicação diferencia-se pela combinação de captura rápida, recorrência personalizável e gestão temporal dos conteúdos.

## 1.5. Princípios do produto

### P1 — Captura com o mínimo de fricção

O utilizador deverá conseguir iniciar o processo de registo diretamente a partir da aplicação onde encontrou o conteúdo.

### P2 — A memória musical pertence ao utilizador

Os registos devem permanecer disponíveis localmente e ser exportáveis, sem depender de uma conta externa.

### P3 — O utilizador controla o tempo

As datas, a recorrência, o adiamento e a conclusão dos lembretes devem ser controlados pelo utilizador.

### P4 — Offline-first

As funcionalidades essenciais devem funcionar sem Internet.

### P5 — Integrações opcionais

A indisponibilidade do Spotify, do Google Drive ou de outro serviço externo não deverá comprometer as funcionalidades essenciais.

### P6 — Simplicidade antes da complexidade

A primeira versão deverá resolver bem o ciclo de guardar, agendar, notificar e revisitar, antes de introduzir funcionalidades avançadas.

---

# 2. Objetivos e métricas de sucesso

## 2.1. Objetivos

- Permitir guardar rapidamente links musicais.
- Gerir lembretes únicos e recorrentes.
- Manter os registos consistentes após alterações e reinícios.
- Facilitar a pesquisa e a consulta dos conteúdos guardados.
- Permitir exportar e recuperar os dados.
- Criar uma base técnica preparada para futuras integrações.

## 2.2. Métricas propostas

As métricas seguintes são objetivos iniciais de qualidade, a validar durante os testes.

| Métrica | Objetivo proposto |
|---|---|
| Tempo para guardar através de partilha | Até 10 segundos e no máximo 3 toques, sem contar com o tempo de seleção da data |
| Sucesso da captura de links suportados | Todos os links suportados na suite de fixtures são capturados |
| Perda de registos em operações normais | Zero |
| Duplicação de agendamentos após edição | Zero |
| Exportação de um backup válido | Todos os documentos exportados validam contra o schema |
| Operações essenciais sem Internet | Guardar, listar, detalhar, editar, adiar, concluir e exportar funcionam sem rede |
| Criação manual de um lembrete | ≤ 30 s no dispositivo de referência, medido num teste com 3 participantes |

O tempo de captura deverá ser medido em testes com utilizadores. As metas não constituem garantias de desempenho antes da validação.

## 2.3. Indicadores de produto futuros

Se a aplicação evoluir para uma utilização prolongada, poderão ser acompanhados:

- Número de itens guardados.
- Número de conteúdos revisitados.
- Percentagem de lembretes concluídos.
- Número médio de adiamentos por item.
- Frequência de utilização da partilha.
- Frequência de utilização da pesquisa.
- Taxa de sucesso das operações de backup.

Estes indicadores deverão ser calculados localmente, sempre que possível.

---

# 3. Público-alvo e contexto de utilização

## 3.1. Utilizador principal

Utilizador individual que descobre música através de serviços de streaming, redes sociais, browsers ou outras aplicações.

Pretende preservar conteúdos para os revisitar no futuro, sem ter de manter listas manuais ou depender da própria memória.

## 3.2. Contextos de utilização

- Ao descobrir um álbum no Spotify.
- Ao receber uma recomendação musical numa conversa.
- Ao encontrar um link num browser.
- Ao querer voltar a ouvir um álbum daqui a alguns dias ou meses.
- Ao consultar conteúdos guardados.
- Ao receber uma notificação.
- Ao organizar os conteúdos antigos.
- Ao transferir os dados para outro dispositivo.

## 3.3. Necessidades principais

- Guardar rapidamente.
- Definir um prazo.
- Repetir lembretes de forma flexível.
- Consultar tudo num único local.
- Alterar os planos sem perder o registo.
- Fazer backup sem complexidade.
- Continuar a utilizar a aplicação sem Internet.

---

# 4. Âmbito e prioridades

## 4.1. Definição de prioridades

As funcionalidades serão classificadas da seguinte forma:

- **P0 — Obrigatória:** necessária para o primeiro MVP funcional.
- **P1 — Importante:** necessária para consolidar a experiência e a fiabilidade.
- **P2 — Evolução:** melhoria planeada após validação do MVP.
- **P3 — Futura:** depende de integrações ou de uma evolução significativa.

## 4.2. Matriz de funcionalidades

| Funcionalidade | Prioridade | Fase |
|---|---|---|
| Guardar link manualmente | P0 | MVP |
| Receber links via partilha Android | P0 | MVP |
| Validar links | P0 | MVP |
| Deteção de duplicados com aviso | P0 | MVP |
| Serviços musicais suportados com confirmação para os restantes | P0 | MVP |
| Definir data e hora | P0 | MVP |
| Recorrência diária e semanal | P0 | MVP |
| Alterar data e recorrência | P0 | MVP |
| Listar itens | P0 | MVP |
| Consultar detalhes | P0 | MVP |
| Editar e eliminar itens | P0 | MVP |
| Adiar ocorrências | P0 | MVP |
| Concluir ocorrências | P0 | MVP |
| Notificações locais | P0 | MVP |
| Persistência local | P0 | MVP |
| Recuperar de corrupção da base de dados local | P0 | MVP |
| Exportar backup JSON | P0 | MVP |
| Recuperar agendamentos | P0 | MVP |
| Atualizar agendamentos em mudança de hora ou fuso | P0 | MVP |
| Importar backup JSON (substituir) | P1 | Consolidação |
| Pesquisa e filtros | P1 | Consolidação |
| Arquivar itens | P1 | Consolidação |
| Suspender lembretes | P1 | Consolidação |
| Recorrência mensal e intervalo personalizado | P1 | Consolidação |
| Vista de calendário mensal | P1 | Consolidação |
| Ações de adiar e concluir na notificação | P1 | Consolidação |
| Recorrência após conclusão | P2 | Evolução |
| Regras de recorrência avançadas | P2 | Evolução |
| Tags e favoritos | P2 | Evolução |
| Histórico de ocorrências | P2 | Evolução |
| Importar backup JSON (fundir) | P2 | Evolução |
| Backup encriptado (password opcional) | P2 | Evolução |
| Spotify Web API | P3 | Integrações |
| Capas e metadados automáticos | P3 | Integrações |
| Google Drive | P3 | Integrações |
| Sincronização entre dispositivos | P3 | Integrações |

O MVP é o conjunto P0 desta matriz. Uma funcionalidade P1 só entra no MVP se for promovida explicitamente nesta tabela e nos critérios de conclusão da secção 17.

---

# 5. Requisitos funcionais

Cada requisito possui um identificador único para facilitar a rastreabilidade entre o PRD, os designs do Figma, as tarefas de desenvolvimento e os testes.

## 5.1. Captura e criação de itens

### FR-CAP-001 — Criação manual

**Prioridade:** P0

O sistema deve permitir criar um item através da interface da aplicação.

**Dados obrigatórios:**
- URL válido.
- Data e hora do lembrete.

No MVP, todo o item criado tem exatamente um lembrete. Uma versão futura poderá admitir itens sem lembrete, mas esse estado não existe no MVP. O campo Link aceita no máximo 64 KiB; acima disso mostra `invalid_url` e não guarda.

**Dados opcionais:**
- Título (P1).
- Tipo de conteúdo (P1).
- Notas (P1).
- Recorrência.

**Critérios de aceitação:**
- O utilizador consegue abrir um formulário de criação.
- O sistema valida o URL.
- O utilizador consegue guardar o item com um URL válido e uma data.
- Guardar sem data é rejeitado com uma mensagem.
- O item aparece na lista após a gravação.
- A aplicação apresenta uma confirmação de sucesso e abre o detalhe do novo item.
- Se a gravação falhar, os dados introduzidos não são descartados silenciosamente.
- Um campo Link acima de 64 KiB mostra `invalid_url` e não guarda.

### FR-CAP-002 — Receção de links partilhados

**Prioridade:** P0

A aplicação deve aparecer na folha de partilha do Android para `text/plain` e `text/html`.

**Critérios de aceitação:**
- Um link partilhado a partir do Spotify é recebido quando a origem envia texto simples ou HTML com um URL.
- O URL é preenchido automaticamente.
- O utilizador consegue confirmar ou editar os dados antes de guardar.
- O utilizador consegue cancelar sem criar um registo.
- A aplicação não depende de estar previamente aberta.
- A receção de um link não cria duplicados por si só.

### FR-CAP-003 — Extração de URLs

**Prioridade:** P0

O sistema deve procurar identificar um URL válido quando o conteúdo partilhado contém texto adicional. Prefere `EXTRA_TEXT`; quando falta, usa o `EXTRA_HTML_TEXT` descodificado. Retira o primeiro URL `http` ou `https` e remove a pontuação final `.,;:!?)]}`. Quando não encontra um URL, preenche o campo Link com o texto recebido e mostra `invalid_url`; o utilizador pode corrigi-lo. A entrada tem o limite de 64 KiB; acima disso a partilha é rejeitada com `share_too_large` e o formulário não é preenchido.

**Critérios de aceitação:**
- Um URL isolado é reconhecido.
- Um URL acompanhado de texto pode ser identificado.
- Um conteúdo sem URL utilizável mostra a string `invalid_url`.
- O sistema preserva os parâmetros originais do link.
- O utilizador pode corrigir o URL antes de guardar.
- `EXTRA_TEXT` tem prioridade sobre `EXTRA_HTML_TEXT` quando ambos existem.
- O HTML é descodificado, nunca renderizado.
- A pontuação final não faz parte do URL.
- Uma entrada acima de 64 KiB é rejeitada com `share_too_large` e não preenche o formulário.
- Texto sem URL preenche o campo Link e mostra `invalid_url`.

### FR-CAP-004 — Tipo de conteúdo

**Prioridade:** P1

O utilizador deve poder classificar um item.

Tipos iniciais:
- Música.
- Álbum.
- Playlist.
- Outro.

O sistema deve permitir guardar o item mesmo quando o tipo é desconhecido.

### FR-CAP-005 — Título e notas

**Prioridade:** P1

O utilizador deve poder adicionar ou alterar um título e notas.

Na ausência de um título, a aplicação apresenta o URL truncado.

### FR-CAP-006 — Deteção de duplicados

**Prioridade:** P0

O sistema deverá detetar um URL já guardado e permitir ao utilizador decidir como proceder.

**Regra:** mostrar um aviso não bloqueante quando existir um URL equivalente, permitindo abrir o item existente ou guardar mesmo assim. O mesmo aviso aparece quando uma edição altera o link para um URL equivalente.

A comparação é conservadora:
- Ignorar espaços à volta do URL.
- Ignorar a caixa no esquema e no domínio.
- Preservar o caminho, os parâmetros e o fragmento, porque podem alterar o destino ou o comportamento do link.
- Não remover parâmetros de rastreio nesta versão.

**Critérios de aceitação:**
- Um URL exatamente equivalente, a menos de espaços e caixa no esquema/domínio, produz um aviso.
- URLs que diferem no caminho, parâmetros ou fragmento não produzem aviso.
- O utilizador consegue guardar mesmo assim.
- O aviso não perde os dados já introduzidos.
- Editar um link para um URL equivalente produz o mesmo aviso.

### FR-CAP-007 — Serviços musicais suportados

**Prioridade:** P0

O sistema valida o host contra uma allow-list fixa de serviços musicais:

- Spotify: `open.spotify.com`, `spotify.link`
- Apple Music: `music.apple.com`, `itunes.apple.com`, `*.itunes.apple.com`
- YouTube: `youtube.com`, `*.youtube.com`, `youtu.be`
- Bandcamp: `bandcamp.com`, `*.bandcamp.com`
- SoundCloud: `soundcloud.com`, `*.soundcloud.com`
- Deezer: `deezer.com`, `*.deezer.com`, `deezer.page.link`
- Tidal: `tidal.com`, `*.tidal.com`
- Amazon Music: os hosts fixos de país `music.amazon.com`, `music.amazon.co.uk`, `music.amazon.de`, `music.amazon.fr`, `music.amazon.es`, `music.amazon.it`, `music.amazon.co.jp`, `music.amazon.in`, `music.amazon.com.br`, `music.amazon.com.mx`, `music.amazon.com.au`, `music.amazon.ca`, `music.amazon.nl`, `music.amazon.se`, `music.amazon.pl`, `music.amazon.com.tr`, `music.amazon.ae`, `music.amazon.sg`; outros hosts da Amazon, incluindo `amazon.com/music/...`, estão fora da lista e exigem confirmação
- Mixcloud: `mixcloud.com`, `*.mixcloud.com`

Um host corresponde quando é igual a um apex ou termina em `.` mais um apex. Um URL fora da lista exige confirmação explícita antes de guardar. A confirmação é pedida sempre; não é memorizada entre links ou sessões.

Um link cujo caminho está vazio (`/`) ou é `/home`, `/feed`, `/search`, `/results`, ou começa por `/search/` ou `/results/`, mostra um aviso de navegação não bloqueante; o utilizador pode guardar na mesma.

**Critérios de aceitação:**
- Cada apex ou subdomínio listado é aceite sem pedir confirmação de domínio.
- `https://example.com` exige confirmação; cancelar não guarda nada.
- `javascript:` e `mailto:` são rejeitados com `invalid_url`.
- Um caminho de navegação mostra o aviso e permite guardar.
- A comparação de domínio ignora a caixa.
- `itunes.apple.com` é aceite sem pedido de confirmação.
- `amazon.com/music/...` exige confirmação.
- Um host desconhecido confirmado volta a ser perguntado no link seguinte.

---

## 5.2. Agendamento e recorrência

### FR-SCH-001 — Definir data e hora

**Prioridade:** P0

O sistema deve permitir definir a data e a hora do lembrete.

**Critérios de aceitação:**
- O utilizador consegue selecionar uma data futura.
- O utilizador consegue selecionar uma hora.
- A aplicação apresenta a data e a hora selecionadas antes de guardar.
- Datas no passado são rejeitadas com indicação do motivo; a data de hoje só é aceite se a hora ainda não passou.
- Datas inválidas ou não permitidas são rejeitadas com indicação do motivo.
- A data é persistida e apresentada de forma consistente.

### FR-SCH-002 — Lembrete sem recorrência

**Prioridade:** P0

O sistema deve permitir agendar uma ocorrência única.

Quando esta ocorrência for concluída, não deverá ser criada outra automaticamente.

**Critérios de aceitação:**
- Um lembrete pontual cria exatamente uma ocorrência efetiva.
- Concluí-lo não deixa ocorrências futuras.

### FR-SCH-003 — Recorrência diária

**Prioridade:** P0

O sistema deve permitir repetir um lembrete diariamente.

O utilizador deverá conseguir definir a hora de referência.

**Critérios de aceitação:**
- A próxima ocorrência é o dia seguinte à mesma hora local.
- Uma mudança de fuso mantém a hora local.

### FR-SCH-004 — Recorrência semanal

**Prioridade:** P0

O sistema deve permitir repetir um lembrete semanalmente.

A repetição ocorre no mesmo dia da semana e à mesma hora local da ocorrência de referência.

**Critérios de aceitação:**
- A próxima ocorrência é o mesmo dia da semana à mesma hora local.
- Os limites de mês e ano mantêm o dia da semana.

### FR-SCH-005 — Recorrência mensal

**Prioridade:** P1

O sistema deverá permitir repetir um lembrete mensalmente.

**Regra de dias inexistentes:** preservar o dia-âncora. Um lembrete no dia 31 ocorre no último dia de um mês mais curto e regressa ao dia 31 no mês seguinte. Um lembrete no dia 29 de fevereiro ocorre no dia 28 em anos não bissextos e regressa ao dia 29 no ano bissexto seguinte.

**Critérios de aceitação:**
- 31 de janeiro → 28 ou 29 de fevereiro → 31 de março.
- 29 de fevereiro → 28 de fevereiro do ano seguinte → 29 de fevereiro no ano bissexto seguinte.
- A data-âncora não é alterada pela ocorrência num mês mais curto.

### FR-SCH-006 — Intervalo personalizado

**Prioridade:** P1

O sistema deverá permitir configurar um intervalo de repetição.

Exemplos:
- A cada 3 dias.
- A cada 2 semanas.
- A cada 6 meses.

As unidades suportadas são dias, semanas e meses; o intervalo é um inteiro entre 1 e 99. As regras mensais usam o dia-âncora de FR-SCH-005.

### FR-SCH-007 — Alterar agendamento

**Prioridade:** P0

O utilizador deve poder modificar a data, a hora e a recorrência de um item existente.

**Critérios de aceitação:**
- As alterações são guardadas.
- A próxima ocorrência é recalculada.
- O agendamento anterior é cancelado ou substituído.
- Não são criados lembretes duplicados.
- A interface apresenta a nova data.

### FR-SCH-008 — Suspender lembretes

**Prioridade:** P1

O utilizador deverá poder suspender temporariamente os lembretes de um item sem apagar os seus dados.

Ao reativar o item, o sistema deverá solicitar ou calcular a próxima ocorrência segundo uma regra explícita.

### FR-SCH-009 — Regras de recorrência avançada

**Prioridade:** P2

O sistema poderá suportar:
- Dias específicos da semana.
- Data final.
- Número máximo de ocorrências.
- Repetição após conclusão manual.
- Intervalos personalizados avançados.

Estas opções não são obrigatórias para o MVP.

---

## 5.3. Gestão de ocorrências

### FR-OCC-001 — Adiar ocorrência

**Prioridade:** P0

O utilizador deverá poder adiar a ocorrência efetiva de um lembrete.

Opções iniciais:
- Mais tarde no mesmo dia.
- Amanhã.
- Daqui a uma semana.
- Escolher data e hora.

As opções predefinidas são fixas no MVP: mais tarde hoje, amanhã, daqui a 7 dias e escolher data. São adaptadas para não sugerir o passado.

**Regra:** adiar desloca apenas a ocorrência efetiva. A regra de recorrência não muda. Existe no máximo uma ocorrência efetiva por item: se a data adiada for posterior à ocorrência regular seguinte, a ocorrência regular substitui a adiada quando chegar.

**Critérios de aceitação:**
- A data efetiva passa a ser a data escolhida.
- A regra de recorrência permanece igual.
- A ocorrência adiada não coexiste com a ocorrência regular seguinte.
- A interface mostra a nova data efetiva e a regra original.
- Adiar um lembrete pontual não cria uma recorrência.

### FR-OCC-002 — Concluir ocorrência

**Prioridade:** P0

O utilizador deverá poder indicar que já revisitou o conteúdo.

**Regra:** concluir marca a ocorrência atual como vivida. Em **Calendário fixo**, a próxima ocorrência regular já está determinada pela regra; concluir não cria uma segunda ocorrência. Num lembrete pontual, o item fica concluído e não gera ocorrências futuras. O MVP não guarda histórico de ocorrências.

**Critérios de aceitação:**
- O sistema guarda a data da última conclusão no lembrete, sem criar um registo de histórico.
- Um lembrete pontual deixa de ter ocorrências futuras.
- Num lembrete recorrente, a próxima ocorrência regular mantém-se a que a regra determina.
- A operação não apaga o item.
- Se a gravação falhar, o item e a ocorrência mantêm-se e a aplicação mostra `complete_error`.
- Concluir cedo ou depois da data devida é permitido; um lembrete recorrente passa para a primeira ocorrência regular após agora.
- Concluir cancela o alarme atual e remove a notificação.
- Um item pontual concluído oferece apenas abrir e eliminar; para revisitar o conteúdo, o utilizador cria um novo item. Uma ação dedicada «Rever» é P1.
- Concluir a mesma ocorrência duas vezes não cria duas ocorrências futuras.

### FR-OCC-003 — Ignorar uma ocorrência

**Prioridade:** P2

Fora do MVP. O sistema poderá permitir ignorar uma ocorrência sem eliminar o item.

Sem histórico, ignorar não produz um estado persistente distinto de deixar a ocorrência atrasar. A ação e o estado `Ignorada` só fazem sentido quando o histórico existir.

### FR-OCC-004 — Histórico

**Prioridade:** P2

Fora do MVP (decisão D-008).

O sistema poderá registar as ocorrências anteriores e as ações executadas pelo utilizador.

---

## 5.4. Consulta e organização

### FR-MGT-001 — Lista de itens

**Prioridade:** P0

A aplicação deve apresentar os itens guardados.

Cada item deverá apresentar, no mínimo:
- Título ou identificação do conteúdo.
- Data da próxima ocorrência, quando aplicável.
- Estado do item.
- Tipo de conteúdo, quando disponível.

**Critérios de aceitação:**
- A lista mostra os itens ativos ordenados pela próxima ocorrência.
- Os itens concluídos aparecem na secção «Concluídos».
- Uma lista vazia mostra `empty_title` e `empty_body`.

### FR-MGT-002 — Ordenação

**Prioridade:** P0

A lista deverá permitir identificar os próximos lembretes.

A ordenação inicial será por próxima ocorrência, da mais próxima para a mais distante. Os itens concluídos aparecem numa secção «Concluídos» no fim da lista, com ações de abrir e eliminar.

**Critérios de aceitação:**
- Os itens ativos são ordenados pela próxima ocorrência, da mais próxima para a mais distante.
- Os concluídos ficam no fim.

### FR-MGT-003 — Detalhes

**Prioridade:** P0

O utilizador deve poder consultar os dados completos de um item.

A vista deverá incluir o URL, o título, o tipo, as notas, o estado e a próxima ocorrência, quando aplicável.

**Critérios de aceitação:**
- O detalhe mostra o URL, o título ou o URL de recurso, o estado, a próxima data efetiva e as ações.
- Depois de eliminado, o item deixa de aparecer na lista.

### FR-MGT-004 — Edição

**Prioridade:** P0

O utilizador deve poder alterar os campos editáveis de um item.

A edição dos dados descritivos não deverá modificar a recorrência, exceto quando o utilizador altera explicitamente os campos temporais.

**Critérios de aceitação:**
- O link, a data, a hora e a recorrência são editáveis.
- Guardar persiste e recalcula a próxima ocorrência.
- Uma gravação falhada mantém os valores anteriores.

### FR-MGT-005 — Eliminação

**Prioridade:** P0

O utilizador deve poder eliminar um item.

**Critérios de aceitação:**
- A aplicação pede confirmação obrigatória antes de eliminar.
- O registo é removido do armazenamento operacional.
- Os agendamentos associados são cancelados.
- A lista é atualizada.
- O sistema não apresenta notificações antigas relativas ao item eliminado.

### FR-MGT-006 — Pesquisa

**Prioridade:** P1

O utilizador deverá poder pesquisar itens por título e URL.

A pesquisa deverá funcionar localmente.

### FR-MGT-007 — Filtros

**Prioridade:** P1

A aplicação deverá permitir filtrar por:
- Estado.
- Tipo de conteúdo.
- Com ou sem recorrência.
- Com ou sem lembretes ativos.

### FR-MGT-008 — Arquivo

**Prioridade:** P1

O utilizador deverá poder arquivar um item sem o eliminar.

Os itens arquivados não deverão gerar novos lembretes ativos.

### FR-MGT-009 — Favoritos e tags

**Prioridade:** P2

O sistema poderá permitir marcar favoritos e atribuir tags para melhorar a organização.

### FR-MGT-010 — Vista de calendário mensal

**Prioridade:** P1

O utilizador deverá poder ver os lembretes ativos de um mês num calendário e abrir os lembretes de um dia.

O calendário conta as ocorrências efetivas dos lembretes ativos. As datas regulares das recorrências semanais aparecem como ocorrências previstas: derivadas da regra, nunca guardadas, agendadas nem notificadas. As recorrências diárias são resumidas sob o título do mês e não são projetadas em todos os dias. O calendário cobre o mês atual e os onze seguintes; os meses passados não são navegáveis. As ocorrências atrasadas aparecem numa secção acima da grelha.

**Critérios de aceite:**
- A grelha conta apenas lembretes ativos, pela data efetiva.
- Uma recorrência semanal mostra ocorrências previstas, visualmente distintas e não contadas.
- Uma recorrência diária é resumida, não pintada em todos os dias.
- A secção de atrasados lista as mesmas ocorrências que o ecrã Lembretes.
- Tocar num dia lista os lembretes ativos desse dia; um dia futuro vazio oferece a criação com a data preenchida.
- O calendário nunca apresenta uma data prevista como agendada ou notificada.

---

## 5.5. Notificações

### FR-NOT-001 — Notificação agendada

**Prioridade:** P0

O sistema deve solicitar ao Android o agendamento de uma notificação para a ocorrência efetiva de cada item ativo.

A entrega é aproximada. A aplicação não promete o minuto: pede ao Android para apresentar a notificação por volta da hora efetiva. O alvo é 15 minutos em condições normais; em Doze o sistema pode adiar a entrega. Não existe uma janela garantida pela API. Se o dispositivo estiver desligado ou o Android atrasar a notificação para além da hora efetiva, o MVP não envia uma notificação de recuperação: a ocorrência aparece como `Overdue` na abertura seguinte. Uma única notificação-resumo de recuperação é P1. Decisão: [ADR 0004](./adr/0004-approximate-notification-delivery.md).

**Critérios de aceitação:**
- O agendamento corresponde à data e hora efetivas guardadas.
- Em condições normais (sem Doze), a notificação é entregue dentro de 15 minutos da hora efetiva; em Doze o atraso é registado e não é uma falha.
- A notificação identifica o item.
- A notificação abre o registo correto.
- A aplicação trata as permissões necessárias.
- A falha do agendamento é comunicada e não provoca a perda do item.
- A interface não promete uma hora exata de entrega.
- Uma notificação atrasada ou perdida não produz notificação de recuperação no MVP; a ocorrência fica atrasada na abertura seguinte.

### FR-NOT-002 — Conteúdo da notificação

**Prioridade:** P0

A notificação deverá apresentar:
- Título do item ou, se não existir, o URL truncado.
- Mensagem curta.
- Ação para abrir o registo.

A capa e outros metadados serão opcionais numa fase futura.

**Critérios de aceitação:**
- A notificação mostra o título ou o URL truncado, uma mensagem curta e uma ação de abrir.
- Tocar abre o detalhe correto.

### FR-NOT-003 — Ação de adiamento

**Prioridade:** P1

A notificação poderá incluir uma ação de adiamento, sem exigir a navegação completa até ao ecrã de detalhes.

A ação usa as mesmas opções e as mesmas regras do ecrã de adiar: desloca a ocorrência efetiva e não altera a recorrência. A ação leva o item e a data efetiva; se a data já não for a atual, não executa.

### FR-NOT-004 — Ação de conclusão

**Prioridade:** P1

A notificação poderá incluir uma ação para concluir a ocorrência.

A ação deverá atualizar a data da última conclusão e a ocorrência efetiva de forma consistente, sem criar uma segunda ocorrência. A ação leva o item e a data efetiva; se a data já não for a atual, não executa.

### FR-NOT-005 — Recuperação de agendamentos

**Prioridade:** P0

O sistema deverá conseguir reconstruir os agendamentos necessários após reinício do dispositivo ou outros eventos do sistema que os invalidem.

**Critérios de aceitação:**
- Após reinício, atualização da aplicação, mudança de hora ou fuso, alteração de permissão ou importação, cada ocorrência efetiva futura tem um alarme.
- A recuperação não duplica alarmes.

### FR-NOT-006 — Gestão de permissões

**Prioridade:** P0

A aplicação deverá:
- Explicar a necessidade das permissões.
- Solicitar autorização quando exigida.
- Detetar quando as notificações estão desativadas.
- Informar o utilizador de que a entrega poderá ser afetada.
- Continuar a permitir guardar e consultar dados.

**Critérios de aceitação:**
- O racional é mostrado antes do pedido do sistema, quando o primeiro lembrete é criado.
- O primeiro pedido usa o canal `reminders`, com importância predefinida e visibilidade privada no ecrã bloqueado.
- Sem permissão, guardar e listar continuam a funcionar.
- A lista mostra `notifications_off` com uma ação `open_settings`.

### FR-NOT-007 — Alterações à hora do sistema

**Prioridade:** P0

O sistema deverá rever os agendamentos afetados por mudanças de hora, fuso horário ou outras alterações relevantes do sistema.

A recorrência é hora de parede local: «às 9h» continua a ser às 9h depois de uma mudança de fuso. O cálculo usa a zona atual do dispositivo. Na primavera, uma hora inexistente (por exemplo 02:30) passa para a primeira hora válida seguinte. No outono, uma hora ambígua (por exemplo 02:30) usa a primeira ocorrência. Decisões: [ADR 0003](./adr/0003-wall-clock-recurrence.md) e [ADR 0007](./adr/0007-calculation-zone.md).

**Critérios de aceitação:**
- Mudar de fuso não desloca a hora local da recorrência.
- A hora inexistente na primavera não cria nem perde uma ocorrência.
- A hora ambígua no outono não cria duas ocorrências.
- Cada agendamento cuja data efetiva dependa do fuso ou da hora é recalculado uma vez por evento.

### FR-NOT-008 — Notificações duplicadas

**Prioridade:** P0

A aplicação deverá impedir a criação de agendamentos duplicados para a mesma ocorrência lógica.

A ocorrência lógica é identificada pelo item e pela data efetiva. Reagendar, reiniciar o dispositivo ou concluir a ocorrência não pode deixar dois agendamentos vivos para a mesma ocorrência.

**Critérios de aceitação:**
- Reagendar, reiniciar ou concluir deixa no máximo um alarme por item e data efetiva.
- Uma segunda conclusão não cria um duplicado.

---

## 5.6. Armazenamento local

### FR-DAT-001 — Persistência

**Prioridade:** P0

Os itens deverão ser guardados numa base de dados local.

**Critérios de aceitação:**
- Fechar e reabrir a aplicação mantém os dados.
- Destruir um ecrã não apaga dados.
- A lógica de dados pode ser exercida sem iniciar um ecrã.
- Uma falha de escrita não descarta a entrada silenciosamente.

### FR-DAT-002 — Independência da interface

**Prioridade:** P0

O encerramento da aplicação ou a destruição de um ecrã não deverá eliminar os dados guardados.

**Critérios de aceitação:**
- A lógica de dados corre através das interfaces dos módulos sem a UI.
- Destruir um ecrã não apaga dados.

### FR-DAT-003 — Consistência

**Prioridade:** P0

A base de dados deverá ser a fonte principal de verdade.

Os agendamentos do Android deverão ser reconstruíveis a partir dos dados persistidos.

**Critérios de aceitação:**
- O commit na base de dados acontece antes da atualização do alarme.
- Se a atualização do alarme falhar, o registo é preservado e a recuperação tenta novamente.
- Uma falha de escrita na base de dados deixa o registo e o alarme anteriores inalterados.

### FR-DAT-004 — Migrações

**Prioridade:** P1

Alterações futuras ao modelo de dados deverão utilizar mecanismos de migração controlados.

### FR-DAT-005 — Identificadores estáveis

**Prioridade:** P0

Cada item deverá possuir um identificador persistente, independente do título e do URL.

**Critérios de aceitação:**
- Editar o título ou o URL não muda o ID.
- Exportar preserva o ID; a importação preserva-o quando a P1 chegar.

---

## 5.7. Backup e recuperação

### FR-BKP-001 — Exportação JSON

**Prioridade:** P0

O utilizador deverá poder exportar os dados para um ficheiro JSON. Se o documento exceder 5 MiB, a exportação falha com uma mensagem e não escreve um ficheiro parcial.

A exportação lê itens e lembretes numa única transação e serializa e valida o documento inteiro com o mesmo validador da importação antes de abrir o destino, pelo que nunca produz um ficheiro que recusaria restaurar. Se a escrita do ficheiro temporário falhar, devolve `export_error` e deixa intacto um ficheiro já existente no destino. Copia o ficheiro temporário para o URI escolhido e elimina o temporário. Se a cópia falhar depois de o destino ser aberto, devolve `export_error`, nunca `export_success`, e elimina o ficheiro parcial no destino; se a eliminação também falhar, devolve `export_error` e avisa que pode ter ficado um ficheiro parcial. Quando não existe ficheiro temporário disponível, escreve diretamente e valida o resultado antes de declarar sucesso. Se a escrita direta falhar antes de o destino ser aberto, devolve `export_error` e deixa intacto um ficheiro já existente no destino; se falhar depois de abrir, elimina o ficheiro parcial no destino e avisa quando a eliminação também falha. Falhas da plataforma, como uma permissão de armazenamento revogada, devolvem `export_error` e nunca terminam a aplicação.

O ficheiro deverá incluir:
- Versão do esquema.
- Identificadores.
- URLs.
- Dados descritivos.
- Estado dos itens.
- Regras de recorrência.
- Próxima data efetiva e data da última conclusão.
- Definições relevantes para a recuperação.

**Critérios de aceitação:**
- O ficheiro cumpre `api/backup.schema.json`.
- Uma exportação acima de 5 MiB falha com `export_too_large` e não deixa ficheiro parcial.
- Uma cópia falhada devolve `export_error` e nunca declara sucesso.
- Uma escrita falhada do temporário devolve `export_error` e deixa intacto um backup já existente no destino; uma falha da plataforma é reportada como erro de exportação ou importação e nunca termina a aplicação.
- Uma escrita direta falhada antes de o destino ser aberto deixa intacto um backup já existente no destino; uma falha depois de abrir elimina o ficheiro parcial e, se não conseguir, o erro avisa que pode ter ficado um ficheiro parcial.
- Os dados exportados incluem itens, lembretes, regras e preferências.

### FR-BKP-002 — Destino do ficheiro

**Prioridade:** P0

O utilizador deverá poder escolher onde guardar o backup através de uma interface de seleção de ficheiros compatível com o Android. O seletor sugere o nome `riffs-AAAA-MM-DD-HHmm.json`, com a hora local do dispositivo, e declara o tipo MIME `application/json`.

**Critérios de aceitação:**
- O utilizador escolhe o destino através do seletor de ficheiros do Android.
- O nome sugerido segue `riffs-AAAA-MM-DD-HHmm.json` e usa a hora local do dispositivo.
- A exportação declara `application/json`.
- Cancelar o seletor não escreve nenhum ficheiro.

### FR-BKP-003 — Importação JSON

**Prioridade:** P1

O sistema deverá importar um backup válido.

Antes de efetuar alterações, deverá validar a estrutura, a versão do esquema e a compatibilidade do ficheiro. Versões desconhecidas são rejeitadas com a string `import_error`. O seletor aceita `application/json` e `text/plain`; o conteúdo é validado independentemente do tipo MIME declarado.

**Critérios de aceitação:**
- Um backup válido é importado.
- Uma versão inválida ou desconhecida é rejeitada com `import_error`.
- O seletor aceita `application/json` e `text/plain`, e a validação depende do conteúdo, não do tipo MIME.

### FR-BKP-004 — Política de importação

**Prioridade:** P1

A primeira importação tem uma única política: **substituir**. O sistema apaga os dados operacionais e as preferências existentes e escreve os do backup, numa transação. O utilizador confirma depois de ver um resumo do que será substituído.

**Fundir** fica para P2/P3 (decisão D-006): sem sincronização entre dispositivos, exigiria tombstones e regras de conflito que o produto ainda não precisa.

**Critérios de aceitação:**
- O utilizador vê o resumo antes de confirmar.
- A substituição é atómica: ou entra tudo, ou não entra nada.
- Cancelar não altera os dados existentes.
- Não existe opção de fundir nesta versão.

### FR-BKP-005 — Proteção contra falhas

**Prioridade:** P1

Um ficheiro inválido ou incompatível não deverá provocar a perda dos dados existentes.

**Critérios de aceitação:**
- Uma falha a meio deixa os dados anteriores intactos.
- Os dados restaurados são confirmados antes de os alarmes serem reconstruídos.
- Uma falha na reconstrução mantém os dados restaurados e devolve `schedule_error` sem reverter nem repetir automaticamente.

A importação é executada numa transação e confirma antes de `schedule.rescheduleAll()` correr.

### FR-BKP-006 — Verificação de integridade

**Prioridade:** P1

O sistema deverá verificar se os registos importados possuem identificadores, URLs e campos obrigatórios válidos. A validação de URL aceita qualquer URL absoluto `http` ou `https` com host e rejeita um URL acima de 64 KiB em bytes UTF-8 com `invalid_document`; a allow-list de captura não é aplicada na importação, para que um backup mantenha links que o utilizador já confirmou.

**Critérios de aceitação:**
- Campos obrigatórios em falta ou referências pendentes rejeitam o ficheiro.
- Nenhum dado parcial é escrito.
- Um URL fora da allow-list atual é aceite quando é um URL absoluto `http(s)` com host.
- Um URL sem host ou acima de 64 KiB em bytes UTF-8 rejeita o ficheiro com `invalid_document`.

### FR-BKP-007 — Corrupção da base de dados local

**Prioridade:** P0

Quando a base de dados dos itens não abre, a aplicação não a pode apagar em silêncio.

**Regra:** a recuperação é acionada por uma falha ao abrir ou migrar a base de dados, ou por `SQLITE_CORRUPT`/`SQLITE_NOTADB` numa consulta; um erro de consulta normal é mostrado como erro de operação, não como corrupção. O MVP não corre `PRAGMA quick_check` em cada arranque. Uma falha temporária ao abrir não é corrupção, mesmo quando surge durante uma migração: armazenamento cheio, erro de E/S, ficheiro que não pode ser aberto ou está bloqueado, só de leitura ou com acesso negado, e falta de memória. Mostra que não foi possível abrir os dados, sem dizer que o ficheiro está danificado, e oferece apenas tentar novamente. Nas outras falhas, mostrar um ecrã de recuperação com duas ações: tentar abrir o mesmo ficheiro novamente e apagar os dados locais. Apagar remove a base de dados e as preferências e devolve a aplicação ao primeiro arranque; é destrutivo e exige confirmação explícita. O ficheiro corrompido é mantido até essa confirmação. No MVP, restaurar um backup exportado é o caminho de recuperação P1. A reparação no local e o restauro automático estão fora do âmbito do MVP.

**Critérios de aceitação:**
- Uma base de dados corrompida mostra o ecrã de recuperação em vez de uma lista vazia.
- Tentar novamente reabre o mesmo ficheiro e não apaga nada.
- Uma falha temporária ao abrir oferece tentar novamente e nenhuma forma de apagar os dados, e uma confirmação de eliminação deixada aberta não remove nada enquanto a falha for temporária.
- Apagar exige uma segunda confirmação explícita.
- Cancelar a eliminação mantém o ficheiro e o ecrã.
- Apagar remove a base de dados e as preferências e devolve a aplicação ao primeiro arranque.
- A aplicação nunca declara sucesso depois de falhar a abertura ou a eliminação da base de dados.

### FR-BKP-008 — Backup na nuvem

**Prioridade:** P3

O sistema poderá permitir exportar ou sincronizar backups com o Google Drive, mediante autorização.

### FR-BKP-009 — Backup encriptado

**Prioridade:** P2

O sistema poderá oferecer uma exportação opcional protegida por password. O documento desencriptado é o mesmo backup JSON; o envelope encriptado não faz parte do `schemaVersion` 1 e não é aceite pelo importador do MVP.

**Critérios de aceitação:**
- O utilizador pode exportar com ou sem password.
- A password nunca é guardada e não pode ser recuperada pela aplicação.
- Sem a password correta, o ficheiro não pode ser importado.
- Perder a password significa perder esse backup.

---

## 5.8. Integração com o Spotify

### FR-SPT-001 — Deteção de links Spotify

**Prioridade:** P3

O sistema deverá identificar links Spotify reconhecidos e classificá-los, quando possível, como música, álbum ou playlist.

### FR-SPT-002 — Consulta de metadados

**Prioridade:** P3

A aplicação poderá obter:
- Título.
- Artista.
- Nome do álbum.
- Ano ou data de lançamento.
- Capa.
- Duração, quando aplicável.
- Identificador externo.

### FR-SPT-003 — Fallback

**Prioridade:** P3

Se a API estiver indisponível, o utilizador deverá continuar a poder guardar o link manualmente.

### FR-SPT-004 — Armazenamento dos metadados

**Prioridade:** P3

Os metadados obtidos deverão ser armazenados localmente para permitir a consulta posterior sem depender de novas chamadas à API.

### FR-SPT-005 — Autenticação e permissões

**Prioridade:** P3

A integração deverá utilizar os mecanismos de autenticação e as permissões permitidas pelo Spotify para as funcionalidades escolhidas.

---

## 5.9. Integração com o Google Drive

### FR-GDR-001 — Autorização

**Prioridade:** P3

O utilizador deverá autorizar explicitamente o acesso necessário à conta Google.

### FR-GDR-002 — Backup manual

**Prioridade:** P3

O utilizador poderá enviar um backup para o Drive e selecionar um backup para recuperar.

### FR-GDR-003 — Backup automático

**Prioridade:** P3

A aplicação poderá executar backups automáticos segundo uma frequência configurável.

### FR-GDR-004 — Falhas de sincronização

**Prioridade:** P3

A aplicação deverá comunicar erros de rede, autenticação ou armazenamento remoto, sem eliminar os dados locais.

A sincronização automática bidirecional não faz parte do âmbito inicial e exigirá requisitos próprios de resolução de conflitos.

---

# 6. Regras de negócio

Esta secção define o comportamento que deve permanecer consistente independentemente da interface ou da implementação técnica.

## BR-001 — Identidade do item

Cada item tem um identificador estável. O URL não será utilizado como chave primária.

## BR-002 — Persistência antes do agendamento

O item e o lembrete são persistidos na mesma transação antes de a aplicação comunicar sucesso. Se qualquer parte falhar, nenhum dos dois fica guardado.

O sistema deverá depois programar a notificação e manter informação suficiente para recuperar o agendamento caso ocorra uma falha.

## BR-003 — Uma ocorrência efetiva

Cada item tem no máximo uma ocorrência efetiva. A ocorrência adiada e a ocorrência regular seguinte nunca coexistem: a que chegar primeiro substitui a outra. Decisão: [ADR 0002](./adr/0002-derived-occurrences.md).

## BR-004 — Alteração temporal

Qualquer alteração à data, hora ou recorrência deverá invalidar ou substituir o agendamento anterior.

## BR-005 — Lembrete único

Um item sem recorrência não deverá criar uma nova ocorrência após a conclusão.

## BR-006 — Lembrete recorrente

Um item recorrente avança para a ocorrência seguinte segundo a regra configurada.

No MVP, a única política de avanço é **Calendário fixo**: a próxima ocorrência existe quer a atual seja concluída ou não. **Após conclusão** é P2 e não é oferecida no MVP.

## BR-007 — Adiamento

Adiar uma ocorrência altera a data efetiva sem apagar o item nem alterar a regra de recorrência original.

Se a ocorrência regular seguinte chegar antes de a ocorrência adiada ser concluída, a regular substitui a adiada. Não ficam duas ocorrências pendentes.

## BR-008 — Eliminação

A eliminação de um item deverá cancelar os respetivos agendamentos e impedir a apresentação de novas notificações relacionadas com esse item.

## BR-009 — Arquivo

Um item arquivado permanece armazenado, mas não deverá produzir novas notificações.

## BR-010 — Disponibilidade offline

As operações locais não deverão depender de respostas de serviços externos.

## BR-011 — Backup independente

O backup não deverá depender diretamente do formato interno da base de dados.

## BR-012 — Importação segura

A importação deverá validar os dados e proteger os registos existentes contra erros parciais.

## BR-013 — Horário e fuso horário

O sistema distingue a data e a hora pretendidas pelo utilizador do instante absoluto utilizado para agendar.

A data e a hora de origem são **hora de parede local**; o instante absoluto é derivado. O cálculo usa a zona atual do dispositivo; o `zoneId` guardado é atualizado na mudança, preservando a hora local. Mudar de fuso não desloca a hora local da recorrência. Na primavera, uma hora inexistente passa para a primeira hora válida seguinte. No outono, uma hora ambígua usa a primeira ocorrência. Decisões: [ADR 0003](./adr/0003-wall-clock-recurrence.md) e [ADR 0007](./adr/0007-calculation-zone.md).

## BR-014 — Links externos

A aplicação guarda uma referência ao conteúdo; não garante que o serviço de origem continue disponível ou que o utilizador tenha acesso ao conteúdo.

## BR-015 — Erros de notificação

A impossibilidade de apresentar uma notificação não deverá ser tratada como eliminação ou conclusão do item.

---

# 7. Estados e ciclo de vida

## 7.1. Estados do item

A definição dos termos está no [`CONTEXT.pt.md`](../../CONTEXT.pt.md); esta tabela é a fonte do comportamento.

No MVP, um item está **Ativo** ou **Concluído**. **Eliminado** não é um estado guardado: é a ausência do registo.

| Estado | Descrição | Fase |
|---|---|---|
| Ativo | O item tem uma ocorrência efetiva e participa no ciclo de lembretes. | MVP |
| Concluído | O lembrete pontual foi concluído e não gera ocorrências futuras. | MVP |
| Sem lembrete | O item existe sem lembrete associado. O modelo admite-o; o MVP não cria este estado. | P1 |
| Suspenso | O item existe, mas não gera notificações temporariamente. | P1 |
| Arquivado | O item é conservado fora da lista operacional principal. | P1 |

A conclusão de uma ocorrência recorrente não conclui o item: a série continua ativa.

## 7.2. Estados de uma ocorrência

O MVP não guarda ocorrências como registos. Existe apenas a próxima ocorrência efetiva; o estado apresentado é derivado da data efetiva e da última ação. Decisão: [ADR 0002](./adr/0002-derived-occurrences.md).

| Estado | Descrição | Persistido? |
|---|---|---|
| Pendente | A data efetiva ainda não passou. | Derivado |
| Atrasada | A data efetiva passou sem conclusão e sem substituição pela ocorrência regular seguinte. | Derivado |
| Adiada | A ocorrência está pendente e a data efetiva foi deslocada. A regra não mudou. | Derivado da data efetiva |
| Concluída | O utilizador marcou a ocorrência como vivida. Atualiza a data da última conclusão; não cria um registo de histórico. | Ação |
| Perdida | A ocorrência foi substituída pela regular seguinte sem ação. Só é registada quando existir histórico. | P2 |

`Notificada`, `Cancelada` e `Ignorada` não são estados do MVP:
- **Notificada** é um evento de entrega, não observável com garantia.
- **Cancelada** é uma transição para eliminação ou substituição, não um estado guardado.
- **Ignorada** exige histórico para ser distinguida de uma ocorrência atrasada.

## 7.3. Transições principais

- **Ativo → Concluído**: concluir o lembrete pontual.
- **Ativo → Eliminado**: eliminar o item.
- **Pendente → Adiada**: adiar a ocorrência efetiva.
- **Pendente ou Atrasada → Concluída**: concluir a ocorrência. Se for recorrente, o item continua Ativo; se for pontual, passa a Concluído.
- **Pendente ou Atrasada → substituída**: a ocorrência regular seguinte chega e a anterior sem ação deixa de existir. Com histórico seria `Perdida`.
- **Suspenso ↔ Ativo** e **Arquivado ↔ Ativo**: P1.

As transições inválidas são impedidas. Concluir duas vezes a mesma ocorrência não cria duas ocorrências futuras.

---

# 8. Experiência de utilização e requisitos de interface

## 8.1. Princípios de UX

- Captura rápida.
- Hierarquia visual clara.
- Ações principais facilmente identificáveis.
- Consistência entre ecrãs.
- Feedback imediato após operações.
- Estados vazios úteis.
- Mensagens de erro compreensíveis.
- Acessibilidade e utilização confortável em ecrãs pequenos.

## 8.2. Ecrãs, estados e design

A fonte dos ecrãs, fluxos, estados visuais, navegação e regras de interação é a [UX Specification](./ux-specification.md). Os identificadores `SCR-*` são definidos e numerados apenas nesse documento (ADR 0001). O design system e os tokens vivem apenas em [design-brief.md](./design-brief.md).

O PRD não repete ecrãs, estados visuais nem componentes.

---

# 9. Modelo de dados conceptual

A fonte das entidades, chaves, invariantes e dados derivados é [data-model.md](./data-model.md). O PRD não repete o modelo de dados.

A regra que o modelo tem de respeitar está na secção 7: existe uma única ocorrência efetiva por item, as ocorrências não são guardadas como registos no MVP e o histórico está fora do MVP. Decisão: [ADR 0002](./adr/0002-derived-occurrences.md).

---

# 10. Requisitos não funcionais

## NFR-001 — Fiabilidade dos dados

A aplicação deverá persistir os registos antes de comunicar sucesso ao utilizador.

## NFR-002 — Consistência temporal

Os dados e os agendamentos deverão manter-se coerentes após operações de criação, edição, adiamento, conclusão e eliminação.

## NFR-003 — Funcionamento offline

A consulta e a gestão dos dados locais não deverão exigir conectividade.

## NFR-004 — Desempenho

Num dispositivo de referência definido em [`testing.md`](./testing.md) — Android de gama média de 2023 ou posterior, API 33+; o modelo exato está não verificado até ao 0.1.0:
- Arranque a frio até à lista interativa: ≤ 2 s.
- Guardar ou editar um item: ≤ 200 ms p95.
- Lista em scroll: 60 fps.
- Qualquer operação com mais de 100 ms mostra um estado de carregamento.
- Nenhuma operação de armazenamento bloqueia a interface.

## NFR-005 — Privacidade

Os dados deverão permanecer locais por defeito. Qualquer transferência para serviços externos deverá corresponder a uma funcionalidade explicitamente utilizada pelo utilizador.

## NFR-006 — Segurança

A aplicação deverá validar os dados importados e evitar a execução de conteúdos recebidos como se fossem código.

Os URLs serão tratados como dados, não como instruções executáveis.

## NFR-007 — Manutenibilidade

A lógica de recorrência, armazenamento, notificações e backup deverá estar separada da interface.

## NFR-008 — Compatibilidade

A aplicação funciona a partir da API 26 (Android 8.0). O `targetSdk` acompanha o estável mais recente na altura de implementar. Decisão: [ADR 0005](./adr/0005-native-kotlin-stack.md).

## NFR-009 — Acessibilidade

- Contraste mínimo de 4,5:1 para texto normal e 3:1 para texto grande.
- Alvos de toque com pelo menos 48 × 48 dp.
- TalkBack anuncia nome, estado e ação de cada controlo.
- As ações principais não dependem de gestos pouco evidentes.

## NFR-010 — Recuperação

A aplicação deverá conseguir reconstruir os agendamentos a partir dos dados persistidos quando os mecanismos do sistema os invalidarem.

## NFR-011 — Portabilidade

O backup deverá utilizar um formato versionado e independente do esquema interno da base de dados.

## NFR-012 — Evolução

As integrações externas deverão ser módulos opcionais, sem dependências obrigatórias na lógica central.

## NFR-013 — Consumo de recursos

A aplicação não faz polling. O trabalho em segundo plano limita-se a agendar, reagendar e recuperar ocorrências; não mantém atividade periódica constante.

## NFR-014 — Transparência

O sistema deverá comunicar claramente limitações de permissões, falhas de agendamento e erros de backup.

## NFR-015 — Capacidade local

O armazenamento local suporta 10 000 itens no dispositivo de referência. Um backup que exceda 5 MiB falha com `export_too_large` em vez de produzir um ficheiro parcial.

---

# 11. Arquitetura técnica

A fonte da arquitetura, das camadas, dos módulos e das costuras é [`ARCHITECTURE.md`](./ARCHITECTURE.md). As decisões difíceis de reverter vivem em [`adr/`](./adr/). O PRD não fixa a stack nem a organização interna.

A stack está escolhida no [ADR 0005](./adr/0005-native-kotlin-stack.md); a arquitetura e os módulos estão em [`ARCHITECTURE.md`](./ARCHITECTURE.md).

---

# 12. Estratégia de notificações

A fonte do mecanismo, do fluxo de agendamento e da recuperação é [`ARCHITECTURE.md`](./ARCHITECTURE.md), com a decisão de entrega aproximada em [ADR 0004](./adr/0004-approximate-notification-delivery.md).

O PRD fixa o comportamento: uma ocorrência efetiva por item, entrega aproximada com alvo de 15 minutos em condições normais e recuperação após reinício, mudança de hora, mudança de fuso, atualização da aplicação, importação e alteração de permissões.

---

# 13. Estratégia de backup

A fonte do formato do ficheiro, da compatibilidade entre versões e da importação é [`data-model.md`](./data-model.md) e [`api.md`](./api.md), com o contrato JSON versionado em `api/`.

O PRD fixa o comportamento: exportação P0; importação P1 só com **substituir**, atómica e precedida de validação e resumo; **fundir** fica para P2/P3 (D-006).

---

# 14. Segurança e privacidade

A fonte dos ativos, atores, fronteiras de confiança, ameaças e regras é [`security.md`](./security.md).

O PRD fixa o comportamento: a primeira versão não envia dados para um servidor próprio; as integrações externas são opcionais e usam as permissões mínimas; o backup pode conter dados pessoais e o utilizador escolhe o destino.

---

# 15. Plano de testes

A fonte da estratégia, dos tipos de teste, dos fixtures e do que deve ser coberto é [`testing.md`](./testing.md).

O PRD fixa o que não pode deixar de ser testado: cálculo de recorrências e do dia-âncora; hora de parede local e DST; uma ocorrência efetiva; adiar sem alterar a regra; concluir sem duplicar; validação e aviso de duplicados; recuperação de agendamentos; exportação e importação atómica; permissões; e os fluxos principais num dispositivo real.

---

# 16. Plano de desenvolvimento

A fonte das fases, marcos, issues e critérios de entrega é [`process.md`](./process.md) e o issue tracker. O PRD não fixa a ordem de implementação nem a stack.

O backlog corta fatias verticais por risco: primeiro a fundação que compila, testa e instala; depois a captura, persistência e backup; depois o tempo e as notificações; depois a partilha; por fim a consolidação do MVP. Pesquisa, arquivo, mensal e personalizado não bloqueiam o MVP.

---

# 17. Critérios de conclusão do MVP

O MVP será considerado concluído quando:

- [ ] É possível guardar links manualmente.
- [ ] A aplicação recebe links através da partilha Android.
- [ ] Os URLs são validados.
- [ ] Um URL já guardado produz um aviso não bloqueante.
- [ ] Um link fora dos serviços suportados é confirmado antes de guardar.
- [ ] É possível definir data e hora; não há criação sem data.
- [ ] É possível definir recorrência diária e semanal.
- [ ] É possível alterar a data, a hora e a recorrência de um item existente.
- [ ] Os itens podem ser listados, consultados, editados e eliminados.
- [ ] A notificação mostra o título ou o URL e abre o registo correto.
- [ ] É possível adiar a ocorrência efetiva sem alterar a regra.
- [ ] É possível concluir uma ocorrência; um lembrete pontual termina e um recorrente mantém a próxima ocorrência regular.
- [ ] Existe no máximo uma ocorrência efetiva por item; adiada e regular nunca coexistem.
- [ ] Os lembretes são agendados através de `AlarmManager.setAndAllowWhileIdle()`, com entrega aproximada e sem prometer o minuto.
- [ ] Os agendamentos são atualizados quando os dados temporais mudam, incluindo mudanças de fuso e de hora legal.
- [ ] A recuperação de agendamentos foi testada.
- [ ] As limitações de permissões são comunicadas.
- [ ] É possível exportar os dados para JSON, escolhendo o destino.
- [ ] Uma exportação falhada devolve `export_error` e nunca declara sucesso.
- [ ] Uma base de dados local corrompida oferece nova tentativa e exige confirmação explícita antes de apagar.
- [ ] Texto partilhado sem URL preenche o campo Link e mostra `invalid_url`.
- [ ] Editar um link para um URL existente mostra o aviso de duplicado não bloqueante.
- [ ] Uma escrita direta de exportação que falhe não deixa ficheiro parcial, ou avisa que pode ter ficado um.
- [ ] Um link manual acima de 64 KiB mostra `invalid_url` e não é guardado.
- [ ] A eliminação de recuperação confirmada remove a base de dados e as preferências e devolve ao primeiro arranque.
- [ ] Os identificadores mantêm-se estáveis após edição e backup.
- [ ] Os dados persistem após fechar e reabrir a aplicação.
- [ ] A aplicação funciona offline para as operações essenciais.
- [ ] O MVP não guarda histórico de ocorrências.
- [ ] Os fluxos principais foram testados num dispositivo real.
- [ ] Os requisitos P0 têm testes de aceitação aprovados.

---

# 18. Decisões de produto

As decisões fechadas não voltam a ser questões em aberto. Uma alteração exige um novo ADR ou uma revisão explícita deste PRD.

| ID | Decisão | Onde está registada |
|---|---|---|
| D-001 | No MVP, a política de avanço é **Calendário fixo**. **Após conclusão** é P2. | Secção 5.2, BR-006 |
| D-002 | **Ignorar** é P2 e não existe no MVP; sem histórico não produz um estado distinto de atrasar. | Secção 5.3, 7.2 |
| D-003 | A entrega de notificações é aproximada, com alvo de 15 minutos em condições normais; não há janela garantida nem alarmes exatos no MVP. | FR-NOT-001, ADR 0004 |
| D-004 | Duplicados são permitidos com aviso não bloqueante. A comparação é conservadora e a deteção é P0. | FR-CAP-006 |
| D-005 | A recorrência mensal preserva o dia-âncora: 31 → último dia do mês curto → 31. | FR-SCH-005 |
| D-006 | A importação P1 só **substitui**, numa transação. **Fundir** fica para P2/P3. | FR-BKP-004 |
| D-007 | Versão mínima do Android: API 26 (Android 8.0); o `targetSdk` acompanha o estável mais recente. | ADR 0005, NFR-008 |
| D-008 | O MVP não guarda histórico de ocorrências. | FR-OCC-004, secção 7.2 |
| D-009 | Tags e favoritos são P2. | Secção 4.2 |
| D-010 | A primeira distribuição é pessoal (instalação direta); a publicação pública fica para depois. | `PRODUCT.md`, fase de arquitetura |
| D-011 | A recorrência é hora de parede local; o cálculo usa a zona atual do dispositivo e mudar de fuso não desloca a hora. DST: hora inexistente passa à seguinte; ambígua usa a primeira. | BR-013, ADR 0003, ADR 0007 |
| D-012 | Adiar desloca apenas a ocorrência efetiva; a regra não muda e não coexistem duas ocorrências. | FR-OCC-001, ADR 0002 |
| D-013 | As ocorrências não são guardadas como registos no MVP; o estado é derivado. | Secção 7.2, ADR 0002 |
| D-014 | No MVP, todo o item criado tem data; não há criação de item sem lembrete. | FR-CAP-001, `CONTEXT.pt.md` |
| D-015 | A licença é **AGPL-3.0-or-later**. O MVP é de uso pessoal; a distribuição pública segue a mesma licença. | `README.md`, `LICENSE`, `docs/process.md` |
| D-016 | A extração da partilha prefere `EXTRA_TEXT`, recorre ao `EXTRA_HTML_TEXT` descodificado, retira o primeiro URL `http(s)`, remove a pontuação final e para aos 64 KiB. | FR-CAP-003 |
| D-017 | A exportação valida o documento inteiro, escreve um ficheiro temporário, copia-o para o URI escolhido e elimina o temporário; uma escrita falhada do temporário deixa o destino intacto, uma cópia falhada devolve `export_error` e nunca declara sucesso, e falhas da plataforma são mapeadas para erros, com escrita direta quando não há temporário. | FR-BKP-001 |
| D-018 | A importação confirma primeiro os dados restaurados e só depois reconstrói os alarmes; uma falha na reconstrução mantém os dados e devolve `schedule_error` sem reverter nem repetir automaticamente. | FR-BKP-005 |
| D-019 | Uma base de dados de itens corrompida mostra um ecrã de recuperação com nova tentativa e eliminação destrutiva confirmada; o ficheiro é mantido até à confirmação, e restaurar um backup é o caminho de recuperação P1. | FR-BKP-007 |
| D-020 | O racional da notificação é mostrado quando o primeiro lembrete é criado, antes de `POST_NOTIFICATIONS`; o canal é `reminders` com importância predefinida, privado no ecrã bloqueado, e não é pedida permissão de alarmes exatos. | FR-NOT-006 |
| D-021 | A allow-list de serviços musicais é consultiva: um host desconhecido exige confirmação explícita, e um caminho de navegação apenas avisa; nada é rejeitado nem guardado em silêncio. | FR-CAP-007 |
| D-022 | Texto partilhado sem URL preenche o campo Link com o texto recebido e mostra `invalid_url`; o utilizador pode corrigi-lo. | FR-CAP-003 |
| D-023 | A confirmação de host desconhecido é pedida sempre; não é memorizada entre links ou sessões. | FR-CAP-007 |
| D-024 | A allow-list inclui os hosts antigos da Apple Music `itunes.apple.com` e os seus subdomínios. | FR-CAP-007 |
| D-025 | Só os hosts fixos de país da Amazon Music listados no FR-CAP-007 são tratados como Amazon Music; o prefixo `music.amazon.` sozinho não corresponde, e outros hosts da Amazon, incluindo `amazon.com/music/...`, exigem confirmação. | FR-CAP-007 |
| D-026 | Se a escrita direta da exportação falhar, o ficheiro parcial no destino só é eliminado depois de o destino ser aberto; se a abertura falhar, um backup existente fica intacto, e se a eliminação também falhar, `export_error` avisa que pode ter ficado um ficheiro parcial. | FR-BKP-001 |
| D-027 | A eliminação de recuperação remove a base de dados e as preferências e devolve a aplicação ao primeiro arranque. | FR-BKP-007 |
| D-028 | O aviso de duplicado não bloqueante também se aplica quando uma edição altera o link para um URL equivalente. | FR-CAP-006 |
| D-029 | O campo Link manual tem o limite de 64 KiB; acima disso mostra `invalid_url` e não guarda. | FR-CAP-001 |
| D-030 | O pacote da aplicação é `io.github.creativedean.riffs`, fixo antes da primeira release. | `ARCHITECTURE.md`, `configuration.md` |
| D-031 | Guardar um lembrete abre o ecrã de detalhe. | FR-CAP-001, SCR-002 |
| D-032 | O seletor de exportação sugere `riffs-AAAA-MM-DD-HHmm.json`, com a hora local do dispositivo. | FR-BKP-002 |
| D-033 | A exportação declara `application/json`; a importação aceita `application/json` e `text/plain`, validando o conteúdo independentemente do MIME. | FR-BKP-002, FR-BKP-003 |
| D-034 | A importação aceita qualquer URL absoluto `http(s)`; a allow-list de captura não é aplicada ao conteúdo do backup. | FR-BKP-006 |
| D-035 | O MVP não envia notificação de recuperação quando a entrega é atrasada ou falhada; a ocorrência fica atrasada na abertura seguinte. Um resumo de recuperação é P1. | FR-NOT-001 |
| D-036 | Até a importação chegar em 0.2.0, as migrações Room são apenas aditivas; uma migração destrutiva bloqueia a release. | `data-model.md`, `process.md` |
| D-037 | A importação rejeita um URL sem host ou acima de 64 KiB em bytes UTF-8 com `invalid_document`, além de validar um URL absoluto `http(s)`. | FR-BKP-006 |
| D-038 | Um item pontual concluído não tem ação «Rever» no MVP; o utilizador cria um novo item. «Rever» é P1. | FR-OCC-002, SCR-005 |
| D-039 | A recuperação é acionada por falha de abertura ou migração e por `SQLITE_CORRUPT`/`SQLITE_NOTADB`; sem `quick_check` em cada arranque. Uma falha temporária ao abrir oferece apenas tentar novamente, nunca apagar. | FR-BKP-007 |
| D-040 | O backup encriptado é P2 e opcional; o MVP e o P1 exportam JSON não encriptado, e a password nunca é guardada. | FR-BKP-009, `security.md` |
| D-041 | A distribuição pública usa GitHub Releases com APK assinado e tag do código-fonte; o `PRIVACY.md` é publicado antes, e as lojas exigem uma nova decisão. | `process.md` |
| D-042 | O calendário é P1 e conta apenas ocorrências efetivas; as datas regulares semanais são previstas como previsão, nunca guardadas nem agendadas, as recorrências diárias são resumidas, e a vista cobre o mês atual e os onze seguintes. | FR-MGT-010, SCR-016 |

---

# 19. Rastreabilidade

Os identificadores são estáveis, únicos e nunca reutilizados. O registo de prefixos, faixas e donos vive em [`traceability.md`](./traceability.md).

Regras:
- Um requisito tem um `FR-*`; uma regra de negócio tem um `BR-*`.
- Um ecrã tem um `SCR-*` definido apenas na UX Specification.
- Uma decisão arquitetural tem um ADR numerado em `docs/adr/`.
- Uma issue ou teste cita o requisito que verifica; não inventa um identificador novo para o mesmo requisito.
- Um identificador removido não é reaproveitado.

A rastreabilidade permite responder: qual o requisito que originou a funcionalidade, onde está representada no design, onde foi implementada, como é testada e o que falta implementar.

---

# 20. Referências técnicas

- Android Developers — Receber dados de outras aplicações: https://developer.android.com/training/sharing/receive
- Android Developers — Criar notificações: https://developer.android.com/develop/ui/compose/notifications/create-notification
- Android Developers — Agendar alarmes: https://developer.android.com/develop/background-work/services/alarms
- Android Developers — WorkManager: https://developer.android.com/topic/libraries/architecture/workmanager
- Android Developers — Room: https://developer.android.com/training/data-storage/room
- Android Developers — Acesso a documentos e ficheiros: https://developer.android.com/training/data-storage/shared/documents-files
- Spotify for Developers — Web API: https://developer.spotify.com/documentation/web-api/

---

# 21. Conclusão

O Riffs deverá ser desenvolvido como uma aplicação Android local-first, centrada na captura rápida de conteúdos musicais e na sua revisitação através de lembretes.

A primeira versão concentra-se na persistência local, na captura por partilha, na recorrência diária e semanal em calendário fixo, nas notificações aproximadas, no adiar e concluir, e no backup JSON. Ficam fora do MVP a recorrência mensal e personalizada, a recorrência após conclusão, a importação (substituir é P1; fundir é P2/P3), a pesquisa, o arquivo, a suspensão, o histórico, as tags e as integrações externas.

As decisões de produto estão fechadas na secção 18. O sucesso do produto dependerá menos da quantidade de funcionalidades e mais da capacidade de tornar o processo de guardar e revisitar música simples, fiável e previsível.

A stack, a arquitetura, o modelo de dados e o contrato do backup são definidos antes do código.
