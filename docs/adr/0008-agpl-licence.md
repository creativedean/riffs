# The licence is AGPL-3.0-or-later

> [Português](../pt/adr/0008-agpl-licence.md)


**Status:** Accepted

## Context

Riffs is a local Android application with no server, no account and no network in the MVP. Its source will be public before the first distribution. A licence had to be chosen before publishing: it determines what others may do with the code, whether modifications must be shared, and which third-party dependencies remain compatible.

The realistic alternatives were a permissive licence (MIT or Apache-2.0), a copyleft licence (AGPL-3.0-or-later) and a proprietary licence.

## Decision

The project is licensed under the **GNU Affero General Public License, version 3 or later** (`AGPL-3.0-or-later`).

Every source file carries `// SPDX-License-Identifier: AGPL-3.0-or-later`. The full text lives in [`LICENSE`](../../LICENSE).

## Alternatives considered

- **MIT:** the simplest permissive option, but it lets a modified version be distributed without sharing the changes; it does not match the intent of keeping the project and its derivatives open.
- **Apache-2.0:** permissive with an explicit patent grant, but the same limitation on derived source.
- **Proprietary:** would keep the code closed and conflict with publishing the repository as the source of the application.

## Consequences

- Public distribution must offer the corresponding source under the same licence.
- Dependency licences must remain compatible with AGPL-3.0-or-later; the release checklist includes that audit.
- The licence is a project-wide commitment: changing it later requires the agreement of the copyright holders and a new ADR.
- The SPDX header is required in every Kotlin file; Spotless enforces it.
