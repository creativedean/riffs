# Stack nativa em Kotlin, Compose e Room

> [English](../../adr/0005-native-kotlin-stack.md)


**Estado:** Aceite

## Contexto

O Riffs é uma aplicação Android-only, pessoal e local-first. Depende de intents de partilha, notificações, permissões, seletores de ficheiros e do ciclo de vida do Android. Não há um segundo alvo (iOS, web ou desktop) que justifique uma camada multiplataforma.

A stack precisava de ser escolhida antes da arquitetura, do modelo de dados e do plano de testes, e depois de as decisões de produto estarem fechadas.

## Decisão

- **Linguagem e runtime:** Kotlin sobre a JVM/ART.
- **Interface:** Jetpack Compose com Material 3.
- **Armazenamento:** Room sobre SQLite.
- **Apresentação:** UDF com `ViewModel` e um `UiState` imutável por ecrã.
- **Injeção de dependências:** manual, por construtor, com um `AppContainer` explícito.
- **Build:** Gradle com Kotlin DSL e um version catalog.
- **Tempo:** `java.time`, nativo a partir do minSdk 26.
- **Versão mínima:** API 26 (Android 8.0). O `targetSdk` acompanha o estável mais recente na altura de implementar.
- **Contrato do backup:** JSON versionado com `kotlinx.serialization`, validado por JSON Schema.

As versões concretas de bibliotecas ficam no version catalog do projeto, não neste ADR.

## Alternativas consideradas

- **Flutter:** uma UI consistente entre plataformas, mas acrescenta uma ponte para intents, notificações e seletores, e não há segundo alvo.
- **React Native:** o mesmo custo de ponte, com um runtime JavaScript e um ecossistema de plugins que não resolve nada que o Android nativo não resolva.
- **Kotlin Multiplatform:** só compensa com um alvo iOS; aqui seria complexidade sem produto.
- **DataStore ou ficheiro JSON em vez de Room:** não dão consultas por data, transações e migrações para uma lista de itens.
- **SQLDelight:** bom com multiplataforma, mas Room integra-se melhor com o resto do Android e com os testes.
- **Hilt em vez de injeção manual:** acrescenta processamento de anotações e complexidade de build para um grafo pequeno.

## Consequências

A aplicação fica próxima da plataforma e sem ponte. O custo é ficar limitada ao Android, o que é aceitável para o produto.

A injeção manual obriga a manter um `AppContainer` pequeno e explícito; se o grafo crescer, Hilt pode entrar com um novo ADR.

O minSdk 26 evita `desugaring` para `java.time` e dá canais de notificação. Se um dispositivo-alvo for anterior, esta decisão reabre-se.
