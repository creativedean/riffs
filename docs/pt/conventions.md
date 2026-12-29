# Convenções do repositório

> [English](../conventions.md)


Regras para escrever código, dados, interfaces, commits e documentação, para o projeto ficar uniforme independentemente de quem — ou do quê — escreve a próxima alteração. O vocabulário está em [`CONTEXT.pt.md`](../../CONTEXT.pt.md), a estrutura em [`ARCHITECTURE.md`](./ARCHITECTURE.md).

## 0. Como ler este documento

Cada regra diz **o quê** fazer, **porquê** importa, um **exemplo** curto e **quem verifica**. Uma regra sem verificação automática é uma regra de revisão; a tabela de verificação da secção 7 lista-a.

- **Precedência:** um ADR vence uma convenção; uma convenção vence o comportamento por omissão de uma ferramenta.
- **Uma fonte por assunto:** este documento diz *como escrever*; [`ARCHITECTURE.md`](./ARCHITECTURE.md) diz *quais são os módulos*, [`data-model.md`](./data-model.md) diz *quais são os dados*, [`testing.md`](./testing.md) diz *como testar*, [`process.md`](./process.md) diz *como publicar*, e [`design-brief.md`](./design-brief.md)/[`ui-copy.md`](./ui-copy.md) dizem *como se vê e como fala*.
- **Língua:** o inglês é canónico; [`conventions.md`](../conventions.md) é o original e este ficheiro é o espelho português. Ambos mudam no mesmo pull request.
- **Alterar uma regra:** por pull request. Uma regra difícil de reverter também ganha um ADR.

## 1. Código

### 1.1 Nomes e visibilidade

**Regra.** O código e os identificadores são em inglês e usam o identificador do `CONTEXT.pt.md` (`Item`, `Reminder`, `Occurrence`) ou um nome técnico de módulo listado em `ARCHITECTURE.md` (`capture`, `share`, `schedule`). Os pacotes são minúsculos (`items`, `reminders`, `recurrence`); um ficheiro tem o nome do tipo principal. Nada de `Manager`, `Service`, `Helper`, `Util`, `Common`.

**Porquê.** O glossário é a linguagem partilhada; um nome pesquisável é mais barato do que um comentário.

**Exemplo.** `reminders/PostponeOccurrence.kt`, não `ReminderManager.kt` nem `Utils.kt`.

**Verificação.** regras de nomes do detekt e revisão.

**Regra.** A visibilidade é `internal` por omissão. Um tipo ou função é `public` apenas quando é a fronteira do módulo descrita em `ARCHITECTURE.md`; tudo o resto fica dentro do módulo.

**Porquê.** Um módulo profundo esconde os seus internos; uma superfície pública acidental torna-se um contrato.

**Exemplo.** `internal data class ReminderRow`; `public fun postpone(itemId: ItemId, until: LocalDateTime): Result<Unit>`.

**Verificação.** revisão.

**Regra.** Todos os ficheiros Kotlin começam com `// SPDX-License-Identifier: AGPL-3.0-or-later`.

**Porquê.** A licença fica explícita ao nível do ficheiro e sobrevive a ser copiado para fora do repositório.

**Exemplo.** A primeira linha de `reminders/PostponeOccurrence.kt` é o cabeçalho SPDX, antes da declaração do package.

**Verificação.** cabeçalho de licença do Spotless.

**Regra.** Os comentários explicam porquê, não o quê; uma interface pública diz o que o chamador precisa de saber. Não repetir o código em prosa.

**Porquê.** Um comentário que repete o código envelhece mal; um comentário que explica uma decisão sobrevive a um refactor.

**Verificação.** revisão.

**Regra.** As dependências são passadas explicitamente, através do `AppContainer` ou de um construtor; sem estado global mutável e sem service locator. O estado de domínio vive no módulo dono.

**Porquê.** Dependências explícitas são testáveis e tornam o grafo visível; um global esconde a costura e o tempo de vida.

**Exemplo.** Um ViewModel recebe `Reminders` no construtor; não chama um `Reminders.instance` global.

**Verificação.** revisão.

**Regra.** Sem imports com wildcard. As APIs públicas declaram tipos explícitos e nunca expõem tipos de plataforma através da interface de um módulo; os valores locais podem usar inferência. Sem `!!`; usar `requireNotNull` ou `checkNotNull` com mensagem.

**Porquê.** Fronteiras explícitas são legíveis e estáveis; `!!` transforma um bug numa falha sem contexto.

**Exemplo.** `val id = requireNotNull(itemId) { "itemId" }`.

**Verificação.** ktlint, detekt e revisão.

**Regra.** A formatação não é uma questão de gosto: a indentação, o comprimento de linha, as vírgulas finais e a ordem dos imports vêm do `.editorconfig` e são impostas pelo ktlint através do Spotless. Um literal cujo significado não é óbvio — um timeout, um limite, um atraso — é uma constante nomeada, não um número mágico no meio de uma expressão.

**Porquê.** Um formatador termina o debate de estilo; uma constante nomeada declara a decisão que um número solto esconde.

