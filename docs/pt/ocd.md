# OCD — Descrição do Conceito Operacional

> [English](../ocd.md)

## Aplicação Android para Revisitação Musical

**Nome do projeto:** Riffs
**Tipo de documento:** Descrição do Conceito Operacional (OCD)
**Fonte dos requisitos:** [PRD](./prd.md) — requisitos e decisões fechadas
**Termos:** [`CONTEXT.pt.md`](../../CONTEXT.pt.md)
**Plataforma:** Android
**Público-alvo:** utilizador individual

---

# 1. Introdução

## 1.1. Objetivo do documento

Este documento descreve o conceito operacional de uma aplicação Android destinada a guardar referências de músicas, álbuns e outros conteúdos musicais, permitindo definir quando e com que frequência esses conteúdos devem regressar à atenção do utilizador.

O documento estabelece a visão do produto, os seus objetivos, o ambiente de utilização, as capacidades esperadas, os principais fluxos operacionais, as restrições e a evolução prevista.

Pretende servir de base para:

- Definir e validar o âmbito do projeto.
- Desenhar os fluxos de utilização e as interfaces no Figma.
- Identificar os requisitos funcionais e não funcionais.
- Selecionar a arquitetura e as tecnologias de implementação.
- Planear o desenvolvimento por fases.
- Definir critérios de aceitação e de teste.
- Evitar decisões prematuras que dificultem a evolução da aplicação.

Este documento descreve **como o sistema é utilizado em operação**: modos, cenários, interfaces externas, riscos e ambiente de suporte. Não repete requisitos, regras de negócio, estados, ecrãs nem arquitetura: esses assuntos vivem no [PRD](./prd.md), [`CONTEXT.pt.md`](../../CONTEXT.pt.md), [UX Specification](./ux-specification.md) e [`ARCHITECTURE.md`](./ARCHITECTURE.md).

## 1.2. Contexto do projeto

O consumo de música ocorre frequentemente através de plataformas digitais, como o Spotify, nas quais o utilizador encontra músicas e álbuns que gostaria de voltar a ouvir no futuro.

No entanto, guardar um conteúdo não garante que este volte a ser descoberto. Os links podem ficar dispersos por conversas, notas, listas ou aplicações distintas, sem uma forma consistente de determinar quando devem ser revisitados.

A aplicação pretende resolver este problema através de um sistema pessoal de memória musical baseado em links e lembretes temporais.

O utilizador poderá guardar um conteúdo no momento em que o descobre e confiar na aplicação para o relembrar numa data posterior, segundo as suas preferências.

## 1.3. Conceito central

O sistema baseia-se em três operações fundamentais:

1. **Capturar:** guardar um link de forma rápida, incluindo através do menu de partilha do Android.
2. **Programar:** definir uma data de retorno e, opcionalmente, uma regra de recorrência.
3. **Revisitar:** receber uma notificação que permita regressar ao conteúdo original.

Estas três operações constituem o ciclo operacional principal da aplicação.

## 1.4. Terminologia

Os termos do domínio vivem no [`CONTEXT.pt.md`](../../CONTEXT.pt.md). O OCD usa esses termos exatamente e não mantém definições próprias.

---

# 2. Âmbito do sistema

## 2.1. Capacidades incluídas

A primeira versão (MVP) permite:

- Guardar links manualmente.
- Receber links através do mecanismo de partilha do Android.
- Validar links e avisar quando o URL já existe.
- Definir data e hora para o lembrete.
- Configurar recorrência diária ou semanal em **Calendário fixo**.
- Consultar todos os itens e respetivos agendamentos.
- Editar e eliminar registos.
- Concluir e adiar ocorrências.
- Receber notificações locais aproximadas.
- Exportar dados para um ficheiro de backup.
- Recuperar agendamentos após reinício ou alteração do sistema.

Ficam fora do MVP e entram nas fases seguintes:

- Título, tipo de conteúdo e notas (P1).
- Pesquisa, filtros e arquivo (P1).
- Importação de backup, só com substituição (P1).
- Recorrência mensal e intervalo personalizado (P1).
- Recorrência após conclusão (P2).
- Histórico de ocorrências e tags (P2).
- Importação com fusão (P2).

## 2.2. Capacidades futuras

