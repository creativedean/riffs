# Additive backup fields are ignored within a schema version

> [Português](../pt/adr/0011-additive-backup-fields.md)


**Status:** Accepted

## Context

[`api.md`](../api.md) §5 promises that a new optional field is compatible within `schemaVersion = 1` and that the reader ignores it. The decoder rejected unknown keys and [`api/backup.schema.json`](../../api/backup.schema.json) set `additionalProperties: false` on every object, so an older reader refused an additive document. The contract had to choose between forward-compatible additive reads and a strict, version-bumped format.

## Decision

A version 1 document keeps the same `schemaVersion` when a change only adds optional fields. The reader ignores unknown properties at every object level, the schema allows additional properties, and the export writes only the fields the current version knows.

Removing, renaming, retyping or changing the meaning of a field, or making an optional field required, still raises `schemaVersion`. An unknown `schemaVersion` is still rejected with `unsupported_schema_version`.

The ignored fields are not preserved on a later export. A field whose absence changes how the known data is interpreted is therefore not additive and must raise `schemaVersion`.

## Alternatives considered

- **Strict schema:** keep `additionalProperties: false` and reject unknown fields. It catches typos in optional fields and cannot drop an unrecognised field on export, but every additive field needs a new `schemaVersion`, and an older reader rejects a document from a newer writer that still claims version 1.
- **Preserve unknown fields through import:** keep them and write them back on export. It avoids the drop, but the application replaces state entity by entity and has nowhere to store unknown data before the matching domain fields exist; it would leak the wire format into the domain.

## Consequences

- Tests cover unknown properties at the document, item, reminder and preferences levels, and a schema golden includes an additive document.
- A typo in an optional field is ignored instead of rejected; validation tests and the schema stay the guard for known fields.
- Importing a newer additive backup into an older version and exporting it again loses the fields that version did not know.