**Exemplo.** `private const val SUBSCRIBE_TIMEOUT_MS = 5_000L`, não `5_000` inline.

**Verificação.** ktlint/Spotless e detekt (`MagicNumber`).

### 1.2 Erros e resultados

**Regra.** Um módulo devolve `Result<T>` com um `DomainError` selado; não lança exceções através da sua fronteira. Um adaptador apanha exceções da plataforma, traduz e relança `CancellationException`.

**Porquê.** O chamador trata um conjunto fechado de erros; exceções da plataforma nunca entram no domínio.

**Exemplo.**

```kotlin
sealed interface DomainError {
    data object NotFound : DomainError
    data object Storage : DomainError
}

fun get(id: ItemId): Result<Item>
```

**Verificação.** revisão e testes do módulo.

**Regra.** Os logs são estruturados, com IDs de item e códigos estáveis; nunca URLs, títulos, notas, credenciais ou tokens.

**Porquê.** Um log é copiado, partilhado e retido; dados pessoais nele não podem ser recuperados.

**Exemplo.** `postpone item=8f3c code=storage`; nunca `postpone https://… "Discovery"`.

**Verificação.** revisão e checklist de segurança.

**Regra.** Os códigos de erro são estáveis, nunca renomeados nem reutilizados. A UI mapeia-os para chaves em [`ui-copy.md`](./ui-copy.md). Os erros nunca contêm URLs, títulos, notas, tokens ou conteúdo de ficheiros.

**Porquê.** Um código é um contrato; dados pessoais num erro são uma fuga.

**Verificação.** revisão e checklist de segurança.

### 1.3 Corrotinas e Flow

**Regra.** `suspend` para trabalho pontual; `Flow` para um fluxo. Expor `StateFlow<UiState>` à UI e `SharedFlow` para eventos pontuais. Sem `GlobalScope`; usar concorrência estruturada e deixar a cancelamento propagar-se.

**Porquê.** O trabalho segue o ciclo de vida do chamador; o cancelamento não é um erro para engolir.

**Exemplo.** Um ViewModel recolhe um `Flow` do repositório num `StateFlow` com `stateIn(viewModelScope, ...)`.

**Verificação.** detekt e revisão.

**Regra.** O tempo, o fuso e os identificadores vêm de `Clock`, `TimeZoneSource` e `IdGenerator` injetados. O código de domínio nunca chama `Instant.now()`, `System.currentTimeMillis()` ou `UUID.randomUUID()` diretamente.

**Porquê.** Um relógio, fuso e ID controlados tornam os testes de recorrência e backup determinísticos.

**Exemplo.** `class Postpone(private val clock: Clock, private val ids: IdGenerator)`.

**Verificação.** revisão e testes do módulo.

**Regra.** Os dispatchers são explícitos: `Dispatchers.IO` para disco e base de dados, `Dispatchers.Default` para CPU, `Dispatchers.Main` apenas para UI. Sem chamadas bloqueantes dentro de uma corrotina.

**Porquê.** O dispatcher errado bloqueia a UI ou desperdiça threads.

**Verificação.** revisão e Android lint.

### 1.4 Compose

**Regra.** Um `*Screen` por ecrã e um `*ViewModel` com um `UiState` imutável. Os composables são sem estado sempre que possível; o estado é elevado. Sem lógica de negócio, acesso a dados ou decisões de navegação dentro de um composable. Cada string visível vem de um recurso de string; cada estado principal tem uma preview.

**Porquê.** Um ecrã torna-se uma função pura do estado; é testável e recompõe de forma previsível.

**Exemplo.** `ReminderScreen(uiState, onPostpone, onComplete)`; o ViewModel possui os casos de uso.

**Verificação.** Android lint, previews de Compose e revisão.

### 1.5 Testes

**Regra.** Um teste atravessa a interface do módulo. Usar Room real; falsos só nas costuras nomeadas em `ARCHITECTURE.md`. Controlar `Clock`, `TimeZoneSource` e `IdGenerator`; nunca esperar com sleeps. Uma correção de bug começa com um teste de regressão que falha. O nome do teste diz o comportamento.

**Porquê.** A interface é o contrato; um teste determinístico prova a regra, não a máquina.

**Exemplo.** `postponing_before_the_next_regular_keeps_one_effective_occurrence()`.

**Verificação.** revisão e `make test`/`make connected-test`.

### 1.6 Dependências

**Regra.** Todas as dependências são declaradas no version catalog do Gradle (`gradle/libs.versions.toml`); nenhuma dependência é adicionada diretamente no build de um módulo. Uma dependência nova exige uso real, manutenção ativa, licença compatível com `AGPL-3.0-or-later` e um tamanho e impacto que a justifiquem.

**Porquê.** Um único catálogo mantém as versões consistentes e auditáveis; uma dependência não declarada ou sem manutenção é um risco de cadeia de fornecimento que sobrevive ao seu autor.

**Exemplo.** Declarar `androidx.room` no catálogo e referenciá-la como `implementation(libs.androidx.room)`.

