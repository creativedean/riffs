# Data model

> [Português](pt/data-model.md)


The terms live in [`CONTEXT.md`](../CONTEXT.md). The naming and migration rules live in [`conventions.md`](./conventions.md). The backup contract lives in [`api.md`](./api.md).

## 1. Principles

- **Source data is mutable; derived data is rebuildable.** The source is the item, the reminder, the recurrence rule and the preferences. The `Pending`, `Overdue` and `Postponed` states, the next regular date, the notification schedule and the backup document are derived. `Item.status` is source and belongs to `items`.
- **Each entity has an owner module** that is the only one to write it. The other modules read through the owner's interface.
- **The MVP does not store occurrence history.** There is one effective occurrence per item; past occurrences are not stored.
- **Identifiers are stable.** They survive backup and restore and are never reused.
- **Times are local wall-clock time with a time zone.** The absolute instant is derived at scheduling time.

## 2. Entities

### `Item`

- **Purpose:** the stored content: a song, album, playlist or other link.
- **Owner:** `items`.
- **Type:** source.
- **Key:** `id` (UUID v4, internal and public in the backup).
- **Fields:**

| Field | Type | Required | Meaning |
|---|---|---|---|
| `id` | UUID | Yes | Stable identifier |
| `url` | text | Yes | Original URL, without surrounding spaces; parameters preserved |
| `title` | text | No | Written by the user, up to 200 characters; obtaining it from metadata is future work |
| `contentType` | enum `music`, `album`, `playlist`, `other` | No | Picked by the user; null when unknown |
| `notes` | text | No | Written by the user, up to 10 000 characters; null when none |
| `status` | enum `active`, `completed` | Yes | `suspended` and `archived` are P1 |
| `createdAt` | instant (UTC) | Yes | Creation |
| `updatedAt` | instant (UTC) | Yes | Last change |

- **Invariants:** `url` is a valid absolute URL with the `http` or `https` scheme; `id` never changes; `title` has at most 200 characters and `notes` at most 10 000, counted as Unicode code points; `updatedAt >= createdAt`; a deleted item is removed, not marked. In the MVP, every item has exactly one reminder. `status = completed` if and only if the reminder is one-off, `effectiveLocal` is null and `lastCompletedAt` is not null; `status = active` if and only if `effectiveLocal` is not null. No other combination is valid. `items` is the only module that writes `status`. The supported-service allow-list and the 64 KiB link cap (PRD FR-CAP-001 and FR-CAP-007) are capture policies, not storage invariants: a link the user explicitly confirmed may point to any `http(s)` host, and a navigation path is accepted with a warning.
- **Relations:** exactly one `Reminder` in the MVP, created by `reminders.createWithItem`. A future version may allow zero reminders, but that state requires its own state and does not exist in the MVP.

### `Reminder`

- **Purpose:** the scheduling that brings an item back, including the single effective occurrence.
- **Owner:** `reminders`.
- **Type:** source (the effective date is source because postponing can change it; the regular date is derived).
- **Key:** `itemId` (one reminder per item, unique).
- **Fields:**

| Field | Type | Required | Meaning |
|---|---|---|---|
| `itemId` | UUID | Yes | Owning item; unique |
| `ruleId` | UUID | No | Null in a one-off reminder |
| `effectiveLocal` | local date and time | No | The single next occurrence, in wall-clock time; null when a one-off reminder is completed |
| `zoneId` | IANA time zone | Yes | Zone of the last interpretation; updated to the device's current zone on change, preserving the local time |
| `isPostponed` | boolean | Yes | True while the effective date differs from the regular one |
| `lastCompletedAt` | instant (UTC) | No | Last completion |
| `createdAt` | instant (UTC) | Yes | Creation |
| `updatedAt` | instant (UTC) | Yes | Last change |

- **Invariants:** one row per item; an active reminder always has `effectiveLocal`; `isPostponed` is true only when `effectiveLocal` is not null; the effective occurrence and the regular one never coexist.
- **Relations:** belongs to an `Item`; zero or one `RecurrenceRule`.

### `RecurrenceRule`

- **Purpose:** the rule that calculates the regular occurrence.
- **Owner:** `reminders`.
- **Type:** source.
- **Key:** `id` (UUID v4).
- **Fields:**

| Field | Type | Required | Meaning |
|---|---|---|---|
| `id` | UUID | Yes | Stable identifier |
| `frequency` | enum `daily`, `weekly` | Yes | `monthly` and `custom` are P1 |
| `interval` | integer | Yes | 1 in the MVP; 1–99 when P1 opens |
| `anchorLocalDate` | local date | Yes | First date; fixes the day of the week in the weekly rule |
| `anchorLocalTime` | local time | Yes | Wall-clock time, for example 09:00 |
| `anchorDayOfMonth` | integer 1–31 | No | Monthly only (P1) |
| `advancePolicy` | enum `fixed` | Yes | `afterCompletion` is P2 |
| `createdAt` | instant (UTC) | Yes | Creation |
| `updatedAt` | instant (UTC) | Yes | Last change |

