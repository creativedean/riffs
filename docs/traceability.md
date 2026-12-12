# Traceability

> [Português](pt/traceability.md)


Identifiers are stable, unique and never reused. An identifier that changes meaning is a new identifier.

## 1. Prefix owners

| Prefix | Owner | Format | Notes |
|---|---|---|---|
| `FR-CAP-###` | [`prd.md`](./prd.md) | `FR-CAP-001` | Capture and creation of items |
| `FR-SCH-###` | [`prd.md`](./prd.md) | `FR-SCH-001` | Scheduling and recurrence |
| `FR-OCC-###` | [`prd.md`](./prd.md) | `FR-OCC-001` | Occurrence management |
| `FR-MGT-###` | [`prd.md`](./prd.md) | `FR-MGT-001` | Consultation and organisation |
| `FR-NOT-###` | [`prd.md`](./prd.md) | `FR-NOT-001` | Notifications |
| `FR-DAT-###` | [`prd.md`](./prd.md) | `FR-DAT-001` | Local storage |
| `FR-BKP-###` | [`prd.md`](./prd.md) | `FR-BKP-001` | Backup and recovery |
| `FR-SPT-###` | [`prd.md`](./prd.md) | `FR-SPT-001` | Spotify integration |
| `FR-GDR-###` | [`prd.md`](./prd.md) | `FR-GDR-001` | Google Drive integration |
| `BR-###` | [`prd.md`](./prd.md) | `BR-001` | Business rules |
| `NFR-###` | [`prd.md`](./prd.md) | `NFR-001` | Non-functional requirements |
| `D-###` | [`prd.md`](./prd.md) | `D-001` | Product decisions |
| `SCR-###` | [`ux-specification.md`](./ux-specification.md) | `SCR-001` | Screens. Only the UX defines them. |
| `CMP-###` | [`design-brief.md`](./design-brief.md) | `CMP-001` | Interface components |
| `R-##` | [`ocd.md`](./ocd.md) | `R-01` | Operational risks |
| `ADR NNNN` | [`adr/`](./adr/) | `0002` | Decisions that are hard to reverse |

## 2. Rules

- A requirement has an `FR-*`; a business rule has a `BR-*`; a non-functional requirement has an `NFR-*`.
- A screen has a `SCR-*` defined only in the UX Specification. The PRD references it, it does not redefine it.
- A product decision has a `D-*` in the PRD. An architecture decision has an ADR.
- A test cites the requirement it verifies, for example `TEST-FR-OCC-001`; it does not create a new requirement.
- An issue cites the requirement or the screen it implements. The issue number lives in the GitHub issue tracker.
- A removed identifier is not reused.

## 3. Where to look

| Subject | Document |
|---|---|
| Problem, vision, principles, non-goals | [`PRODUCT.md`](../PRODUCT.md) |
| Domain terms | [`CONTEXT.md`](../CONTEXT.md) |
| Requirements, scope, rules, states, decisions | [`prd.md`](./prd.md) |
| Screens, flows, interface states | [`ux-specification.md`](./ux-specification.md) |
| Operational concept, modes, scenarios | [`ocd.md`](./ocd.md) |
| Architecture, stack, modules, seams | [`ARCHITECTURE.md`](./ARCHITECTURE.md) |
| Entities, keys, migrations, derived data | [`data-model.md`](./data-model.md) |
| Backup file contract | [`api.md`](./api.md) |
| Security and privacy | [`security.md`](./security.md) |
| Tests | [`testing.md`](./testing.md) |
| Process, releases | [`process.md`](./process.md) |