**Verificação.** revisão, checklist de segurança e auditoria de licenças da release.

**Regra.** As dependências são atualizadas pelo Dependabot para Gradle e GitHub Actions, e uma alteração de dependência é revista como código. Um pull request corre `dependency-review` contra uma allow-list de licenças compatíveis com `AGPL-3.0-or-later`. A verificação de dependências do Gradle está ativa com checksums versionados, e o CodeQL analisa Kotlin. Atualizações de versão major nunca são integradas automaticamente.

**Porquê.** Uma atualização é uma alteração de código com risco de cadeia de fornecimento; automatizar a proposta mantendo a revisão é mais seguro do que congelar versões ou aceitá-las sem revisão.

**Exemplo.** O Dependabot abre um pull request `build(deps): bump androidx.room`; o CI bloqueia-o se a nova versão for vulnerável ou a licença sair da allow-list.

**Verificação.** CI (`dependency-review`, CodeQL e metadados de verificação) e revisão.

### 1.7 Build e toolchain

**Regra.** O wrapper do Gradle é versionado e fixa o Gradle. As versões de AGP, Kotlin, KSP e bibliotecas são declaradas no version catalog (`gradle/libs.versions.toml`); os build files referenciam o catálogo, nunca uma versão literal. O toolchain JDK é 17 ou mais recente e coincide com o CI. `compileSdk` é explícito, `targetSdk` segue o estável mais recente e `minSdk` é 26. O `gradle.properties` ativa a build cache, a configuration cache e a execução paralela quando o build as suportar.

**Porquê.** Um wrapper fixo e um único catálogo tornam o build reprodutível e atualizável; uma versão flutuante é uma alteração sem revisão.

**Exemplo.** O catálogo declara `androidx-room = "..."`; o módulo usa `implementation(libs.androidx.room)`.

**Verificação.** `./gradlew --version`, `make build` num clone limpo e revisão.

**Regra.** `versionName` é SemVer (`MAJOR.MINOR.PATCH`, ainda `0.x` até ao MVP) e `versionCode` é `major × 10000 + minor × 100 + patch`, monotonicamente crescente e nunca editado depois de uma release.

**Porquê.** O Android exige um inteiro monotónico; uma fórmula mantém-no derivável da versão humana.

**Exemplo.** `0.1.0` → `100`; `1.2.3` → `10203`.

**Verificação.** checklist de release e revisão.

**Regra.** A aplicação é um único módulo Gradle (`:app`) até ao gatilho de divisão do [ADR 0010](./adr/0010-module-layout.md); os módulos lógicos são pacotes com as fronteiras do [`ARCHITECTURE.md`](./ARCHITECTURE.md). Um pacote que detém regras de domínio não importa `android.*`.

**Porquê.** Um módulo é o build mais barato que ainda impõe as fronteiras documentadas por revisão; dividir antes de as costuras estabilizarem acrescenta custo sem uma fronteira a proteger.

**Verificação.** revisão e, quando houver mais de um módulo, o grafo de dependências do Gradle.

### 1.8 Portões de qualidade

**Regra.** O Kotlin compila com `allWarningsAsErrors`. O Android Lint corre com `warningsAsErrors`, `abortOnError` e `checkReleaseBuilds`. O detekt usa uma configuração versionada e corre sem baseline; o Spotless impõe o ktlint e o cabeçalho SPDX. Uma violação falha `make lint`; corrige-se, não se coloca na baseline.

**Porquê.** Um portão que só avisa é uma sugestão; uma baseline esconde a dívida que devia expor.

**Exemplo.** Um novo `!!` ou uma string fixa falha `make lint` antes da revisão.

**Verificação.** `make lint` e CI.

**Regra.** `explicitApi()` só é exigido num módulo que seja uma fronteira de biblioteca pública. No módulo único `:app`, a regra `internal` por omissão e o detekt substituem-no; a primeira divisão que criar um módulo de domínio ativa `explicitApi()` nesse módulo.

**Porquê.** A API explícita protege uma superfície publicada; a superfície de uma aplicação é a sua UI, não todas as declarações Kotlin.

**Verificação.** revisão e configuração do build.

**Regra.** O detekt também falha em `LongMethod`, `ComplexMethod` e `MagicNumber` fora dos testes; uma função que precisa de uma supressão é dividida, não anotada. Constantes nomeadas substituem os limites, atrasos e tamanhos que de outro modo seriam literais soltos.

**Porquê.** A complexidade cresce uma linha de cada vez; uma supressão transforma um aroma de design em dívida invisível.

**Exemplo.** Dividir um composable longo em composables mais pequenos em vez de `@Suppress("LongMethod")`.

**Verificação.** `make lint` (detekt) e revisão.

### 1.9 Tipos e imutabilidade

**Regra.** Os identificadores e value objects são `@JvmInline value class` (`ItemId`, `ReminderId`) desde o primeiro código, nunca um `String` ou `UUID` cru; um identificador cru não atravessa a fronteira de um módulo. Os valores são `val` por omissão; uma coleção que atravessa uma fronteira é copiada defensivamente ou exposta como um tipo imutável. `lateinit` é proibido fora dos testes e de callbacks de framework que o exijam.

