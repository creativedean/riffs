# Riffs

> [Português](README.pt.md)


Android local-first application that stores music links and brings each one back to the user on the chosen date.

## About this project

Riffs is built documentation-first: **the specification is written, reviewed and validated before the first line of code.** English is canonical; Portuguese is the mirror in `docs/pt/` and the `*.pt.md` files. After the gate, work advances one vertical slice at a time, against documents that already say what, why and how.

The stack was chosen in the architecture phase, in [ADR 0005](./docs/adr/0005-native-kotlin-stack.md). A document that does not apply is deleted with an ADR; it is not left empty.

## Getting started

1. Read [`PRODUCT.md`](./PRODUCT.md), [`CONTEXT.md`](./CONTEXT.md) and [`docs/prd.md`](./docs/prd.md).
2. Read the index in [`docs/README.md`](./docs/README.md).
3. Run `make docs-check` until it passes. It fails while any marker, translation, link or required document is missing.
4. The maintainer closes a private readiness gate before code begins.

## Structure

| Path | Purpose |
|---|---|
| `CONTEXT.md` | Glossary. The only source of the domain's words |
| `PRODUCT.md` | Who it is for, why it exists, principles |
| `LICENSE` | AGPL-3.0-or-later licence text |
| `docs/` | One document per subject (see [`docs/README.md`](./docs/README.md)) |
| `docs/adr/` | Record of architecture decisions |
| `api/` | Backup schema and example document |
| `scripts/` | Documentation and schema checks |
| `.github/` | Issue, pull request and CI templates |

## Licence

The project is licensed under the **GNU Affero General Public License v3.0 or later** (`AGPL-3.0-or-later`). See [`LICENSE`](./LICENSE). The MVP is personal and is not published.