- **Invariants:** the daily and weekly rules have `interval = 1` in the MVP; the anchor time is valid; a monthly rule has `anchorDayOfMonth`; the policy is explicit.
- **Relations:** belongs to a `Reminder`; is deleted with it.

### `Preferences`

- **Purpose:** local preferences that change the presentation and the default time, and what this device records about itself.
- **Owner:** `preferences`.
- **Type:** source.
- **Key:** singleton (`id = 1`).
- **Fields:**

| Field | Type | Required | Meaning |
|---|---|---|---|
| `theme` | enum `system`, `light`, `dark` | Yes | Defaults to `system` |
| `dateFormat` | enum `system`, `dmy` | Yes | Defaults to `system` |
| `defaultReminderTime` | local time | Yes | Defaults to `09:00` |
| `updatedAt` | instant (UTC) | Yes | Last change |
| `notificationsRequested` | boolean | Yes | The system permission prompt has been shown; defaults to false |
| `lastBackupAt` | instant (UTC) | No | Last successful export; null when there is none |

- **Stored today:** `notificationsRequested` and `lastBackupAt`. They are facts about this device, so the backup does not carry them and an import keeps them. `theme`, `dateFormat`, `defaultReminderTime` and `updatedAt` are not stored yet; the export writes their defaults.
- **Invariants:** out-of-range values fall back to the default value and are logged as a code, never with personal data.

## 3. Relationship diagram

```
Item 1 ──── 1 Reminder (MVP) ──── 0..1 RecurrenceRule
  │
  └── status: active | completed

Preferences (singleton)

Derived, not stored:
  OccurrenceState = Pending | Overdue | Postponed | Complete
  RegularOccurrence (from the rule)
  NotificationSchedule (from the effective occurrence + time zone)
```

## 4. Derivation and rebuilding

This section describes the technical derivation; the product behaviour is in the PRD, section 7.

- **Regular occurrence:** `recurrence.regularAt(rule, at, zone)` calculates the next regular local date and time from the anchor, the frequency and the interval.
- **Effective occurrence:** stored in `Reminder.effectiveLocal`. It equals the regular one until the user postpones it. When the next regular occurrence arrives before an action, it replaces the effective one; the previous one disappears (there is no history).
- **Next event:** the scheduler always uses the earliest of `effectiveLocal` and the next regular occurrence, but only if it is in the future. If the postponed one is 20 November and the next regular one is 22 November, it schedules 20; when 20 fires without action, `nextEvent` returns 22 and the alarm is rescheduled; when 22 fires, `onAlarm` replaces `effectiveLocal` with 22, clears `isPostponed` and returns the 22 entry; `nextEvent` schedules the next regular one. If the postponed one is later than the regular one (25 against 22), `nextEvent` returns 22; the item's only alarm is the 22 one and an alarm at 25 never comes to exist. When 22 fires, it replaces the postponed one. If both have already passed, `rescheduleAll` normalises to the most recent regular one and schedules the next future one. This guarantees that the regular one never stops being scheduled.
- **Alarm key:** the occurrence is identified by the local date and time (`effectiveLocal`), not by an instant. The conversion to an instant happens only in the `Scheduler`, with the current zone. A time-zone change does not change the local key.
- **State:** derived on read from `effectiveLocal`, `isPostponed`, `lastCompletedAt` and `now`:
  - `Pending`: `effectiveLocal > now`.
  - `Overdue`: `effectiveLocal <= now` and the regular occurrence has not yet replaced it.
  - `Postponed`: `Pending` with `isPostponed = true`.
  - `Complete`: the one-off reminder was completed; in a recurring one, the next regular one is already the effective one.
- **Notification schedule:** derived from the next event; it is never stored as a second source of truth. It is rebuilt on startup, on a clock change, on a time-zone change, on application update, on permission change and on import.
- **Backup:** the exported document is derived from the source entities; it is not read back as live storage. Import replaces the source entities and rebuilds the schedule.

## 5. Migrations and backup

Table names are plural `snake_case` and columns are `camelCase`, following [`conventions.md`](./conventions.md) §1.18.

