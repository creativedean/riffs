# Processo do projeto

> [English](../process.md)


Como se contribui, versiona, constrói, publica e suporta o Riffs. Ver também [`ARCHITECTURE.md`](./ARCHITECTURE.md), [`security.md`](./security.md) e [`spec.md`](./spec.md).

## 1. Contribuições e governação

- **Licença:** `AGPL-3.0-or-later`; ver `LICENSE` e o [ADR 0008](./adr/0008-agpl-licence.md). O MVP é pessoal e não é publicado.
- **Sign-off:** nenhum. O mantenedor escreve e aprova as alterações.
- **Ficheiros do projeto:** `README.md`, `LICENSE`, `CONTRIBUTING.md`, `SECURITY.md`, `GOVERNANCE.md`, `CHANGELOG.md`, templates de issue e de pull request. O [`PRIVACY.md`](../../PRIVACY.md) é acrescentado antes da primeira distribuição pública.
- **ADRs** registam decisões difíceis de reverter, surpreendentes sem contexto e com um trade-off real.
- **Dependências** são declaradas apenas no version catalog e seguem a [`conventions.md`](./conventions.md) §1.6; o Dependabot propõe atualizações e o `dependency-review` verifica a allow-list de licenças. Uma release corre a auditoria de licenças.

## 2. Versões, commits e changelog

- **SemVer.** As versões ficam em `0.x` até os critérios do MVP no PRD serem cumpridos.
- **Cada marco termina numa versão:**

| Versão | Marco | Pronto quando |
|---|---|---|
| `0.1.0` | Esqueleto | A aplicação compila, testa e instala; o CI está verde |
| `0.2.0` | Captura e persistência | Guardar manualmente, listar, detalhar, editar, eliminar e avisar duplicados funcionam e persistem |
| `0.3.0` | Tempo e notificações | Recorrência diária/semanal, adiar, concluir e entrega aproximada funcionam |
| `0.4.0` | Partilha e exportação | Intent de partilha e exportação JSON funcionam |
| `0.5.0` | Consolidação do MVP | Todos os critérios P0 e os testes em dispositivo passam |
| `0.6.0` | Consolidação P1 | Importação (substituir), pesquisa, arquivo, suspensão, recorrência mensal e personalizada, e ações na notificação |
| `1.0.0` | MVP e P1 cumpridos | Os critérios do MVP, a consolidação P1 e o gate de prontidão estão assinados; P2 e P3 seguem depois de 1.0.0 |

- **Commits convencionais**, validados no CI pelo título do pull request, que se torna o commit do squash.
- **`CHANGELOG.md`** segue Keep a Changelog e é atualizado a partir dos commits convencionais na altura da release.
- **Promessa de compatibilidade:** `0.x` não tem promessa de compatibilidade. O JSON de backup mantém o seu `schemaVersion`; uma alteração disruptiva exige uma versão nova e um caminho de importação.
- **Migrações antes da importação:** até a importação chegar em 0.6.0, as migrações Room são apenas aditivas. Uma migração destrutiva bloqueia a release; exportar não é uma via de recuperação antes de a importação existir.

## 3. Ramos e revisão

- `main` está sempre publicável e protegido: o CI tem de passar.
- Ramos curtos com o nome `<tipo>/<issue>-<slug>` em minúsculas e com hífenes (por exemplo `feat/pao-123-naming-rules`), integrados por pull request com squash.
- Uma issue, um ramo, um agente, um pull request.
- Manter o diff em cerca de 400 linhas alteradas ou menos; dividir alterações maiores ou justificá-las no corpo do pull request.
- A revisão é cega: quem revê vê o diff, a issue e os testes.
- Cada pull request preenche o checklist.

## 4. Integração e entrega contínuas

O GitHub Actions corre em cada pull request e em cada push para `main`:

1. Checkout do repositório.
2. JDK exigido pelo toolchain Gradle (17 ou mais recente).
3. Cache do Gradle.
4. O job `secrets` verifica segredos com gitleaks em `.github/workflows/ci.yml`.
5. O `dependency-review` verifica as dependências novas contra a allow-list de licenças em cada pull request.
6. O CodeQL analisa Kotlin.
7. `make check` (docs, schema do backup, verificação de segredos, formato, lint e testes unitários).

Numa tag `v*`, o workflow corre o mesmo `make check`. O APK assinado é construído localmente pelo mantenedor, porque a chave de assinatura nunca entra no CI. O workflow falha se `make check` ou a verificação de segredos falhar. Antes de o Gradle wrapper existir, os passos executáveis são `make docs-check schema-check`, mais os jobs `secrets` e `dependency-review`; o CodeQL começa com o wrapper.

## 5. Releases

- Uma release começa numa tag `vX.Y.Z` em `main`, depois de o checklist de release passar.
- O APK é assinado com a chave pessoal do mantenedor; a chave nunca é commitada. `versionName` é SemVer e `versionCode` segue `major × 10000 + minor × 100 + patch`.
- O R8 minifica e reduz a release; as keep rules do Room e do `kotlinx.serialization` são revistas. O `mapping.txt` é arquivado em privado para manter as stack traces legíveis.
- O SBOM é gerado com CycloneDX e anexado à release, não é commitado. O checklist registra a auditoria de licenças, o hash do APK assinado e a política de privacidade.
- O manifesto da release mantém o auto-backup do Android desativado; a exportação JSON explícita continua a ser o caminho de recuperação.
- As notas de release vêm do `CHANGELOG.md`.
- O artefacto é instalado diretamente; não há loja no MVP.
- **Distribuição pública, quando acontecer:** GitHub Releases no repositório público, com o APK assinado e a tag `vX.Y.Z` a apontar para o código-fonte correspondente. O `PRIVACY.md` é publicado antes; F-Droid ou Google Play exigem uma nova decisão.
- O rollback é reinstalar o APK anterior e, se o esquema mudou, restaurar o backup exportado antes da atualização quando a importação existir; antes da importação, os dados são reintroduzidos a partir desse backup.

## 6. Suporte

Dúvidas e defeitos vão para as issues do GitHub do repositório público. O suporte é best effort para a última release. Versões `0.x` antigas não são suportadas.

## 7. Trabalhar com agentes

- Um agente por issue, um ramo curto. No máximo 2 issues ativas.
- Um agente revisor vê apenas o diff, a issue e os testes.
- A aprovação dos critérios «Done when» e do merge fica com o mantenedor.
- Os pull requests declaram se uma ferramenta de IA ajudou.
