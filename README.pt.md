# Riffs

> [English](README.md)


Aplicação Android local-first que guarda links musicais e faz regressar cada um ao utilizador na data escolhida.

## Sobre este projeto

O Riffs é construído documentação-primeiro: **a especificação é escrita, revista e validada antes da primeira linha de código.** A versão inglesa é a canónica; esta é a tradução portuguesa.

A stack foi escolhida na fase de arquitetura, no [ADR 0005](./docs/pt/adr/0005-native-kotlin-stack.md). Um documento que não se aplica é apagado com um ADR, não fica vazio.

## Começar

1. Ler [`PRODUCT.pt.md`](./PRODUCT.pt.md), [`CONTEXT.pt.md`](./CONTEXT.pt.md) e [`docs/pt/prd.md`](./docs/pt/prd.md).
2. Consultar o índice em [`docs/pt/README.md`](./docs/pt/README.md).
3. Correr `make docs-check` até passar. Falha enquanto faltar uma tradução, um marcador, um link ou um documento obrigatório.
4. O mantenedor fecha um gate de prontidão privado antes de o código começar.

## Estrutura

| Caminho | Propósito |
|---|---|
| `CONTEXT.pt.md` | Glossário. A única fonte das palavras do domínio; a versão inglesa está em `CONTEXT.md` |
| `PRODUCT.pt.md` | Para quem é, porque existe, princípios |
| `LICENSE` | Texto da licença AGPL-3.0-or-later |
| `docs/pt/` | Documentação portuguesa, espelhando `docs/` |
| `docs/pt/adr/` | Decisões de arquitetura em português |
| `api/` | Schema e exemplo do ficheiro de backup |
| `scripts/` | Verificações de documentação e do schema |
| `.github/` | Templates de issue, pull request e CI |

## Licença

O projeto está licenciado sob a **GNU Affero General Public License v3.0 ou posterior** (`AGPL-3.0-or-later`). Ver [`LICENSE`](./LICENSE). O MVP é pessoal e não é publicado.