**Porquê.** Um identificador tipado transforma uma troca acidental de argumentos num erro de compilação, e a imutabilidade remove uma classe de bugs de estado partilhado.

**Exemplo.** `@JvmInline value class ItemId(val value: String)`; `fun postpone(itemId: ItemId, until: LocalDateTime)`.

**Verificação.** revisão e, a partir do 0.1.0, detekt.

**Regra.** `data class` é para value objects, não para uma entidade com identidade que muda ao longo do tempo; uma entidade expõe o estado através do seu dono em vez de um `copy` gerado que contorna os seus invariantes.

**Porquê.** Um copy gerado convida a atualizações que saltam as regras que a entidade existe para proteger.

**Verificação.** revisão.

### 1.10 Corrotinas e Flow

**Regra.** A UI recolhe o estado com `collectAsStateWithLifecycle()`, nunca `collectAsState()`; um ViewModel expõe-no com `stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), initial)`.

**Porquê.** A recolha para quando o ecrã não está visível e recomeça no regresso, sem deixar escapar o upstream.

**Exemplo.** `val uiState by viewModel.uiState.collectAsStateWithLifecycle()`.

**Verificação.** revisão e lint de Compose a partir do 0.1.0.

**Regra.** Os escopos são apenas `viewModelScope`, `lifecycleScope` e `repeatOnLifecycle`; não há `CoroutineScope(...)` ad-hoc. O trabalho a montante passa para outro dispatcher com `flowOn(...)`, não com um `withContext` dentro do construtor do flow.

**Porquê.** Um escopo ligado ao dono é cancelado com ele; um escopo ad-hoc sobrevive ao ecrã e deixa trabalho pendente.

**Exemplo.** `repository.observe().flowOn(Dispatchers.IO)`.

**Verificação.** detekt e revisão.

**Regra.** Uma `CancellationException` é sempre relançada; um `runCatching` que a engole é proibido, e uma falha de corrotina propaga-se ao seu pai estruturado.

**Porquê.** Engolir o cancelamento deixa trabalho a correr depois de o dono desaparecer e esconde a falha.

**Verificação.** revisão.

### 1.11 API, estado e performance de Compose

**Regra.** `Modifier` é o primeiro parâmetro opcional (`modifier: Modifier = Modifier`) em todos os composables que emitem layout; o modifier do chamador é aplicado uma vez, no elemento mais exterior.

**Porquê.** Um componente que o chamador não consegue estilizar é inutilizável num design system.

**Verificação.** revisão e lint de Compose a partir do 0.1.0.

**Regra.** `rememberSaveable` guarda o estado que tem de sobreviver à morte do processo; `remember` guarda o resto, derivado ou transitório. Os itens de lista têm uma `key` estável. `@Immutable`/`@Stable` marcam um tipo cujas leituras o Compose pode confiar; um tipo instável no `UiState` é um custo de recomposição a remover, não a ignorar.

**Porquê.** O estado só é restaurado quando foi declarado restaurável, e uma key estável é o que permite a uma lista manter a identidade entre atualizações.

**Exemplo.** `@Immutable data class ReminderUiState(...)`; `items(reminders, key = { it.id.value })`.

**Verificação.** revisão e lint de Compose a partir do 0.1.0.

**Regra.** Os efeitos declaram as keys certas: `LaunchedEffect(key)` recomeça só quando a key muda e `DisposableEffect(key)` liberta o recurso ao sair. Os eventos pontuais usam um `Channel`/`SharedFlow`, nunca um `StateFlow`, para que uma nova recolha não repita um evento antigo. Não há backward writes: um composable não escreve estado que recebeu de cima, emite um evento e o dono muda o estado.

**Porquê.** Uma key errada repete trabalho ou perde uma mudança; um evento repetido dispara duas vezes, e um backward write faz o estado fluir em dois sentidos.

**Verificação.** revisão e lint de Compose a partir do 0.1.0.

### 1.12 Room e DAO

**Regra.** Os DAOs declaram `suspend` para leituras e escritas pontuais e `Flow` para observação. Uma leitura de várias tabelas corre sob `@Transaction`; uma escrita composta usa `withTransaction`. `allowMainThreadQueries` é proibido.

**Porquê.** Uma consulta na main thread perde frames; uma operação de várias instruções sem transação pode deixar metade do estado escrito.

**Verificação.** Android lint (main thread), testes e revisão.

**Regra.** Um enum é persistido como um valor `String` estável, nunca como `ordinal`, e o seu type converter é explícito e testado. Mudar um valor guardado é uma migração.

**Porquê.** O `ordinal` é posicional e quebra quando o enum é reordenado; o converter é onde o mapeamento é revisto.

**Exemplo.** `@TypeConverter fun toStatus(value: String): Status` com um `when` que rejeita um valor desconhecido.

**Verificação.** testes de migração e revisão.

### 1.13 Serialização

