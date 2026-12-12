# Extending Riffs

> [Português](pt/extending.md)


How to add an implementation at a seam (adapter, provider, importer, plug-in) without touching the core.

## 1. The seams

| Seam | Purpose | Interface |
|---|---|---|
| `Scheduler` | Turn the effective occurrence into a platform alarm | `schedule`, `cancel`, `rescheduleAll` |
| `Clock` | Supply the current instant | `now(): Instant` |
| `TimeZoneSource` | Supply the current zone | `current(): ZoneId` |
| `FileGateway` | Read and write the backup file | `openRead`, `openWrite` |
| `IdGenerator` | Create stable identifiers | `newId(): String` |
| `MetadataProvider` | Future link metadata, starting with Spotify | `fetch(url): Metadata?` |
| `Logger` | Structured logs without personal data | `event(code, fields)` |

The interfaces live next to their consumer. [`ARCHITECTURE.md`](./ARCHITECTURE.md) names the current implementations and the fakes used in tests.

## 2. Adding an implementation

1. Create the implementation next to the adapter package; do not edit the caller.
2. Implement the interface exactly.
3. Add it to the seam's contract suite; it must pass unchanged.
4. Add recorded or synthetic fixtures; never real data.
5. Document its settings in [`configuration.md`](./configuration.md) and any new term in [`CONTEXT.md`](../CONTEXT.md).
6. Apply the [`security.md`](./security.md) checklist to every input and outbound call.
7. If the choice is hard to reverse or surprising, write an ADR.

## 3. What an implementation must not do

- Write directly into another module's tables.
- Log URLs, titles, notes, tokens or file contents.
- Bypass the single outbound gateway or add network access to the MVP.
- Change the meaning of a stable ID or reuse a removed ID.
- Edit a released Room migration.
- Assume the network is available or that a notification was delivered.
