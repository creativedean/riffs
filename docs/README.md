# Documentation index

> [Português](pt/README.md)


One document per subject. Link instead of copying.

| Document | Subject | Needed for |
|---|---|---|
| [`prd.md`](./prd.md) | Requirements, scope, product decisions (the specification) | All projects |
| [`ocd.md`](./ocd.md) | Operational concept | All projects |
| [`ux-specification.md`](./ux-specification.md) | Screens, flows and interaction | When there is an interface |
| [`spec.md`](./spec.md) | Points to the PRD, which is the specification (ADR 0001) | All projects |
| [`ARCHITECTURE.md`](./ARCHITECTURE.md) | Stack, modules, interfaces, layout | All projects |
| [`conventions.md`](./conventions.md) | Rules for code, data, interface, commits and documentation | All projects |
| [`testing.md`](./testing.md) | Test strategy, fixtures, what to cover | All projects |
| [`security.md`](./security.md) | Threats, data, secrets, checklist | All projects |
| [`process.md`](./process.md) | Versions, branches, CI, releases, support | All projects |
| [`development.md`](./development.md) | Run, build and debug locally | All projects |
| [`configuration.md`](./configuration.md) | Each setting and environment variable | When the product is configurable |
| [`data-model.md`](./data-model.md) | Entities, storage, migrations, derived data | When there is persisted data |
| [`api.md`](./api.md) | Backup file contract and public interfaces | When there is an API, CLI, events or files |
| [`extending.md`](./extending.md) | How to add an adapter, provider or plug-in | When there are extension points |
| [`design-brief.md`](./design-brief.md) | Look, feel, tokens, accessibility | When there is an interface |
| [`ui-copy.md`](./ui-copy.md) | Interface texts, tone, formats | When there is an interface |
| [`screens-and-lifecycle.md`](./screens-and-lifecycle.md) | Points to the UX Specification | When there is an interface |
| [`traceability.md`](./traceability.md) | Identifier owners and subject map | All projects |
| [`adr/`](./adr/) | Decisions that are hard to reverse | All projects |

A document that does not apply is deleted, its row is removed from here and the reason goes into an ADR (one ADR can cover several).