**Regra.** Os DTOs JSON são tipos `@Serializable` separados do domínio, com um mapeamento explícito nos dois sentidos; nenhum tipo de domínio leva `@Serializable`. A instância de `Json` é configurada explicitamente (`ignoreUnknownKeys`, etc.), nunca o singleton por omissão.

**Porquê.** O formato de fio é um contrato; uma anotação no domínio acopla o modelo a uma biblioteca e deixa que renomear um campo mude o formato do ficheiro em silêncio.

**Exemplo.** `@Serializable data class ItemDto(...)` mapeado para `Item`.

**Verificação.** testes de contrato e revisão.

**Regra.** A validação depois do decode é obrigatória: primeiro o schema, depois a validação semântica (`invalid_state`), antes de substituir o que quer que seja. Um documento que descodifica mas é semanticamente inválido é rejeitado, não reparado em silêncio.

**Porquê.** Um schema só prova a forma; as regras de domínio são o que torna o estado utilizável.

**Verificação.** testes de round-trip e de ficheiros inválidos.

### 1.14 Segurança de componentes Android

**Regra.** `android:exported` é declarado explicitamente em todos os componentes e é `true` apenas para a atividade de arranque (launcher) e a atividade de partilha; tudo o resto é `false`. A atividade de arranque é exportada porque o sistema a lança, declara apenas o filtro de intent `MAIN`/`LAUNCHER` e lê um único extra de intent, o id do item de uma notificação tocada, que valida (não vazio, no máximo 64 carateres, sem carateres de controlo) e usa só para arrancar no detalhe desse lembrete; um id em falta ou desconhecido aterra na lista. Um `PendingIntent` usa `FLAG_IMMUTABLE`, ou `FLAG_MUTABLE` apenas quando uma API da plataforma o exige e o local da chamada documenta porquê. As permissões são o mínimo (`POST_NOTIFICATIONS`, `RECEIVE_BOOT_COMPLETED`); não há `usesCleartextTraffic`, porque não há rede. Os extras de intents são validados como qualquer outra entrada.

**Porquê.** Um componente exportado ou um `PendingIntent` mutável é um ponto de entrada que outra aplicação pode conduzir.

**Exemplo.** `<activity android:name=".share.ShareActivity" android:exported="true">`; `PendingIntent.getActivity(..., PendingIntent.FLAG_IMMUTABLE)`.

**Verificação.** verificações de manifesto do Android lint e revisão.

### 1.15 ViewModel e injeção

**Regra.** Um ViewModel é criado por um `viewModelFactory` ligado ao `AppContainer`; os argumentos de navegação e o estado restaurável chegam pelo `SavedStateHandle`. Um ViewModel nunca guarda um `Context`, `Activity`, `View` ou `Fragment`.

**Porquê.** Uma factory mantém o grafo num só sítio; uma referência de plataforma num ViewModel sobrevive ao ecrã e fica em fuga.

**Verificação.** revisão e testes do módulo.

**Regra.** `UiState` é um tipo selado com os estados explícitos `Loading`, `Content` e `Error` e um valor inicial definido; o ecrã renderiza todos os estados.

**Porquê.** Um estado selado obriga o ecrã a tratar os casos vazio e de erro em vez de assumir conteúdo.

**Verificação.** previews de Compose, testes e revisão.

### 1.16 Logging

**Regra.** O código regista através da costura `Logger` injetada. `println`, `android.util.Log` e `System.out` são proibidos, sobretudo no domínio. Os níveis e o formato estruturado são definidos uma vez na costura, e a regra de conteúdo da §1.2 (apenas IDs e códigos) aplica-se.

**Porquê.** Uma costura torna possível a redação, o filtro e o teste; um `Log` direto contorna-a e pode expor dados pessoais.

**Exemplo.** `logger.warn("postpone", code = "storage", itemId = itemId.value)`.

**Verificação.** detekt `ForbiddenMethodCall` e revisão.

### 1.17 Arquitetura verificável

**Regra.** As fronteiras de pacote são verificadas por um teste de arquitetura (Konsist na JVM, `ArchitectureTest`) que falha o build quando um pacote de domínio importa `android.*` ou quando um pacote depende de outro que não possui. Os ficheiros de adaptador de plataforma com nome `Android*` são os únicos ficheiros de um pacote de domínio autorizados a importar `android.*`. Se a dependência Konsist for rejeitada, uma regra de import equivalente do detekt corre em `make lint`.

**Porquê.** Uma fronteira imposta só por revisão desvia-se; um teste que falha é uma fronteira que se mantém.

**Exemplo.** Um teste que garante que as classes do pacote `recurrence` não importam `android.*`.

**Verificação.** `make test` (teste de arquitetura) ou `make lint` (alternativa detekt).

### 1.18 Nomenclatura

**Regra.** Esta tabela é a referência única para os nomes. O código, os dados, os textos da interface, os testes e o Git seguem-na; quando o `CONTEXT.pt.md` define um termo, o termo vence um sinónimo.

