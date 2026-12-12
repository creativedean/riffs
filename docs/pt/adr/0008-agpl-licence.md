# A licença é AGPL-3.0-or-later

> [English](../../adr/0008-agpl-licence.md)


**Estado:** Aceite

## Contexto

O Riffs é uma aplicação Android local, sem servidor, conta ou rede no MVP. O código-fonte será público antes da primeira distribuição. Era preciso escolher uma licença antes de publicar: ela determina o que outros podem fazer com o código, se as alterações têm de ser partilhadas e que dependências de terceiros continuam compatíveis.

As alternativas realistas eram uma licença permissiva (MIT ou Apache-2.0), uma licença copyleft (AGPL-3.0-or-later) e uma licença proprietária.

## Decisão

O projeto é licenciado sob a **GNU Affero General Public License, versão 3 ou posterior** (`AGPL-3.0-or-later`).

Todos os ficheiros de código levam `// SPDX-License-Identifier: AGPL-3.0-or-later`. O texto completo está em [`LICENSE`](../../../LICENSE).

## Alternativas consideradas

- **MIT:** a opção permissiva mais simples, mas permite distribuir uma versão alterada sem partilhar as alterações; não corresponde à intenção de manter o projeto e os derivados abertos.
- **Apache-2.0:** permissiva, com concessão explícita de patentes, mas com a mesma limitação sobre o código derivado.
- **Proprietária:** manteria o código fechado e entraria em conflito com publicar o repositório como fonte da aplicação.

## Consequências

- A distribuição pública tem de oferecer o código-fonte correspondente sob a mesma licença.
- As licenças das dependências têm de continuar compatíveis com AGPL-3.0-or-later; a checklist de release inclui essa auditoria.
- A licença é um compromisso de todo o projeto: mudá-la mais tarde exige o acordo dos titulares dos direitos e um novo ADR.
- O cabeçalho SPDX é obrigatório em todos os ficheiros Kotlin; o Spotless verifica-o.