As seguintes capacidades ficam previstas para fases posteriores:

- Integração com a Spotify Web API.
- Obtenção automática de metadados musicais.
- Apresentação visual de capas e informações dos conteúdos.
- Galeria musical pesquisável.
- Integração com a Google Drive API.
- Backup automático na nuvem.
- Sincronização entre dispositivos.
- Estatísticas de revisitação e histórico avançado.
- Importação de várias referências em simultâneo.
- Regras avançadas de recorrência.

## 2.3. Fora do âmbito inicial

A aplicação não pretende, na primeira versão:

- Substituir o Spotify ou outro serviço de streaming.
- Alojar ou distribuir ficheiros de áudio.
- Reproduzir música diretamente.
- Construir uma rede social musical.
- Disponibilizar contas públicas ou perfis sociais.
- Exigir uma conta remota para as operações básicas.
- Depender de um servidor próprio para agendar lembretes.
- Garantir que um serviço externo mantém permanentemente os links guardados acessíveis.

A reprodução dos conteúdos deverá ocorrer na aplicação ou serviço de origem, através do link armazenado.

---

# 3. Situação atual e problema a resolver

## 3.1. Situação atual

O utilizador descobre conteúdos musicais através de diferentes aplicações e pretende preservá-los para utilização futura.

As soluções genéricas de notas, favoritos e tarefas podem guardar links, mas não estão necessariamente organizadas em torno da revisitação periódica de conteúdos musicais.

O problema principal não é guardar informação, mas sim criar um mecanismo de retorno consistente e com pouca fricção.

## 3.2. Problemas identificados

- Os links guardados podem ser esquecidos.
- Os conteúdos ficam dispersos por vários serviços.
- A revisitação depende da memória do utilizador.
- As soluções genéricas exigem passos desnecessários para um registo simples.
- A recorrência personalizada nem sempre se adapta ao comportamento pretendido.
- O utilizador pode perder os seus registos quando muda de dispositivo ou reinstala uma aplicação.

## 3.3. Necessidade operacional

O sistema deve permitir guardar um conteúdo no momento da descoberta, sem obrigar o utilizador a organizar todos os seus detalhes imediatamente.

Deve depois gerir os dados e os lembretes de forma autónoma, notificando o utilizador quando for apropriado.

A aplicação deverá manter esta capacidade mesmo quando não existe ligação à Internet, com exceção de eventuais funções que dependam de serviços externos.

---

# 4. Objetivos e resultados esperados

## 4.1. Objetivo principal

Criar uma ferramenta pessoal que permita recuperar conteúdos musicais ao longo do tempo através de lembretes configuráveis e de um fluxo de utilização simples.

## 4.2. Objetivos específicos

**O1 — Captura rápida**

Reduzir o esforço necessário para guardar um link encontrado noutra aplicação.

**O2 — Controlo temporal**

Permitir definir quando um conteúdo deve voltar a ser apresentado, incluindo regras de repetição.

**O3 — Fiabilidade operacional**

Manter os registos guardados e gerir corretamente os agendamentos, incluindo depois de reiniciar o dispositivo ou alterar um lembrete.

**O4 — Organização**

Permitir visualizar, pesquisar, editar, concluir, arquivar e eliminar os registos.

**O5 — Portabilidade**

Permitir exportar e recuperar os dados através de um formato independente do armazenamento interno da aplicação.

**O6 — Privacidade**

Manter os dados pessoais localmente por defeito, sem exigir a criação de uma conta.

**O7 — Evolução**

Preparar o sistema para integrações futuras sem tornar essas integrações obrigatórias para o seu funcionamento essencial.

## 4.3. Indicadores de sucesso

O projeto será considerado bem-sucedido quando:

- Um link puder ser guardado através da partilha em até três toques a partir da folha de partilha.
- Um item puder ser criado, editado e eliminado sem perda de consistência.
- Os lembretes ativos forem apresentados com título ou URL, data efetiva e estado.
- Os agendamentos forem atualizados quando as respetivas regras mudarem.
- A aplicação recuperar os lembretes após os eventos do sistema que possam afetar o agendamento.
- O utilizador conseguir exportar os seus dados; a importação entra na P1.
- A aplicação funcionar sem Internet para as funcionalidades essenciais.
- As tarefas principais puderem ser realizadas sem consultar instruções externas.