- The Room schema version starts at `1`. Migrations are numbered, tested against an anonymised database, and a published migration is never edited. Version `1` holds `items`; version `2` adds `reminders`, keyed by `itemId` with the item foreign key and `ON DELETE CASCADE`; version `3` adds `recurrence_rules` keyed by `id`, and `reminders.ruleId` references it (`null` for a one-off reminder); version `4` adds the single-row `preferences`; version `5` adds the nullable `title`, `contentType` and `notes` columns of `items`. The forms save `title` and `notes` without surrounding spaces and a blank field as null.
- Room exports its schema to `app/schemas/` (`exportSchema = true`), and that directory is versioned. A schema change is reviewed as code. The files are `app/schemas/<database>/<version>.json`, and version `1` is committed with the first entity. Migrations use `room-testing`; `fallbackToDestructiveMigration` is never used, and detekt fails the build on it.
- Migrations since 0.2.0 (versions `2` to `5`) are additive and keep every existing row; each one has a test from its old version to the latest schema. `RiffsDatabase` registers every additive migration in `MIGRATIONS` and every migration that does not preserve every row in `DESTRUCTIVE_MIGRATIONS`; `fallbackToDestructiveMigration` is never a substitute for either.
- A destructive migration is not run inside the database open. Before Room opens the file, `LocalData` reads the file's `user_version` and checks the destructive migrations that would run. If one is pending, the open returns `MIGRATION_REQUIRED` and the file stays on its old schema. The startup gate reads the old schema through plain SQLite, exports the same version 1 JSON backup with the same validator, and asks for confirmation. Only after the export succeeds and the user confirms does `LocalData.migrate()` reopen Room with the destructive migrations registered. If the export is cancelled or fails, the migration does not run, the old schema is kept, and the gate shows `export_error` (`export_too_large` or `export_partial_warning` when they apply). The exported backup is the recovery path: it is restored with the JSON import after the migration. Alarm and query paths leave the file alone while the migration is pending.
- The JSON backup has its own `schemaVersion`, independent of the Room version. Import validates the document against [`api/backup.schema.json`](../api/backup.schema.json) and then validates the semantic state (`invalid_state`) before touching the data. Unknown fields within `schemaVersion = 1` are ignored on import ([ADR 0011](./adr/0011-additive-backup-fields.md)); export writes only the fields the current version knows. URLs are validated as absolute `http(s)` with a host, comparing the scheme case-insensitively, and capped at 64 KiB in UTF-8 bytes; a host-less or longer URL is rejected with `invalid_document`. The capture allow-list is not applied, so a backup preserves links the user previously confirmed.
- Import is atomic before commit: validate, open a transaction, delete the current operational data and the preferences the backup carries, insert the backup and commit. A failure before commit rolls back; after commit, the restored data is kept and a failed schedule rebuild is reported as `schedule_error` without rollback or automatic retry ([ADR 0012](./adr/0012-schedule-error-without-retry.md)). The importer restores `items`, `reminders` and `recurrence_rules`; the `preferences` table does not store the values of its block yet, so the block is validated but not persisted, and what the device records about itself is left as it is. The optional item fields (`title`, `contentType` and `notes`) are exported and restored as written; an unknown `contentType` value is rejected with `invalid_document`. A `title` or `notes` above its limit is rejected with `invalid_document`; the form does not accept it, and the backup schema declares it as `maxLength`, which counts code points like the form and the importer. A rule with `interval = 1` in the MVP, no `anchorDayOfMonth`, referenced by exactly one reminder, and a completed item's reminder without a rule are semantic checks (`invalid_state`).
- The export includes `schemaVersion`, `exportedAt`, `Item`, `Reminder`, `RecurrenceRule` and `Preferences`, with stable IDs and local wall-clock times. It does not include the notification schedule or occurrence history.
- A database that cannot be opened or migrated, or a query that returns `SQLITE_CORRUPT`/`SQLITE_NOTADB`, is never deleted or recreated silently. An ordinary query error is an operation error, not corruption. A temporary open failure (FR-BKP-007) is not corruption either: the screen offers only retry and nothing removes the file. The recovery screen offers retry and a confirmed destructive delete; the corrupt file is kept until the confirmation, deletion removes the database and the preferences, and backup restore is the P1 recovery path.
- Enumerations are stored as a stable string value, never as `ordinal`; the type converter is explicit and tested. An ordinal is positional and breaks when the enum is reordered, and changing a stored value is a migration.

## 6. Retention, export and deletion

- **Retention:** data stays on the device until the user deletes it or uninstalls the application. There is no retention on a server.
- **Deleting an item:** delete the reminder and the rule in the same transaction, cancel the alarm and remove the notification.
- **Deleting all data:** import with "replace" replaces the operational data. A dedicated "delete everything" action in Settings is P1; the recovery screen's destructive delete (FR-BKP-007) exists only when the database cannot be opened.
- **Export:** initiated by the user, to a destination chosen through the Storage Access Framework. The file may contain personal data; the interface says so.
- **Uninstall:** removes the local data. Only an exported backup can restore it.
- **No history:** completed occurrences are not retained beyond `lastCompletedAt`; `Missed` and `Ignored` only return with history (P2).