| Elemento | Convenção | Exemplo |
|---|---|---|
| Pacote | Minúsculas, sem underscores; plural para uma coleção de entidades, singular para um papel ou módulo técnico do `ARCHITECTURE.md` | `items`, `reminders`, `recurrence`, `capture` |
| Ficheiro | O nome do tipo principal; um tipo público por ficheiro | `PostponeOccurrence.kt` |
| Classe, interface, objeto | `PascalCase`, um substantivo; sem `Manager`, `Service`, `Helper`, `Util`, `Common` | `Reminder`, `Scheduler` |
| Função, propriedade | `camelCase`; um verbo para a função, um substantivo para a propriedade | `postpone(...)`, `effectiveLocal` |
| Booleano | Prefixo `is`, `has` ou `can` | `isPostponed`, `hasDueDate` |
| Constante | `SCREAMING_SNAKE_CASE` para `const val` e valores imutáveis de topo | `SUBSCRIBE_TIMEOUT_MS` |
| Parâmetro de tipo genérico | Uma letra maiúscula; acrescentar uma palavra só quando houver vários | `T`, `K`, `V` |
| Composable | `PascalCase`, um substantivo; um `*Screen` e um `*ViewModel` por ecrã | `ReminderCard`, `CaptureScreen`, `CaptureViewModel` |
| DAO, entidade, DTO | `*Dao`, `*Entity`, `*Dto` | `ItemDao`, `ReminderEntity`, `ItemDto` |
| Migração | `Schema<from>To<to>Migration`; os ficheiros de esquema Room são `<versão>.json` | `Schema1To2Migration`; `app/schemas/<base>/2.json` |
| Preview | `*Preview` | `CaptureScreenPreview` |
| Teste | `snake_case`, a descrever o comportamento; sem backticks com espaços, porque os testes instrumentados não os conseguem executar | `postpone_moves_the_effective_date_forward` |
| Chave de recurso | `snake_case` com prefixo de área do [`ui-copy.md`](./ui-copy.md) | `action_paste`, `field_name`, `settings_theme`, `recurrence_chip_daily` |
| Tabela, coluna | Tabela em `snake_case` plural; coluna em `camelCase`, igual à propriedade e ao campo JSON | `items`, `recurrence_rules`; `itemId`, `effectiveLocal` |
| Campo JSON | `camelCase` | `schemaVersion`, `exportedAt` |
| Ramo | `<tipo>/<issue>-<slug>`, minúsculas e com hífenes | `feat/pao-123-naming-rules` |
| Commit | Commit convencional com escopo de módulo | `docs(conventions): add naming rules` |

**Regra.** As abreviaturas mantêm a caixa normal da palavra: `Id`, `Url`, `Ui`, nunca `ID`, `URL`, `UI`. As entradas de enum são `SCREAMING_SNAKE_CASE` e cada valor `String` persistido é declarado explicitamente, para que renomear uma entrada nunca mude o valor guardado. A lista de sufixos é fechada — `*Screen`, `*ViewModel`, `*Dao`, `*Entity`, `*Dto`, `*Migration`, `*Preview`; um sufixo novo exige primeiro uma regra aqui.

**Porquê.** Uma tabela termina a discussão de nomes, mantém a pesquisa previsível e impede que um valor guardado mude quando um símbolo é renomeado.

**Exemplo.** `@JvmInline value class ItemId(val value: UUID)`; `enum class Status { ACTIVE("active"), COMPLETED("completed") }`.

**Verificação.** regras de nomenclatura do detekt/ktlint em `make lint` a partir de 0.1.0, sem baselines; chaves de recursos, nomes de esquema e ramos por revisão.

## 2. Dados e migrações

**Regra.** Room sobre SQLite; uma tabela por entidade; cada tabela tem um módulo dono. As chaves são strings UUID v4 e nunca mudam. Os instantes são UTC; os valores de hora de parede são `LocalDateTime` mais um `zoneId` IANA. Nunca guardar uma hora de parede sem o seu fuso.

**Porquê.** Uma chave estável sobrevive ao backup e ao restauro; uma hora local sem fuso é ambígua.

**Verificação.** revisão do schema e testes.

**Regra.** Os dados de origem são mutáveis; os derivados são reconstruíveis. `Item`, `Reminder`, `RecurrenceRule` e `Preferences` são origem. O estado da ocorrência, a próxima data regular, o agendamento da notificação e o documento de backup são derivados. As escritas em várias tabelas correm numa só transação Room. Só o módulo dono escreve na sua tabela.

**Porquê.** Um escritor e uma transação evitam estado a meio.

**Verificação.** testes de integração e revisão.

**Regra.** As migrações são numeradas a partir de `1`; uma migração publicada nunca é editada. Cada migração é registada como aditiva (`MIGRATIONS`) ou destrutiva (`DESTRUCTIVE_MIGRATIONS`) no `RiffsDatabase`. Uma migração destrutiva exporta um backup e pede confirmação primeiro; se a exportação falhar ou for cancelada, a migração não corre. Cada migração é testada contra uma base anonimizada.