Os objetivos quantitativos de tempo, taxa de sucesso e atraso de entrega vivem no [PRD](./prd.md), secções 2.2, 5.5 e 10.

---

# 5. Utilizadores e partes interessadas

## 5.1. Utilizador principal

A aplicação destina-se inicialmente a um único utilizador, responsável pela criação, organização, consulta e gestão dos próprios registos.

O utilizador tem familiaridade com aplicações móveis e pretende minimizar o esforço envolvido na captura de conteúdos.

Não deve ser necessário possuir conhecimentos técnicos para operar a aplicação.

## 5.2. Responsabilidades do utilizador

O utilizador é responsável por:

- Selecionar os links a guardar.
- Definir as datas e as regras de recorrência.
- Gerir os lembretes.
- Conceder as permissões necessárias às funcionalidades escolhidas.
- Criar e guardar backups.
- Verificar se os links continuam disponíveis nos respetivos serviços de origem.

## 5.3. Sistemas externos envolvidos

Os principais sistemas externos são:

- Sistema operativo Android.
- Aplicações que partilham links.
- Serviço de notificações do Android.
- Fornecedor de armazenamento de ficheiros.
- Spotify, numa fase futura.
- Google Drive, numa fase futura.

---

# 6. Ambiente operacional

## 6.1. Ambiente principal

A aplicação funcionará num dispositivo Android, com armazenamento local e acesso às funcionalidades do sistema operativo.

A utilização normal deverá ser possível:

- Com ligação à Internet.
- Sem ligação à Internet.
- Com a aplicação em primeiro plano.
- Com a aplicação em segundo plano.
- Após o encerramento da aplicação.
- Após o reinício do dispositivo, depois da recuperação dos agendamentos aplicáveis.

A entrega de notificações está sujeita às permissões concedidas, às definições do dispositivo e às restrições impostas pelo Android.

## 6.2. Requisitos do ambiente

O ambiente deverá disponibilizar:

- Android 8.0 (API 26) ou mais recente.
- Armazenamento local para 10 000 itens.
- Suporte para intents de partilha.
- Suporte para notificações locais.
- Um mecanismo para selecionar ficheiros destinados a backup e recuperação.

A versão mínima é a API 26 (Android 8.0); o `targetSdk` acompanha o estável mais recente. Decisão: [ADR 0005](./adr/0005-native-kotlin-stack.md).

## 6.3. Restrições ambientais

A aplicação deverá ter em conta:

- Restrições de execução em segundo plano.
- Permissões de notificação.
- Restrições de bateria.
- Alterações de fuso horário.
- Mudanças da hora do sistema.
- Reinícios do dispositivo.
- Atualizações da aplicação.
- Revogação de permissões.
- Indisponibilidade de aplicações ou serviços externos.

---

# 7. Descrição do sistema

## 7.1. Visão geral

A aplicação será uma ferramenta pessoal de gestão temporal de conteúdos musicais.

O sistema recebe referências, armazena os dados localmente, calcula as próximas ocorrências e solicita ao Android a programação das notificações.

Quando uma ocorrência chega à data prevista, o Android apresenta a notificação. O utilizador pode abrir o conteúdo, adiar o lembrete ou executar outra ação disponibilizada pela aplicação.

A aplicação manterá uma distinção entre os dados permanentes de um item e o seu estado operacional de agendamento.

## 7.2. Elementos funcionais

### A. Interface de utilizador

Responsável por apresentar listas, formulários, detalhes, configurações e notificações internas.

### B. Módulo de captura

Recebe links inseridos manualmente ou partilhados por outras aplicações.

### C. Módulo de gestão de itens

Cria, atualiza, consulta, arquiva e elimina registos.

### D. Módulo de recorrência

Interpreta as regras de repetição e calcula as próximas ocorrências.

### E. Módulo de notificações

Agenda, atualiza e cancela os lembretes no sistema operativo.

### F. Módulo de armazenamento

Mantém a informação persistente dos itens, das regras e do estado da aplicação.

### G. Módulo de backup

Exporta e importa os dados utilizando um formato portátil.

### H. Módulo de integrações

