# Configuração

> [English](../configuration.md)


Todas as definições, com o valor por omissão e a validação. Uma definição que não esteja aqui não existe.

| Nome | Onde | Por omissão | Valores válidos | Efeito |
|---|---|---|---|---|
| `theme` | Definições da UI | `system` | `system`, `light`, `dark` | Esquema de cor |
| `dateFormat` | Definições da UI | `system` | `system`, `dmy` | Apresentação de datas; `dmy` é `15 nov. 2026` |
| `defaultReminderTime` | Definições da UI | `09:00` | `00:00`–`23:59` | Hora inicial no formulário de criação |
| `appPackage` | Build | `io.github.creativedean.riffs` | Pacote Android válido | Identidade da aplicação |
| `minSdk` | Build | `26` | Inteiro | API mínima do Android |
| `targetSdk` | Build | Estável mais recente | Inteiro | API alvo do Android |
| `backupSchemaVersion` | Build | `1` | Inteiro | Escrito em todos os backups |
| `logLevel` | Build | `debug` em debug, `warn` em release | `debug`, `info`, `warn`, `error` | Verbosidade dos logs |
| `compileSdk` | Build | Estável mais recente | Inteiro | API Android usada para compilar |
| `versionName` | Build | `0.1.0` | SemVer | Versão legível |
| `versionCode` | Build | Derivado | Inteiro | `major × 10000 + minor × 100 + patch` |
| `allowBackup` | Build | `false` | Booleano | Auto-backup do Android; a exportação JSON é o caminho de recuperação |
| `dataExtractionRules` | Build | Cloud backup e transferência entre dispositivos desativados | Recurso XML | Política de extração explícita na API 31+ |
| `minify` / `shrinkResources` | Build | `true` em release | Booleano | R8 e redução de recursos |
| `sbom` | Build | Apenas release | Booleano | Documento CycloneDX gerado para a release |

## Precedência

1. Constantes de build (`minSdk`, `targetSdk`, `appPackage`, `backupSchemaVersion`, `logLevel`).
2. Preferências do utilizador (`theme`, `dateFormat`, `defaultReminderTime`).
3. Valores do sistema para locale e fuso, lidos no momento de uso.

Não há variáveis de ambiente nem configuração remota no MVP.

## Segredos

Nenhum. O MVP não tem credenciais, tokens nem chaves de servidor. Se uma integração futura precisar de um, é fornecido pelo armazenamento seguro da plataforma e nunca é registado ou commitado.

## Validação no arranque

- Uma preferência fora do intervalo volta ao valor por omissão, regista um código e mostra um aviso discreto; a aplicação não se recusa a arrancar.
- Uma constante de build em falta ou inválida falha no build, não em runtime.
- Um armazenamento de preferências em falta ou corrompido é reconstruído com os valores por omissão; a aplicação não perde itens nem lembretes.
- Uma base de dados de itens corrompida não é uma falha de preferências: a aplicação mostra o ecrã de recuperação e nunca apaga a base sem confirmação explícita. A eliminação de recuperação confirmada remove a base de dados e as preferências, pelo que o arranque seguinte usa os valores por omissão.
- O fuso é lido de `TimeZoneSource` no momento do cálculo; uma mudança de fuso atualiza o `zoneId` guardado, preservando a hora local. Um fuso desconhecido cai para a última zona conhecida e depois para UTC, preservando a hora local e registando um código.