**Porquê.** Uma migração publicada é história; editá-la corrompe todas as cópias instaladas.

**Verificação.** testes de migração e revisão.

**Regra.** O Room exporta o schema (`exportSchema = true`) para um diretório `schemas/` versionado. Cada migração é testada com `room-testing` contra uma base anonimizada. `fallbackToDestructiveMigration` é proibido; uma migração destrutiva segue o fluxo de exportação e confirmação do [`data-model.md`](./data-model.md) §5.

**Porquê.** Um schema revisto como código é um contrato; um fallback destrutivo silencioso destrói os dados que o produto existe para guardar.

**Verificação.** `make test` (testes de migração), `make lint` (o detekt proíbe `fallbackToDestructiveMigration`) e revisão.

## 3. Interfaces públicas

**Regra.** O único contrato público é o ficheiro de backup. Escrever primeiro [`api/backup.schema.json`](../../api/backup.schema.json), depois [`api.md`](./api.md). O JSON é UTF-8; os instantes são RFC 3339 UTC; os valores de hora de parede são ISO local mais `zoneId`; os IDs são strings UUID.

**Porquê.** Um contrato escrito antes da implementação é o único que pode ser revisto.

**Verificação.** `make schema-check` e revisão.

**Regra.** Os códigos de erro são estáveis e documentados em [`api.md`](./api.md); a UI mapeia cada código para uma chave de `ui-copy.md`. Campos opcionais aditivos ficam no mesmo `schemaVersion`; o leitor ignora campos desconhecidos em todos os níveis do objeto ([ADR 0011](./adr/0011-additive-backup-fields.md)). Remover, renomear, mudar o tipo ou mudar o significado sobe a versão. Uma versão desconhecida é rejeitada.

**Porquê.** Um leitor nunca adivinha compatibilidade.

**Verificação.** verificação do schema e revisão.

**Regra.** Exportar e importar são idempotentes. A exportação falha sem ficheiro parcial acima de 5 MiB; a importação valida o schema e o estado semântico antes de substituir tudo, numa transação.

**Porquê.** O backup do próprio utilizador tem de ser sempre restaurável.

**Verificação.** testes de round-trip e de ficheiros inválidos.

## 4. Interface

**Regra.** Os tokens e componentes vivem em [`design-brief.md`](./design-brief.md); sem cor, espaçamento ou tipo fixos num ecrã. As strings vivem em [`ui-copy.md`](./ui-copy.md) e em recursos de string; a UX usa texto ilustrativo apenas. Os identificadores `SCR-*` vivem apenas na [`ux-specification.md`](./ux-specification.md).

**Porquê.** Um dono por assunto; um ecrã não pode divergir do design system nem dos textos.

**Verificação.** Android lint, `docs-check` e revisão.

**Regra.** A acessibilidade faz parte do componente: alvos de 48 dp, contraste de 4,5:1, etiquetas TalkBack, texto a 200% e nenhum significado transmitido só pela cor.

**Porquê.** Acessibilidade acrescentada depois é uma reescrita.

**Verificação.** Android lint, varrimento de acessibilidade e revisão.

## 5. Git e revisão

**Regra.** Commits convencionais, limitados ao módulo: `feat(items): ...`, `fix(reminders): ...`. Um ramo curto por issue; `main` está sempre publicável; merge por squash. O título do pull request torna-se o commit do squash e é validado no CI; o corpo segue o template e leva a evidência de cada linha «Done when».

**Porquê.** A história fica pesquisável e a mensagem do merge fica verdadeira.

**Verificação.** verificação do título no CI, template de PR e revisão.

**Regra.** Uma issue é um ramo curto e um pull request, limitado ao módulo ou à issue em causa. Manter o diff em cerca de **400 linhas alteradas** ou menos; um pull request maior é dividido ou justificado no corpo e exige o checklist completo.

**Porquê.** Uma revisão cega de um diff pequeno apanha defeitos que um diff grande esconde.

**Verificação.** revisão e template do pull request.

**Regra.** Os fins de linha e os diffs binários são declarados no `.gitattributes` na raiz do repositório (`* text=auto eol=lf`, tipos de texto explícitos e tipos binários). Não depender do `core.autocrlf` local de cada programador.

**Porquê.** Uma única regra de normalização mantém os diffs honestos entre máquinas e ferramentas.

**Verificação.** `git check-attr` e revisão.

**Regra.** A revisão é cega: quem revê vê o diff, a issue e os testes, não o raciocínio do autor. No máximo duas issues ativas ao mesmo tempo. Nenhum segredo, dado pessoal, exportação real ou ficheiro gerado entra no repositório.

**Porquê.** A revisão cega apanha o que o autor racionalizou.

**Verificação.** revisão e checklist de segurança.

## 6. Documentação

**Regra.** Presente, intemporal: sem linhas de estado, datas de decisão ou histórico de revisão, exceto o campo de estado do ADR (`Status`/`Estado`) e o `CHANGELOG.md`. Uma fonte por assunto; ligar ao dono. O mapa de donos está em [`traceability.md`](./traceability.md).