Fica reservado para a consulta de metadados do Spotify e a utilização de serviços de armazenamento na nuvem.

## 7.3. Fluxo geral de informação

```text
Origem do link
    |
    v
Captura manual ou partilha Android
    |
    v
Validação e pré-preenchimento
    |
    v
Criação ou edição do item
    |
    v
Validação dos dados e da recorrência
    |
    v
Armazenamento local
    |
    v
Cálculo da próxima ocorrência
    |
    v
Agendamento no Android
    |
    v
Notificação na data prevista
    |
    v
Ação do utilizador
    |
    +----> Abrir conteúdo
    |
    +----> Adiar
    |
    +----> Concluir ou arquivar
    |
    +----> Continuar com a próxima ocorrência
```

O diagrama representa o fluxo conceptual, não uma decisão definitiva sobre a implementação técnica.

---

# 8. Modos de operação

## 8.1. Modo de captura

A aplicação recebe um link ou permite a sua introdução manual.

O sistema prepara os dados e solicita ao utilizador a confirmação do conteúdo e das definições do lembrete.

## 8.2. Modo de gestão

O utilizador consulta os itens guardados e executa operações de criação, edição, pesquisa, eliminação ou arquivo.

## 8.3. Modo de espera

A aplicação não precisa de permanecer aberta.

Os dados mantêm-se armazenados localmente e os lembretes são geridos através dos mecanismos de agendamento do Android.

## 8.4. Modo de notificação

O sistema operativo apresenta um lembrete na data programada, se as condições e permissões necessárias o permitirem.

A notificação deve permitir identificar o item e aceder ao respetivo registo.

## 8.5. Modo offline

A aplicação permite consultar e gerir dados existentes sem ligação à Internet.

A captura de links também poderá funcionar offline, desde que os dados necessários já estejam disponíveis. A obtenção de metadados externos e as operações de sincronização ficam indisponíveis até existir conectividade.

## 8.6. Modo de backup e recuperação

No MVP, o utilizador pode exportar os dados para um ficheiro. A importação de um backup existente é P1 e não faz parte do MVP.

A aplicação valida o ficheiro antes de executar alterações aos dados atuais.

## 8.7. Modo de operação degradada

Quando uma permissão está desativada, um serviço externo está indisponível ou uma operação falha, a aplicação deverá conservar os dados que já foram guardados e comunicar claramente a limitação.

A indisponibilidade de notificações ou de serviços externos não deverá provocar a perda dos registos locais.

---

# 9. Capacidades operacionais

As capacidades, regras de negócio, estados e critérios de aceitação vivem no [PRD](./prd.md), secções 5 a 7. Esta secção descreve o comportamento operacional que liga essas capacidades.

## 9.1. Ciclo operacional

1. **Captura:** o utilizador introduz um link ou recebe-o por partilha Android.
2. **Validação:** o link é validado; um URL já guardado gera um aviso, não um bloqueio.
3. **Persistência:** o item e a regra são guardados antes de a aplicação comunicar sucesso.
4. **Cálculo:** a ocorrência efetiva é calculada na hora de parede local.
5. **Agendamento:** o Android é instruído a entregar uma notificação aproximada.
6. **Ação:** abrir, adiar, concluir, editar ou eliminar.
7. **Recuperação:** reinício, mudança de hora ou fuso, atualização, importação ou alteração de permissões reconstroem o agendamento.

## 9.2. Regras operacionais

- Existe no máximo uma ocorrência efetiva por item; a adiada e a regular nunca coexistem.
- No MVP, a política é **Calendário fixo**; concluir não cria uma segunda ocorrência.
- A recorrência é hora de parede local; mudar de fuso não desloca a hora. Na primavera, a hora inexistente passa à seguinte; no outono, a ambígua usa a primeira.
- A entrega é aproximada e não promete o minuto.
- O MVP não guarda histórico; os estados da ocorrência são derivados.
- A exportação é JSON; a importação P1 só substitui, numa transação.
- As operações essenciais funcionam offline.

## 9.3. Falhas e degradação

