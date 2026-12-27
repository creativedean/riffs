# Desenvolvimento

> [English](../development.md)


Como correr, construir, testar e depurar o Riffs numa máquina limpa.

## Requisitos

- JDK 17 ou mais recente, compatível com o toolchain Gradle.
- Android Studio, versão estável mais recente.
- Android SDK com a plataforma do `targetSdk` atual e as build tools.
- Um dispositivo ou emulador com API 26 ou mais recente.
- `adb` no path.
- Python 3 com `jsonschema` para validar o contrato do backup: `python3 -m pip install -r scripts/requirements.txt`.
- `gitleaks` no path para `make secrets`.
- Sem variáveis de ambiente e sem segredos.

O Gradle wrapper é versionado e fixa o Gradle com o seu checksum; as versões de AGP, Kotlin, KSP e bibliotecas vivem em `gradle/libs.versions.toml`. O projeto é um único módulo `:app` com os pacotes de [`ARCHITECTURE.md`](./ARCHITECTURE.md); o manifesto desativa o backup automático do Android e `data_extraction_rules.xml` exclui todos os domínios. Os quality gates são verificações reais que falham, sem baseline: o Kotlin compila com `allWarningsAsErrors`; o Android Lint corre com `warningsAsErrors`, `abortOnError` e `checkReleaseBuilds`; o detekt lê `config/detekt/detekt.yml` e corre com resolução de tipos (`detektMain`, `detektTest`), por isso `!!`, `println` e `System.out` falham; o Spotless corre o ktlint a partir de `.editorconfig` e exige o cabeçalho SPDX em todo arquivo-fonte Kotlin. O ktlint e o detekt aceitam nomes em PascalCase nas funções `@Composable`, e o detekt não assinala como não usadas as funções `@Preview`. `make fmt` aplica a formatação; `make lint` verifica-a e corre a análise estática; `make check` corre docs, schema do backup, verificação de segredos, formatação, lint e testes unitários. `make test` corre também o teste de arquitetura Konsist e verifica pelo menos 80% de cobertura de linhas nos pacotes de domínio com Kover; a UI Compose, o código gerado e os adaptadores ficam excluídos. O `explicitApi()` continua adiado enquanto o projeto for o único módulo `:app`.

## Primeira execução

```sh
git clone <repository>
cd riffs
./gradlew assembleDebug
./gradlew installDebug
```

Abrir o projeto no Android Studio e correr a configuração `app` num dispositivo ou emulador. A aplicação abre no primeiro arranque quando não há dados; caso contrário, abre na lista de lembretes.

Se o SDK não for encontrado, criar `local.properties` com `sdk.dir=/caminho/para/Android/sdk`. Esse ficheiro é ignorado e nunca é commitado.

## Comandos do dia a dia

| Comando | Faz |
|---|---|
| `make check` | Docs, schema do backup, verificação de formato, lint e testes; correr antes de cada commit |
| `make test` | Testes unitários e de integração, teste de arquitetura e limiar de cobertura |
| `make lint` | Verificação de formato, detekt e Android lint |
| `make secrets` | Verificar a árvore de trabalho com gitleaks |
| `make fmt` | Aplicar formatação |
| `make run` | Construir e instalar a aplicação de debug no dispositivo ligado |
| `make build` | Construir o APK de debug |
| `./gradlew connectedDebugAndroidTest` | Testes instrumentados num dispositivo |

## Release e cadeia de fornecimento

O endurecimento da release — R8, mapping, assinatura, SBOM e verificação de dependências — passa para o 0.4.0 com a primeira release. O marco 0.1.0 entrega apenas o build, os quality gates e o Room.

- `./gradlew assembleRelease` constrói a release com minificação e redução de recursos. As keep rules do Room e do `kotlinx.serialization` vivem em `proguard-rules.pro`.
- A chave de assinatura nunca entra no repositório. O mantenedor guarda `keystore.properties` localmente (ignorado) e o ficheiro de mapping fora da árvore; uma release arquiva o `mapping.txt` em privado para manter as stack traces legíveis.
- `versionName` é SemVer e `versionCode` é `major × 10000 + minor × 100 + patch`; o checklist de release verifica ambos.
- A verificação de dependências usa o `gradle/verification-metadata.xml` versionado. Depois de uma alteração de dependência revista, atualiza-se com `./gradlew --write-verification-metadata sha256 help`.
- `./gradlew cyclonedxBom` produz o SBOM da release quando o plugin CycloneDX for adicionado com o trabalho de release no 0.4.0. O SBOM é anexado à release, não é commitado.

## Depuração

- **Logs:** filtrar o Logcat pela tag `Riffs`. Os logs levam IDs e códigos de erro, nunca URLs, títulos ou notas.
- **Base de dados:** usar o App Inspection / Database Inspector do Android Studio numa build de debug.
- **Alarmes:** `adb shell dumpsys alarm | grep io.github.creativedean.riffs` mostra os alarmes agendados e as janelas.
- **Doze:** `adb shell dumpsys deviceidle force-idle` e `adb shell dumpsys deviceidle unforce` reproduzem a entrega atrasada.
- **Permissões:** `adb shell pm revoke io.github.creativedean.riffs android.permission.POST_NOTIFICATIONS` reproduz o estado negado.
- **Fuso e relógio:** mudar nas definições do emulador; não depender do relógio da máquina.
- **Backup:** exportar para um ficheiro local, editar uma cópia e importá-la numa instalação descartável.

## Protótipo HTML

O protótipo da interface é um único ficheiro, `riffs-app.html`, guardado fora do repositório na pasta do projeto do Open Design: `~/Library/Application Support/Open Design/namespaces/release-stable/data/projects/75ea496d-8e8d-4c35-a036-cf134b4e2be9/`. É a referência visual de `docs/design-brief.md`; onde diferirem, valem os documentos.

- **Antes de uma alteração grande**, copiá-lo para `versoes/` nessa pasta como `riffs-app.antes-<alteração>.html` e acrescentar uma linha ao `LEIA-ME.md` de lá.
- **Antes de mudar um comportamento**, procurar a sua linha `D-` na secção 18 de `docs/prd.md`; uma decisão fechada só o mantenedor a altera.
- **Verificar** o script com `node --check` sobre o `<script>` extraído. As verificações visuais até agora correram no Chrome headless de desktop, não num emulador nem num dispositivo.

## Dados locais

Os dados reais vivem numa pasta ignorada (`temp/`) ou na sandbox da aplicação. Nunca são commitados. As fixtures do repositório são anonimizadas; os URLs apontam para `example.com`.