**Porquê.** Um documento que registra a sua própria história fica falso no dia seguinte.

**Verificação.** `docs-check` e revisão.

**Regra.** Os identificadores são estáveis, únicos e nunca reutilizados. Um termo novo entra no [`CONTEXT.pt.md`](../../CONTEXT.pt.md) antes de qualquer outro ficheiro. Uma decisão difícil de reverter, surpreendente sem contexto e com um trade-off real ganha um ADR.

**Porquê.** A rastreabilidade depende de identificadores que nunca mudam de significado.

**Verificação.** `docs-check` e revisão.

**Regra.** Os factos não confirmados escrevem-se como «não verificado» com a forma de os verificar; os exemplos usam dados sintéticos. O inglês é canónico; o espelho português muda no mesmo pull request. Os documentos públicos nunca ligam a documentos locais, e cada documento público tem uma troca de língua funcional.

**Porquê.** Uma tradução atrasada torna-se uma segunda fonte em conflito; uma troca de língua quebrada é um beco sem saída.

**Verificação.** `docs-check` e revisão.

## 7. Verificação

| Área | Regra | Verificação | Automática |
|---|---|---|---|
| Formatação | Estilo Kotlin/editorconfig | `make lint` (Spotless/ktlint) | Sim |
| Análise estática | Regras detekt, `GlobalScope`, `!!` | `make lint` | Sim |
| Android | Strings fixas, acessibilidade, manifesto | `make lint` (Android Lint) | Sim |
| Docs | FILL, links, público/local, pares, troca de língua | `make docs-check` | Sim |
| Contrato | Schema do backup e exemplo | `make schema-check` | Sim |
| Testes | Unitários e de integração | `make test` | Sim |
| Dispositivo | Testes instrumentados e de migração | `make connected-test` | Dispositivo |
| Um escritor por tabela | Posse e transações | Teste de integração + revisão | Parcial |
| Sem dados pessoais nos logs | Apenas IDs e códigos | Revisão + checklist de segurança | Não |
| Nomes e visibilidade | Tabela de nomenclatura (§1.18), nomes do glossário, `internal` por omissão | detekt/ktlint + revisão | Parcial |
| Cabeçalho de licença | SPDX AGPL em todos os ficheiros Kotlin | `make lint` (Spotless) | Sim |
| ADR necessário | Decisão difícil de reverter | Revisão | Não |
| Auditoria de dependências | Version catalog, licenças | Checklist de release | Não |
| Atualização de dependências | Dependabot, `dependency-review`, checksums, CodeQL | CI | Sim |
| Build | Wrapper, toolchain, version catalog, `versionCode` | `make build` + revisão | Parcial |
| Portões de qualidade | Avisos Kotlin, Android Lint, detekt, Spotless | `make lint` | Sim |
| Schema Room | `exportSchema`, `schemas/` e testes de migração | `make test` + revisão | Sim |
| Auto-backup | `allowBackup` e regras de extração | Teste do manifesto + revisão | Parcial |
| Build de release | R8, mapping, assinatura, SBOM | Checklist de release | Não |
| Segredos | Nenhum segredo na árvore ou no histórico | `make secrets` (gitleaks) e CI | Sim |
| Costura de logging | Só `Logger`; sem `println`/`Log` | detekt `ForbiddenMethodCall` | Sim |
| Fronteiras de arquitetura | Sem `android.*` no domínio; sem dependência de pacote não declarada | Teste de arquitetura (Konsist) ou regra de import do detekt | Sim |
| Significado da tradução | O espelho PT diz o mesmo | Revisão | Não |

## 8. Definição de pronto e cobertura

### 8.1 Definição de pronto

Uma alteração está pronta quando:

- cada linha «Done when» do PRD é verificada por um teste ou um registo;
- `make check` passa;
- o documento dono da alteração está atualizado, incluindo o espelho português;
- uma decisão difícil de reverter tem um ADR; caso contrário, o pull request diz porquê;
- nenhum segredo, dado pessoal ou exportação real está incluído;
- o pull request lista a evidência de cada critério e preenche o template.

**Porquê.** «Pronto» é uma afirmação com prova, não uma opinião; o checklist torna a afirmação verificável.

**Verificação.** revisão e `make check`.

### 8.2 Cobertura

**Regra.** A cobertura de linhas é medida com **Kover** e é de pelo menos **80% nos módulos de domínio**. A UI Compose, o código gerado e os adaptadores ficam excluídos. `make test` gera o relatório e corre `koverVerifyDebug`; um resultado abaixo de 80% falha o build.

**Porquê.** O domínio guarda as regras de recorrência e de backup, onde uma regressão silenciosa custa mais.

**Verificação.** o relatório Kover do `make test`; um resultado abaixo do limiar falha o build.

## 9. Alterar estas regras

Uma convenção muda por pull request. Se a alteração for difícil de reverter, surpreendente sem contexto e com um trade-off real, também ganha um ADR. Atualizar este ficheiro e [`conventions.md`](../conventions.md) no mesmo pull request; `make docs-check` tem de passar.