- **Sem permissão de notificações:** guardar e consultar continuam a funcionar; a interface explica a limitação.
- **Falha de agendamento:** o item e a ocorrência são preservados; a recuperação tenta novamente.
- **Notificação obsoleta:** a ação é validada contra o estado atual antes de ser executada.
- **Ficheiro de backup inválido:** os dados existentes ficam intactos.
- **Sem rede:** as operações locais funcionam; as integrações futuras falham sem bloquear o resto.
- **Relógio ou fuso alterado:** os agendamentos são recalculados sem duplicar nem perder ocorrências.

# 10. Cenários operacionais

## 10.1. Cenário A — Guardar um álbum através do Spotify

**Objetivo:** Permitir que o utilizador guarde um link sem ter de sair da aplicação de origem para copiar e colar manualmente.

**Condições iniciais:**

- A aplicação está instalada.
- O Spotify disponibiliza uma ação de partilha compatível.
- O dispositivo permite utilizar a folha de partilha do Android.

**Fluxo nominal:**

1. O utilizador abre um álbum no Spotify.
2. Seleciona a ação de partilha.
3. Escolhe a aplicação de revisitação musical.
4. A aplicação recebe o link.
5. O ecrã de captura apresenta o URL.
6. O utilizador define a data e a recorrência.
7. Guarda o item.
8. A aplicação confirma a operação e programa o lembrete.

**Resultado esperado:** O item está guardado localmente e possui um agendamento válido.

**Exceções:**

- O Spotify ou outra aplicação envia texto sem um URL reconhecido.
- O URL está incompleto ou inválido.
- O utilizador abandona o formulário.
- O armazenamento local falha.

A aplicação deverá apresentar mensagens apropriadas e evitar confirmar uma operação que não tenha sido efetivamente concluída.

## 10.2. Cenário B — Guardar um link manualmente

**Objetivo:** Permitir a criação de um registo sem depender de outra aplicação.

**Fluxo nominal:**

1. O utilizador abre a aplicação.
2. Seleciona a opção para adicionar um item.
3. Insere o URL.
4. Introduz os detalhes opcionais.
5. Define a data e a recorrência.
6. Guarda.
7. A aplicação valida e persiste os dados.
8. O agendamento é atualizado.

**Resultado esperado:** O item fica disponível na lista de consulta.

**Exceções:** um URL inválido mostra `invalid_url` e mantém a entrada; uma data passada mostra `past_date`; uma falha de armazenamento mantém os dados do formulário e mostra `generic_error`; cancelar não cria nada.

## 10.3. Cenário C — Receber uma notificação

**Objetivo:** Reintroduzir um conteúdo musical na atenção do utilizador.

**Fluxo nominal:**

1. Chega a hora efetiva; a entrega é aproximada e pode chegar depois dela.
2. O Android apresenta a notificação, caso as condições necessárias estejam satisfeitas.
3. O utilizador toca na notificação.
4. A aplicação abre o item correspondente.
5. O utilizador seleciona a ação de abrir o link.

**Resultado esperado:** O utilizador consegue regressar ao conteúdo original.

**Alternativas:**

- O utilizador adia a ocorrência.
- O utilizador conclui a ocorrência.
- O utilizador não age: a ocorrência permanece atrasada até ser concluída, adiada ou substituída pela regular seguinte.
- A notificação não pode ser apresentada devido a permissões ou restrições do sistema; a aplicação explica a limitação e mantém o item.

## 10.4. Cenário D — Adiar um lembrete

**Objetivo:** Permitir que o utilizador altere a ocorrência efetiva sem alterar a regra de recorrência.

**Fluxo nominal:**

1. O utilizador seleciona a ação de adiar.
2. Escolhe uma nova data ou um intervalo predefinido.
3. A aplicação valida a alteração.
4. O agendamento anterior é cancelado ou substituído.
5. A nova ocorrência é persistida.
6. O sistema confirma o resultado.

**Resultado esperado:** Existe uma única próxima ocorrência válida para o item.

**Exceções:** uma data passada mostra `past_date`; uma falha de armazenamento ou agendamento mantém a ocorrência efetiva anterior; se a ocorrência regular chegar primeiro, substitui a adiada.

## 10.5. Cenário E — Alterar a recorrência

**Objetivo:** Modificar o comportamento temporal de um item.

**Fluxo nominal:**

