# Public and file interfaces

> [Português](pt/api.md)


Riffs has no HTTP API and no server. Its public contract is the **backup file**: a JSON document the user exports and imports. The machine-readable contract is [`api/backup.schema.json`](../api/backup.schema.json).

## 1. Principles

- **Format:** JSON UTF-8, one document, no compression. Malformed UTF-8 is rejected instead of substituted.
- **Versioning:** `schemaVersion` is an integer. The MVP reads and writes version `1`; an unknown version is rejected. New recurrence frequencies (monthly or custom) or completion policies also require a new `schemaVersion`.
- **Identifiers:** canonical lowercase UUID strings, stable between export and restore.
- **Times:** instants in RFC 3339 UTC (`2026-11-15T18:00:00Z`); wall-clock values in local ISO without offset (`2026-11-15T18:00:00`) plus an IANA `zoneId` when the entity requires it.
- **No secrets:** the file contains no credentials or tokens.
- **Size:** the importer reads at most 5 MiB, rejecting a larger file before parsing it without buffering the whole file.

## 2. Errors

The importer uses stable, machine-readable codes. The interface maps them to [`ui-copy.md`](./ui-copy.md); the raw code is logged without the file's content.

| Code | Cause | Result | UI key |
|---|---|---|---|
| `invalid_json` | The file is not valid JSON or is not valid UTF-8 | No data changes | `import_error` |
| `unsupported_schema_version` | `schemaVersion` is missing or is not `1` | No data changes | `import_error` |
| `invalid_document` | The document fails the JSON Schema | No data changes | `import_error` |
| `duplicate_id` | Two entities share an ID | No data changes | `import_error` |
| `dangling_reference` | A reminder points to a non-existent item or rule | No data changes | `import_error` |
| `invalid_state` | Active item without `effectiveLocal`, completed item with `effectiveLocal`, item without a reminder or incoherent `status` | No data changes | `import_error` |
| `file_too_large` | The file is larger than 5 MiB | No data changes | `import_too_large` |
| `io_error` | The file cannot be read or written | No data changes | `import_error` |
| `schedule_error` | The data was restored, but rebuilding the notification schedule failed | Data restored; no rollback | `import_reschedule_error` |

An error message never contains the file path, the URL, the title or the notes.

Every code except `schedule_error` rejects the file before the transaction commits, so no data changes. `schedule_error` is returned after the commit as `RestoredWithoutSchedule`; the restored data stays in place and the rebuild is not retried automatically ([ADR 0012](./adr/0012-schedule-error-without-retry.md)).

## 3. Authentication and authorisation

Not applicable. The file is chosen by the user through Android's Storage Access Framework. The application does not request network access in the MVP.

## 4. Operations

### Export

- **Purpose:** write a complete backup of the source entities.
- **Input:** the destination URI; the picker suggests `riffs-YYYY-MM-DD-HHmm.json`, using the device's local time, and the export declares `application/json`.
- **Output:** a JSON document that meets the schema, with the same 5 MiB limit as import. The app reads items and reminders in a single Room transaction and serialises and validates the whole document with the same validator as import before opening the destination, so it never writes a document the app would refuse to restore. It writes a temporary file, copies it to the chosen URI and deletes the temporary file; when no temporary file is available it writes directly and validates the result. A failure while writing the temporary file or opening the destination leaves an existing backup untouched; only a failure after the destination is opened deletes the partial destination file. Platform failures such as a revoked Storage Access Framework permission (`SecurityException`) are mapped to `export_error` or `io_error` and never escape. A destination write failure is reported as `export_error` and the app does not claim the backup was written. If the direct-write fallback fails after opening the destination, the partial destination file is deleted; when deletion also fails, the error warns that a partial file may remain.
- **Errors:** `io_error`, `file_too_large`, plus `export_error` when the snapshot fails the same validation as import (no file is written). If the document exceeds 5 MiB, the export fails and does not write a partial file. The UI maps these to `export_error` and `export_too_large`; when a partial file may remain, it also shows `export_partial_warning`.
- **Before the picker:** the interface asks `readiness`, so no file is created when there is no data, the document is above the limit or it fails validation; `export` repeats the size and validation checks.
- **Idempotent:** yes; the same state produces the same document, except `exportedAt`. Arrays are sorted by stable ID (items by `id`, reminders by `itemId`, rules by `id`).

The document includes `items`, `reminders`, `recurrenceRules` and `preferences`. It does not include the notification schedule or occurrence history. Recurrence rules are exported from storage; the values of the `preferences` block are not stored yet, so an export carries the documented defaults. What the device records about itself (notification permission requested, last backup) is not part of the document.

### Import

- **Purpose:** restore a backup **replacing** the current operational data.
- **Input:** a JSON document from a picker that accepts `application/json` and `text/plain`; the declared MIME type is not trusted.
- **Output:** the restored state and the rebuilt schedule.
- **Errors:** all the codes in section 2.
- **Idempotent:** yes; importing the same document twice leaves the same state.

Import runs in a transaction: validate the schema, validate the semantic state, replace the current operational data, commit, then rebuild the schedule. A failure before commit rolls back; a failure after commit keeps the restored data and reports `schedule_error` without retrying automatically ([ADR 0012](./adr/0012-schedule-error-without-retry.md)). The user sees a summary before confirming; `check` reads and validates the file first, so an unusable one is refused without asking, and `import` validates it again.

The importer restores `items`, `reminders` and `recurrence_rules`. The `preferences` table does not store the values of its block yet, so the block is validated but not persisted, and what the device records about itself is left as it is. That limit is lifted when the preference values are stored. The optional item fields (`title`, `contentType` and `notes`) are exported and restored as written. `title` holds at most 200 code points and `notes` at most 10 000 (`maxLength` in the schema); the import rejects a file above either limit with `invalid_document` and leaves the data unchanged.

Semantic validation covers what the JSON Schema cannot see across arrays: an active item has a reminder with `effectiveLocal`; a completed item has `effectiveLocal` null, `lastCompletedAt` filled and `ruleId` null; `isPostponed = true` requires `effectiveLocal` not null; the MVP accepts only `interval = 1` and rejects `anchorDayOfMonth`; each rule is referenced by exactly one reminder; `updatedAt >= createdAt` on items, reminders and rules; `lastCompletedAt` is not in the future; the `zoneId` is a valid IANA zone (a region identifier, not a fixed offset); local dates and times are valid; there is no item without a reminder; a reminder's `ruleId` resolves to a rule; each URL is an absolute `http(s)` URL with a host, comparing the scheme case-insensitively, and at most 64 KiB in UTF-8 bytes, and the capture allow-list is not applied; a longer or host-less URL rejects the file with `invalid_document` (the JSON Schema `maxLength` counts code points, so the importer enforces the UTF-8 byte cap separately); IDs are canonical lowercase UUIDs, unique, and references resolve.

## 5. Compatibility

- **Additive change:** a new optional field is compatible within `schemaVersion = 1`. The schema allows additional properties and the reader ignores unknown fields at every object level. The export writes only the fields the current version knows, so ignored fields are not preserved ([ADR 0011](./adr/0011-additive-backup-fields.md)).
- **Breaking change:** removing a field, renaming, changing the type, changing the meaning or making an optional field required raises the `schemaVersion`. A field whose absence changes how known data is interpreted is not additive.
- **Unknown version:** rejected with `unsupported_schema_version`; the application never guesses.
- **Schema verification:** CI validates the schema file and a set of golden documents. A change to the schema and to the goldens is reviewed as code.
- **Encrypted envelope (P2):** not part of `schemaVersion = 1`; the MVP importer rejects it with `invalid_document`.