1. O utilizador abre os detalhes do item.
2. Seleciona a opção de edição.
3. Altera a recorrência.
4. Guarda as alterações.
5. A aplicação valida a regra.
6. Calcula a próxima ocorrência.
7. Atualiza o agendamento no Android.

**Resultado esperado:** A aplicação reflete a nova regra tanto na interface como no sistema de notificações.

## 10.6. Cenário F — Recuperar os lembretes após reiniciar o dispositivo

**Objetivo:** Manter a continuidade operacional após um reinício.

**Fluxo nominal:**

1. O dispositivo é reiniciado.
2. O Android disponibiliza os mecanismos aplicáveis à recuperação.
3. A aplicação recupera os registos persistidos.
4. Verifica os agendamentos e as permissões relevantes.
5. Reprograma os lembretes necessários.
6. Evita criar agendamentos duplicados.

**Resultado esperado:** Os lembretes permanecem coerentes com os dados guardados.

A recuperação concreta depende dos mecanismos de agendamento utilizados e das restrições da plataforma.

## 10.7. Cenário G — Exportar (MVP) e importar (P1) um backup

**Objetivo:** Preservar os dados e permitir a sua recuperação.

A exportação faz parte do MVP. A importação é P1: o fluxo abaixo é o comportamento previsto para essa fase.

**Fluxo nominal:**

1. O utilizador exporta os dados para um ficheiro.
2. Guarda o ficheiro no dispositivo ou num fornecedor de armazenamento.
3. Mais tarde, seleciona o ficheiro para importação (P1).
4. A aplicação valida os dados e a versão do esquema.
5. O utilizador confirma a substituição depois de ver o resumo.
6. A aplicação efetua a substituição numa transação.
7. Os agendamentos são reconstruídos a partir dos dados recuperados.

**Resultado esperado:** Os registos importados ficam disponíveis e os lembretes relevantes são reprogramados.

## 10.8. Cenário H — Utilizar a aplicação sem Internet

**Objetivo:** Garantir a continuidade das operações essenciais.

**Fluxo nominal:**

1. A ligação à Internet está indisponível.
2. O utilizador abre a aplicação.
3. Consulta os itens guardados.
4. Cria ou altera um item.
5. Os dados são guardados localmente.
6. Os agendamentos são atualizados.

**Resultado esperado:** As funcionalidades locais continuam operacionais.

As operações de consulta a APIs e de transferência para a nuvem permanecem indisponíveis até a ligação ser restabelecida.

## 10.9. Cenário I — Permissão de notificações desativada

**Objetivo:** Informar o utilizador de uma limitação sem perder dados.

**Fluxo nominal:**

1. A aplicação verifica que não consegue apresentar notificações.
2. O utilizador cria ou consulta um lembrete.
3. A aplicação mantém o registo local.
4. A interface informa que as notificações estão desativadas.
5. A aplicação disponibiliza orientação para corrigir a configuração, quando apropriado.

**Resultado esperado:** Os dados permanecem guardados e a limitação é comunicada claramente.

---

# 11. Interfaces externas

## 11.1. Interface com o utilizador

A interface será disponibilizada através de uma aplicação Android com navegação e componentes visuais consistentes.

Os fluxos deverão privilegiar a captura rápida e a consulta dos lembretes.

## 11.2. Interface de partilha

A comunicação com aplicações externas utilizará os mecanismos de partilha do Android.

A aplicação deverá aceitar os tipos de conteúdo previstos no âmbito, validando sempre a informação recebida.

## 11.3. Interface com o sistema de notificações

A aplicação utiliza `AlarmManager` inexato (`setAndAllowWhileIdle`) para o agendamento e as APIs de notificação do Android para a apresentação, como no [ADR 0006](./adr/0006-inexact-alarm-scheduling.md).

A entrega é aproximada e não promete o minuto. A estratégia técnica equilibra fiabilidade temporal, consumo de bateria e permissões necessárias; a escolha concreta vive em [`ARCHITECTURE.md`](./ARCHITECTURE.md) e no [ADR 0004](./adr/0004-approximate-notification-delivery.md).

## 11.4. Interface com o sistema de ficheiros

A aplicação permitirá selecionar destinos e ficheiros através das interfaces disponibilizadas pelo Android.

Os ficheiros de backup deverão seguir um formato documentado e independente do esquema interno da base de dados.

## 11.5. Interface com o Spotify — futura

A integração será realizada através das interfaces oficiais disponíveis, sujeita à autenticação, às permissões, às condições de utilização e à disponibilidade da API.

A aplicação não deverá depender da integração para guardar ou relembrar links.

## 11.6. Interface com o Google Drive — futura

A integração deverá permitir transferir e recuperar backups mediante autorização do utilizador.

A perda de acesso à conta Google ou a indisponibilidade do serviço não deverão comprometer os dados que permanecem guardados localmente.

---

# 12. Ambiente de suporte e manutenção

## 12.1. Armazenamento e persistência

O sistema deverá manter os dados de forma persistente e independente do ciclo de vida da interface.

A remoção da aplicação poderá implicar a perda dos dados locais, pelo que a exportação de backups deverá ser acessível e documentada.

## 12.2. Integridade dos dados

A aplicação deverá validar os dados antes de os guardar e manter a coerência entre os registos e os respetivos agendamentos.

A base de dados será a fonte principal de verdade. Os agendamentos do Android deverão poder ser reconstruídos a partir dos dados persistidos.

## 12.3. Recuperação de falhas

O sistema deverá tratar falhas de armazenamento, erros de importação, dados inválidos e indisponibilidade de serviços externos.

Uma operação falhada não deverá apagar silenciosamente dados existentes.

## 12.4. Evolução e compatibilidade

A evolução da aplicação deverá contemplar alterações ao modelo de dados, às versões Android suportadas e às interfaces externas.

O formato de backup deverá incluir uma versão de esquema, permitindo implementar mecanismos de migração.

---

# 13. Requisitos operacionais de qualidade

Os requisitos não funcionais, com orçamentos e critérios testáveis, vivem no [PRD](./prd.md), secção 10. As regras de segurança e privacidade vivem em [`security.md`](./security.md); a estratégia de testes em [`testing.md`](./testing.md).

O OCD regista apenas a expectativa operacional: a aplicação continua utilizável quando uma notificação falha, quando não há rede ou quando uma permissão está em falta.

---

# 14. Conceito técnico

A arquitetura, a stack e os mecanismos de agendamento vivem em [`ARCHITECTURE.md`](./ARCHITECTURE.md) e nos [`ADRs`](./adr/). O PRD fixa o comportamento; a arquitetura escolhe o como.

A base de dados local é a fonte de verdade. Os agendamentos do Android são uma representação reconstruível. Esta separação é a decisão operacional que o OCD mantém.

---

# 15. Impactos previstos

## 15.1. Impacto no utilizador

A aplicação deverá reduzir a necessidade de recordar manualmente os conteúdos guardados e facilitar a revisitação de música ao longo do tempo.

O principal benefício será a diminuição do esforço associado à organização e recuperação dos links.

## 15.2. Impacto técnico

A aplicação introduz responsabilidades relacionadas com:

- Persistência de dados.
- Gestão temporal.
- Agendamento de notificações.
- Receção de informação externa.
- Recuperação após alterações ao estado do dispositivo.
- Exportação e importação de informação.

## 15.3. Impacto na manutenção

As futuras integrações aumentarão a complexidade, particularmente no que diz respeito à autenticação, à compatibilidade das APIs e ao tratamento de erros.

A separação dos módulos deverá limitar esse impacto.

---

# 16. Riscos e limitações

| ID | Risco | Impacto | Mitigação proposta |
|---|---|---|---|
| R-01 | Notificação não apresentada devido a permissões ou restrições do Android | Alto | Explicar permissões, verificar configurações e fornecer indicação de estado |
| R-02 | Agendamentos perdidos ou inconsistentes | Alto | Persistir os dados, reconstruir agendamentos e testar reinícios |
| R-03 | Duplicação de lembretes | Médio | Usar identificadores consistentes e substituir agendamentos antigos |
| R-04 | Backup inválido ou incompatível | Alto | Validar ficheiros, versionar esquemas e proteger os dados existentes |
| R-05 | Alterações de horário ou fuso horário | Médio | Definir regras temporais e recalcular agendamentos afetados |
| R-06 | Mudanças nas APIs do Spotify | Médio | Isolar a integração e permitir funcionamento sem metadados |
| R-07 | Indisponibilidade do Google Drive | Médio | Manter o armazenamento local e o backup manual |
| R-08 | Complexidade excessiva na primeira versão | Alto | Limitar o MVP e introduzir funções avançadas por fases |
| R-09 | Link deixa de estar disponível na origem | Médio | Preservar o URL e comunicar que a disponibilidade depende do serviço externo |
| R-10 | Perda de dados por desinstalação ou falha do dispositivo | Alto | Facilitar exportações e documentar a estratégia de recuperação |
| R-11 | Recorrências ambíguas em datas-limite | Médio | Definir regras explícitas e criar testes para os casos-limite |

A classificação de risco é revista quando o risco mudar.

---

# 17. Prioridades de implementação

A matriz de prioridades e o âmbito do MVP vivem no [PRD](./prd.md), secção 4.2; os critérios de conclusão na secção 17. O OCD não mantém uma segunda lista.

---

# 18. Critérios de aceitação

Os critérios de conclusão do MVP vivem no [PRD](./prd.md), secção 17. Os critérios de experiência vivem na [UX Specification](./ux-specification.md), secção 14. O OCD não repete critérios.

---

# 19. Decisões

As decisões de produto estão fechadas no [PRD](./prd.md), secção 18 (D-001 a D-041). As decisões arquiteturais vivem nos [`ADRs`](./adr/).

Resumo operacional: Calendário fixo no MVP; adiar move a ocorrência efetiva; concluir não duplica; ocorrências derivadas; entrega aproximada; hora de parede local; importação só substitui; distribuição pessoal primeiro.

---

# 20. Glossário

Os termos do domínio vivem no [`CONTEXT.pt.md`](../../CONTEXT.pt.md). O OCD usa esses termos e não mantém definições próprias.

---

# 21. Referências

**[R1] — NASA, Concept of Operations Annotated Outline**  
Estrutura de referência para documentos de conceito de operação, incluindo objetivos, interfaces, modos de funcionamento, cenários e riscos.  
https://www.nasa.gov/reference/appendix-s-concept-of-operations-annotated-outline/

**[R2] — IEEE, Standard 1362-1998**  
Referência histórica relativa à estrutura de documentos Concept of Operations. Esta edição foi substituída, pelo que o presente documento não declara conformidade formal com essa norma.  
https://standards.ieee.org/ieee/1362/2047/

**[R3] — Android Developers, Receiving Simple Data from Other Apps**  
Referência para a receção de conteúdos através de intents de partilha.  
https://developer.android.com/training/sharing/receive

**[R4] — Android Developers, Create a Notification**  
Referência para a apresentação de notificações na plataforma Android.  
https://developer.android.com/develop/ui/compose/notifications/create-notification

**[R5] — Android Developers, Schedule Alarms**  
Referência para o agendamento temporal e as restrições associadas aos alarmes Android.  
https://developer.android.com/develop/background-work/services/alarms

**[R6] — Android Developers, Access Documents and Other Files**  
Referência para a leitura e criação de ficheiros através do Storage Access Framework.  
https://developer.android.com/training/data-storage/shared/documents-files

---

# 22. Conclusão

A aplicação consiste num sistema pessoal de captura, organização e revisitação temporal de conteúdos musicais.

A primeira versão deverá privilegiar três propriedades:

1. **Rapidez:** guardar um link faz-se em até três toques a partir da folha de partilha do Android.
2. **Fiabilidade:** os registos e os agendamentos deverão permanecer consistentes mesmo após alterações, encerramentos e reinícios do dispositivo.
3. **Portabilidade:** os dados deverão poder ser exportados e recuperados sem depender de uma conta ou serviço externo.

A arquitetura deverá manter o armazenamento local como base do funcionamento e permitir acrescentar integrações externas posteriormente.

O desenvolvimento avança por fatias verticais: fundação que compila, testa e instala; captura e persistência; tempo e notificações; partilha e exportação; consolidação do MVP. A recorrência mensal, a personalizada, a recorrência após conclusão, a importação com fusão, a pesquisa, o arquivo e o histórico não bloqueiam o MVP.

O resultado esperado é uma aplicação simples na utilização diária, mas suficientemente bem estruturada para evoluir sem comprometer as suas funções essenciais.
