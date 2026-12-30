# Architecture

> [Português](pt/ARCHITECTURE.md)


The vocabulary lives in [`CONTEXT.md`](../CONTEXT.md). The decisions that are hard to reverse live in [`adr/`](./adr/). The data lives in [`data-model.md`](./data-model.md), the backup contract in [`api.md`](./api.md) and the extension points in [`extending.md`](./extending.md).

## Shape

Riffs is a single-process Android application. It stores everything in a local Room database and has no backend.

Outside the boundary:

- **The user**, through the interface and the Android share sheet.
- **The Android system**, which delivers share intents, notifications, alarms, boot and time-change events, and the file picker.
- **A file destination**, chosen by the user to export and import the backup.
- **Spotify and Google Drive**, future and optional integrations; neither is required for the MVP.

```
┌──────────────┐      share intent      ┌──────────────────────────────┐
│ Other apps   │ ─────────────────────> │                              │
└──────────────┘                        │            Riffs             │
┌──────────────┐      notification      │  UI ── modules ── Room       │
│ Android OS   │ <───────────────────── │        │                     │
└──────────────┘                        │        └── AlarmManager      │
┌──────────────┐       JSON file        │                              │
│ Picker       │ <────────────────────> │                              │
└──────────────┘                        └──────────────────────────────┘
```

## Stack

| Topic | Choice | Decision |
|---|---|---|
| Language and runtime | Kotlin on the JVM/ART | [ADR 0005](./adr/0005-native-kotlin-stack.md) |
| Interface | Jetpack Compose with Material 3 | [ADR 0005](./adr/0005-native-kotlin-stack.md) |
| Storage | Room on SQLite | [ADR 0005](./adr/0005-native-kotlin-stack.md) |
| Presentation | UDF: `ViewModel` + immutable `UiState` | [ADR 0005](./adr/0005-native-kotlin-stack.md) |
| Dependency injection | Manual by constructor, `AppContainer` | [ADR 0005](./adr/0005-native-kotlin-stack.md) |
| Build | Gradle, Kotlin DSL, version catalog | [ADR 0005](./adr/0005-native-kotlin-stack.md) |
| Time | `java.time` | [ADR 0003](./adr/0003-wall-clock-recurrence.md) |
| Scheduling | `AlarmManager.setAndAllowWhileIdle` + recovery | [ADR 0006](./adr/0006-inexact-alarm-scheduling.md) |
| Backup | Versioned JSON + `kotlinx.serialization` | [ADR 0005](./adr/0005-native-kotlin-stack.md) |
| Tests | JUnit 4, Truth, Turbine, Compose UI test, Robolectric, instrumented tests | [ADR 0005](./adr/0005-native-kotlin-stack.md) |

`minSdk` is 26. The `targetSdk` follows the latest stable at the time of implementation. Library versions live in the version catalog, never in prose.

The test stack stays on JUnit 4 with Truth, Turbine and Robolectric until 0.5.0; JUnit 5/6 is re-evaluated at MVP consolidation ([ADR 0005](./adr/0005-native-kotlin-stack.md)).

The build starts as one Gradle module (`:app`); the modules below are packages with the boundaries in this document. [ADR 0010](./adr/0010-module-layout.md) records the decision and the trigger for splitting into more Gradle modules.

## Modules

Modules are deep: a small interface that hides a lot. A module name is a stable English identifier, short and without generic suffixes; when it corresponds to a term in `CONTEXT.md`, it uses that term's identifier. The package may be the plural or short form (`items` for `Item`, `recurrence` for `RecurrenceRule`). Technical module names (`capture`, `share`, `schedule`, `preferences`, `ui`) are in the repository structure and are not domain terms; `notification` corresponds to the term `Notification`. Never `utils`, `common`, `helpers`, `manager` or `service`.

### `capture`

- **Purpose:** turn shared or typed text into a validated link, check the supported-service list and detect an equivalent link already stored, on creation and on edit.
- **Interface:** `capture(raw: String, allowUnknownDomain: Boolean = false): CaptureResult` — `Accepted(url, duplicateOf: ItemId?, navigationWarning: Boolean)`, `NeedsDomainConfirmation(url)` or `Rejected(urlError)`; `extract(text, html, decodeHtml): SharedContent` — `Link(url)`, `NoLink(text)` or `TooLarge`, for a shared text.
- **Owns:** nothing persisted.
- **Depends on:** `reminders` to look for duplicates and to store the use cases' writes, `recurrence` for the repeat choice the forms save, `items` for the item status the use cases read, `schedule` for `AlarmSync` (the forms ask for the alarm to be brought in line after a write), and `database` for `StorageFailure`.
- **Hides:** URL extraction, `EXTRA_TEXT`/`EXTRA_HTML_TEXT` precedence, the allow-list from PRD FR-CAP-007, navigation-path warning, whitespace and case rules, duplicate comparison.
- **Status:** the manual create screen uses `Accepted(url, navigationWarning)`; the duplicate warning is not part of `Accepted`: `Capture.isSameLink` holds the comparison and `Duplicates.find(url, excludingItemId)` reads the saved links through `reminders` (`items` stays behind it), so create and edit warn alike and an edit never matches its own item. The empty Link field is reported as `link_required` by the form, not by `capture`. The use cases behind the forms (`CreateReminder`, `EditReminder`, the form check) live in this package, free of `android.*` UI types; the view models only call them.

### `items`

- **Purpose:** own the life of an `Item`: insert, read, edit, complete and delete.
- **Interface:** `observeAll(): Flow<List<Item>>`, `get(id): Item?`, `update(id, change)`, `complete(id)`, `delete(id)`.
- **Internal ports:** `insert(url, details: ItemDetails): ItemId`, only for `reminders.createWithItem`; `restoreAll(items: List<Item>)`, only for `backup.import`.
- **Owns:** the `items` table, including `Item.status`.
- **Depends on:** Room, `Clock`, `IdGenerator`.
- **Hides:** persistence, mapping, state transitions, cascade rules.

`insert` and `restoreAll` are not called by the UI. Creation goes through `reminders.createWithItem`; restoration goes through `backup.import`. `restoreAll` replaces the table and preserves `id`, `createdAt`, `updatedAt` and `status`. `complete` is the only domain path that writes `Item.status = completed`; `restoreAll` restores the exported value on an import.

### `reminders`

- **Purpose:** own the reminder, the recurrence rule and the single effective occurrence; expose creation, postpone and complete.
- **Interface:** `createWithItem(url, firstLocal: LocalDateTime, zoneId, rule: RecurrenceRule?, details: ItemDetails): ItemId`, `edit(itemId, draft: ItemDraft, firstLocal, zoneId, rule: RecurrenceRule?): Boolean`, `postpone(itemId, untilLocal, zoneId)`, `complete(itemId)`, `state(itemId): OccurrenceState`, `observeAgenda(): Flow<List<AgendaEntry>>`, `observeDetail(itemId): Flow<ReminderDetail?>`, `rescheduleAll()`, `onAlarm(itemId, occurrenceLocal: LocalDateTime): AgendaEntry?`, `nextEvent(itemId): LocalDateTime?`.
- **Internal port:** `restoreAll(reminders: List<Reminder>, rules: List<RecurrenceRule>)`, only for `backup.import`.
- **Owns:** the `reminders` and `recurrence_rules` tables, including the effective local date, the postponed flag and the last completion.
- **Depends on:** `items`, `recurrence`, `Clock`, `TimeZoneSource`, Room.
- **Hides:** the single-effective-occurrence invariant, the fixed-calendar advance and the rule that the postponed occurrence never coexists with the regular one.
- **Agenda order:** `observeAgenda` joins each item with its reminder and the frequency of its rule (`observeDetail` does the same) and does not sort. The list rule is applied in Kotlin: active entries are ordered by the instant their effective local date denotes, nearest first, then grouped as overdue, today, tomorrow, next 7 days and later, each day read in the entry's own zone; completed entries come last, latest completion first (FR-MGT-001, FR-MGT-002).
- **Detail:** `observeDetail` joins one item with its reminder (URL, title, content type, notes, status, effective local date and zone, postponed flag, last completion and the save instant) and emits null when the item does not exist or is deleted. The occurrence state shown on the detail (pending, overdue, postponed or completed) is derived in Kotlin at the time of reading: a completed item is completed; an effective local date already reached in the reminder's own zone is overdue, even when postponed; otherwise it is postponed or pending (FR-MGT-003).
- **Delete:** the detail asks for confirmation (SCR-008) and then calls `delete(itemId)`, which removes the item, its reminder and its rule in one transaction; the reminder row also goes with the item through the foreign-key cascade, so no occurrence history remains (FR-MGT-005). A storage failure leaves both rows in place and the detail shows `delete_error`; success makes `observeDetail` emit null, and the detail returns to the list. After the delete commits, the container cancels the item's alarm and dismisses its notification through `Alarms.cancel`; an alarm that still fires for a deleted item presents nothing (see Concurrency).

`createWithItem` is the only creation path in the MVP. It opens a Room transaction, calls `items.insert` and writes the reminder and the rule; if any part fails, everything rolls back. There is no public path that creates an item without a reminder. `edit` is the only path that changes the content and the schedule of an existing item (FR-MGT-004, FR-SCH-007): in one Room transaction it calls `items.updateContent` and replaces the effective local date and the zone of the single reminder, so a failure keeps both as they were and an edit never adds a reminder. The identifier, the save date and the completion are kept; `updatedAt` moves on both rows. The same transaction writes the rule the form asks for, anchored on the new date: while neither the date nor the frequency changes, the stored rule and the postponed flag stay, so editing only the content never moves the series. Otherwise the rule is created, updated in place (same identifier) or removed; a rewritten rule makes the date a regular occurrence again, so the postponed flag is cleared. The edit screen shows `edit_rule_notice` before such a change to the repetition. A rule the MVP does not support is a programming error: `createWithItem` and `edit` reject it with `IllegalArgumentException` before writing. Keeping the stored schedule unchanged is valid even when it is already in the past, so an overdue reminder can have its link edited. **A completed item is not editable** (product decision): it has no effective local date, so an edit would store a schedule on a `completed` item, a state the backup validator rejects as `invalid_state` on import. The detail hides the Edit action for it, `EditReminder` returns `NotEditable` without storing anything, and the edit screen shows `edit_completed_notice` if it is reached anyway. To act on a completed item again, create a new reminder. `restoreAll` replaces the tables and preserves all exported fields, including IDs, `isPostponed`, `zoneId` and `lastCompletedAt`. A write the database refuses leaves `createWithItem` and `edit` as a `StorageFailure` from the `database` package, so the use cases in `capture` map it to a storage error without importing `android.*`.

`complete` (SCR-005, FR-OCC-002) opens a Room transaction, sets `lastCompletedAt` to now, clears `isPostponed`, records the device zone and, on a one-off reminder, clears `effectiveLocal` and calls `items.complete` to close the item; on a recurring one, it sets `effectiveLocal` to the first regular occurrence after now, compared as instants, and keeps the item active. Completing before the regular occurrence is due therefore keeps its date, and completing again never skips one. It returns false, storing nothing, when the item has no reminder or is already completed. The two tables commit or roll back together. After the commit, the container cancels the current alarm and dismisses the notification through `Alarms.cancel`, then schedules the next event with `Alarms.sync`. The detail confirms with `complete_success`; a failed write shows `complete_error` and leaves the item and the occurrence as they were.

`postpone` (SCR-006, FR-OCC-001) opens a Room transaction and moves only the effective occurrence: it sets `effectiveLocal` to the chosen moment, `isPostponed` to true and `zoneId` to the device zone the moment was read in (the zone of the last interpretation, [ADR 0007](./adr/0007-calculation-zone.md)) and moves `updatedAt`; the rule and the last completion stay as they were, so a second occurrence never exists. It returns false, storing nothing, when the item has no reminder or is completed. The `capture` use case `PostponeReminder` first validates the moment with the same rule as the first reminder (a past moment is `past_date`, a missing date is `date_required`), then stores it and syncs the item's alarm, so the alarm follows the new date. The quick options of the screen come from the pure `postponeOptions`: "later today" is three hours ahead rounded up to the next full hour and is offered only while it stays on the same day; "tomorrow" and "in 7 days" use the default reminder time. Undo after a quick option is deferred: it needs a snackbar the application does not have yet.

A recurring reminder **advances** without user action: when the latest regular occurrence already reached is later than `effectiveLocal`, or arrived after a postponement (the reminder's `updatedAt` marks when that was made), it replaces `effectiveLocal`, clears `isPostponed`, records the device zone and moves `updatedAt`. A postponement made after that occurrence arrived is kept. A one-off reminder never advances.

`onAlarm` receives the **local key** of the occurrence, not an instant. It advances the reminder and then returns the current entry when the key is the effective date, either the one stored before the advance or the one after it:

- an effective occurrence with no newer regular one returns its own entry; if it is a postponed occurrence earlier than the regular, `nextEvent` schedules the regular;
- the key of a regular occurrence that has just arrived returns its entry. The regular always wins when it arrives, even if the postponed one is later; there is no second alarm for the postponed one, because the `Scheduler` always keeps a single alarm per item;
- the key of a postponed occurrence that was delivered late, after a regular one arrived, returns the regular's entry.

An old alarm that matches neither date is ignored.

`nextEvent` returns the earliest **future** local date between the effective one and the next regular; a one-off reminder whose date has passed has none. It never returns a date in the past, so that it does not reschedule in a loop.

`rescheduleAll` advances each recurring reminder before scheduling, so a device switched off for several occurrences ends on the latest one, with the next one scheduled and no catch-up notification. It also runs when the application is first shown in a process.

Transport types between modules: `ItemDraft` (`url`, `details`), `ItemDetails` (`title?`, `contentType?`, `notes?`), `RecurrenceDraft` (`frequency`, `interval`, `anchorLocalDate`, `anchorLocalTime`) and `AgendaEntry` (`itemId`, `url`, `status`, `effectiveLocal?`, `zoneId`, `isPostponed`, `lastCompletedAt?`, `frequency?`, `title?`, `contentType?`).

`capture` prefers `EXTRA_TEXT`; when it is absent it uses the decoded `EXTRA_HTML_TEXT`, takes the first `http(s)` URL, trims trailing `.,;:!?)]}` and rejects input above 64 KiB with `share_too_large`. A host outside the allow-list returns `NeedsDomainConfirmation`; the UI asks, and a confirmed retry calls `capture` with `allowUnknownDomain = true`. When no URL is found, it returns `Rejected(invalid_url)` and the UI fills the Link field with the received text so the user can correct it. The same 64 KiB cap applies to the manual Link field, returning `Rejected(invalid_url)` above it. The same duplicate comparison runs when an edit changes the link. A navigation path returns `Accepted` with `navigationWarning = true`; saving remains allowed.

### `recurrence`

- **Purpose:** calculate dates from a rule, without touching storage.
- **Interface:** `next(rule, after: LocalDateTime, zone: ZoneId): Result<LocalDateTime>`, `regularAt(rule, at: LocalDateTime, zone: ZoneId): LocalDateTime?`, `isValid(rule): Boolean`.
- **Rule shape:** `RecurrenceRule(frequency: DAILY | WEEKLY, interval, anchorLocalDate, anchorLocalTime)`. `next` is the first occurrence strictly after `after`, counted from the anchor and never from a previous result; `isValid` accepts only `interval = 1` in the MVP, and `next` returns a failure (`InvalidRecurrenceRule`) for any other rule instead of throwing or looping. A non-existent spring hour moves to the first valid time after the gap (02:00 in Europe/Lisbon). `regularAt` is the last occurrence not after `at`, or null before the anchor or for an unsupported rule. `RecurrenceChoice` (`NONE | DAILY | WEEKLY`) is what SCR-004 offers and builds the rule from the first occurrence; the section is a radio group embedded in the create and edit forms (CMP-011), holds no state; `CreateReminder` and `EditReminder` store the choice as the rule through `reminders`.
- **Owns:** nothing persisted.
- **Depends on:** `java.time`.
- **Hides:** daily and weekly arithmetic, the monthly anchor day (P1), the non-existent hour in spring and the ambiguous one in autumn, time zone changes.

### `share`

- **Purpose:** receive share intents from Android and deliver the content to `capture`.
- **Interface:** an exported activity that accepts `ACTION_SEND` of text and returns the pre-filled capture screen.
- **Owns:** nothing persisted.
- **Depends on:** `capture`, the create form in `ui`, the open-reminder intent of `notification`, Android intent APIs.
- **Hides:** intent reading, MIME, cancellation and cold start.
- **Behaviour:** `ShareActivity` accepts `text/plain` and `text/html` and hosts the create form, with `shared_from` naming the referrer application or `shared_from_unknown`. The HTML fallback is decoded without rendering: a link's `href` counts as part of its text, and a blank `EXTRA_TEXT` counts as absent. Saving, or opening the duplicate, starts `MainActivity` on that reminder's detail; cancel and back return to the source application. A share above 64 KiB shows the `share_too_large` dialog, which closes the activity.

### `schedule`

- **Purpose:** translate the next event — the effective occurrence or the regular one, whichever comes first — into a platform alarm and cancel it when it changes.
- **Interface:** `Scheduler.schedule(itemId, occurrenceLocal: LocalDateTime)`, `cancel(itemId)`, `rescheduleAll()`; a receiver for alarm, boot and time changes.
- **Owns:** the current `PendingIntent` of each item and the alarm registry; no domain data.
- **Depends on:** `AlarmManager`, `WorkManager` (maintenance and retry), `reminders`, `notification`.
- **Hides:** inexact alarm semantics, Doze, request codes and recovery after boot.

The `Scheduler` keeps at most one alarm per item. `schedule` cancels the item's current alarm and schedules the new local key, converting it to an instant with `TimeZoneSource.current()` read at the moment of scheduling, so a time-zone change is followed on the next write; `cancel(itemId)` cancels the current alarm. The `PendingIntent` is identified by the item (its id is the intent data, so two items never collide and the same item always resolves to the same one) and carries the local key in its extras, so that a time-zone change does not invalidate it and a new process can still cancel it. `AndroidAlarmScheduler` uses `setAndAllowWhileIdle` on `RTC_WAKEUP` with an immutable intent to a non-exported receiver, and wraps a platform refusal as `ScheduleFailure`, first cancelling the item's alarm so a refused alarm never leaves an intent that carries an occurrence the platform did not accept; the same contract suite runs against `InMemoryScheduler` and the adapter.

`Alarms` is the orchestration over the `Scheduler` seam. `sync(itemId)` asks `reminders.nextEvent` and schedules it, or cancels the alarm when there is none, and answers `Scheduled`, `NothingToSchedule` or `Failed`; a failure never touches the stored reminder, so the item is kept and `sync` can be called again. `CreateReminder` and `EditReminder` call it after a successful write and report `scheduleFailed` in their result. `Alarms` also remembers, for the life of the process, which items' last sync was refused (`scheduleFailed(itemId)`); the reminder detail shows `schedule_error` with a retry for those, and a successful retry shows `reschedule_success`. `CreateReminder` reports `firstReminder` when the list was empty before the write. `Alarms.cancel(itemId)` drops the alarm and the notification.

`rescheduleAll()` rebuilds the alarms (FR-NOT-005, FR-NOT-007). It records the device zone on every reminder, keeping its local time and `updatedAt` ([ADR 0007](./adr/0007-calculation-zone.md)), and places the alarm of each future occurrence again; an item still has one alarm, so nothing is duplicated. A reached one-off date is left alone: an alarm that is only late is still delivered, and a lost one is not caught up (D-035). A refused alarm does not stop the others: the item is marked `scheduleFailed` and `ScheduleFailure` is thrown at the end. It runs from a non-exported receiver on `BOOT_COMPLETED`, `MY_PACKAGE_REPLACED`, `TIME_SET` and `TIMEZONE_CHANGED`, after an import, and through `onForeground()` when the application is first shown in a process or resumed after the notification permission changed. Nothing else retries: a refused alarm waits for one of these events or for the detail's "Retry". `nextEvent` compares instants, so a time skipped in spring is still ahead until the moment it moves to, and one repeated in autumn counts only the first time. A recurring reminder is advanced first (see `reminders`), so its alarm moves to the next regular occurrence even if a late one for the reached date was still pending.

When the alarm fires, the receiver calls `reminders.onAlarm(itemId, occurrenceLocal)`. If it returns an entry, the receiver first asks `reminders.nextEvent(itemId)` and schedules it; only then calls `notification.post(entry)`. If posting fails, the next event is already scheduled and the notification can be retried. `reminders` does not depend on `schedule` or on `notification`.

### `notification`

- **Purpose:** build and present the notification for an occurrence and validate actions from old notifications.
- **Interface:** `post(entry: AgendaEntry)`, `handleAction(itemId, occurrenceLocal: LocalDateTime, action): Boolean`. The action always carries the item and the local key of the occurrence; if the key is no longer the current one, it does not execute.
- **Owns:** the notification channel and the notification identities.
- **Depends on:** `reminders`, Android notification APIs.
- **Hides:** channel configuration, content, action validation and permission state.

The channel identifier is `reminders`, with default importance and private visibility on the lock screen; the public version never shows the title. `Notifications` is the Android adapter of the `Notifier` seam (`post`, `dismiss`): the notification is identified by the item (tag) so a second post replaces the first, the title is the item name (`itemName`: the title the user wrote, or else the link cut to 48 characters with the host kept, as on the list and the detail), the text is `notification_message`, and `post` returns false without presenting anything when the system has notifications disabled. `Notifier.canPost()` tells whether the system would show a notification; the channel is created with the application, so it already exists when the system prompt appears. The tap opens the detail of its own item: the content intent is an explicit, immutable intent to `MainActivity` whose data is `riffs://reminder/<itemId>` (so each notification has its own `PendingIntent`) and whose single extra the activity validates (docs/conventions.md §1.14). When the user creates the first reminder with notifications off, the create screen shows the rationale (`notification_rationale_title`, `notification_rationale`, `continue`, `not_now`) and then requests `POST_NOTIFICATIONS`, recording in `preferences` that the prompt was shown, and only then opens the detail; declining it changes nothing about what is saved. While notifications are off, the list shows `notifications_off` with `open_settings`, read again every time the user returns to it. The MVP does not request an exact-alarm permission.

### `backup`

- **Purpose:** export and import the JSON backup.
- **Interface:** `export(destination: FileLocation): ExportResult`, `import(source: FileLocation): ImportResult`, plus `readiness()` and `check(source)`, which answer whether each would be refused without writing anything; the file picker lives in the UI adapter and passes the chosen URI.
- **Owns:** the JSON codec and the schema version.
- **Depends on:** `items`, `reminders`, `preferences`, `schedule`, `database`, `FileGateway`.
- **Hides:** validation, referential integrity, atomic replacement and schema compatibility.

`export(destination)` reads items, reminders and recurrence rules in a single Room transaction and runs the same `BackupValidator` as import before touching the destination, so it never writes a document the app would refuse to restore. A successful export records its instant in `preferences`; failing to record it does not turn the export into an error. It serialises the whole document and delegates the bytes to `FileGateway`, which writes a temporary file, copies it to the chosen URI and deletes the temporary file; when no temporary file is available it writes directly and validates the result. A failed temporary write or a destination that cannot be opened leaves an existing destination untouched; only a failure after the destination is opened marks it as touched, and `backup` deletes the partial destination file; when deletion also fails, the error warns that a partial file may remain. Adapter failures, including a `SecurityException` from a revoked permission, are mapped to export/import errors and never escape. A failed write is mapped by `backup` to `export_error` and never reports success.

`import` ignores unknown fields within `schemaVersion = 1` and `export` writes only the fields the current version knows ([ADR 0011](./adr/0011-additive-backup-fields.md)). It opens a Room transaction and calls `items.restoreAll` and `reminders.restoreAll`, which replace the tables and preserve IDs and all exported fields; the preferences block is validated but not persisted, and `preferences` is left as it is. The transaction commits before `schedule.rescheduleAll()` runs, so a reschedule failure keeps the restored data, returns `schedule_error` without rolling back and without automatic retry ([ADR 0012](./adr/0012-schedule-error-without-retry.md)). Both methods are internal to the graph and are not called by the UI.

### `preferences`

- **Purpose:** own the preferences: theme, date format and default time, and what this device records about itself (notification permission requested, last backup).
- **Interface:** `observe(): Flow<Preferences>`, `update(change)`.
- **Internal port:** `restore(preferences: Preferences)`, only for `backup.import`; it arrives with the first stored value the backup carries (see [`data-model.md`](./data-model.md)).
- **Owns:** the `preferences` table.
- **Depends on:** Room.
- **Hides:** default values, validation and fallback.

### `ui`

- **Purpose:** Compose screens, navigation and view models.
- **Interface:** screens and one `UiState` per screen.
- **Owns:** only transient interface state.
- **Depends on:** all domain modules.
- **Hides:** layout, accessibility semantics, texts and navigation.
- **Time and failures:** state that depends on the time of day (overdue, today, tomorrow, postponed) is derived from the injected `Clock` and re-derived on a minute tick, not only when the stored data changes. A save that fails with anything but cancellation ends in the storage-error state, never in a stuck `saving`.

The navigation is an immutable `BackStack` of `Destination`s (list, create, detail, edit, postpone, settings, about) whose bottom is always the list. A bottom navigation bar switches between the list and Settings and shows on those two only. `RiffsApp` hosts it: it is saved across a process restart, Back pops it, a created reminder replaces the form with its detail and a deleted one removes every screen of it. `ScreenStores` gives each screen on the stack its own `ViewModelStore`, so a screen keeps its state while another is above it and a new screen never inherits a form the user left. The screens report what the user did; only `RiffsApp` knows where to go.

## Seams

A seam is where behaviour changes without editing the caller: an adapter for something outside the process, or a substitutable strategy. Only real seams have an interface; tests only use fakes at the seams.

| Seam | Implementations today | Fake in tests |
|---|---|---|
| `Scheduler` | Android `AlarmManager` | In-memory registry |
| `Clock` | System UTC clock | Fixed clock |
| `TimeZoneSource` | System default zone | Fixed zone |
| `FileGateway` | Storage Access Framework | In-memory file |
| `ContentOpener` | `ACTION_VIEW` on the saved link | Recording opener |
| `IdGenerator` | UUID v4 | Deterministic sequence |
| `MetadataProvider` | None in the MVP | Fake when Spotify comes in |
| `Logger` | Android log | In-memory destination |

## Data flow

1. **Capture:** share intent or UI → `capture` extracts the URL, checks the scheme, the supported service and duplicates → `reminders.createWithItem` creates the item and the reminder in a transaction → `reminders` calculates the effective occurrence → `schedule` schedules.
2. **Alarm:** `schedule` receiver → `reminders.onAlarm(itemId, occurrenceLocal)` returns the entry or null → `reminders.nextEvent` calculates the next future key → `schedule` schedules it → `notification.post` presents.
3. **Postpone or complete:** UI or notification action → `reminders` updates the effective date or the last completion → `schedule` asks `reminders.nextEvent(itemId)` and schedules that key, replacing the current alarm.
4. **Boot, update or clock change:** `schedule` receiver → `schedule.rescheduleAll()` → `reminders` records the current zone and lists the items → `schedule` rebuilds each alarm from `reminders.nextEvent(itemId)`.
5. **Backup:** `backup` reads through the owning modules in one transaction, validates the document with the same validator as import → JSON → `FileGateway`; import validates → replaces and commits → `schedule` rebuilds; if the rebuild fails the restored data stays and `schedule_error` is returned without automatic retry.

The database is the source of truth. The alarms and the notifications are a rebuildable representation, never storage.

### Composition root

`RiffsApplication` holds `database.LocalData`, the owner of the open database, and one `AppContainer` over that instance, built by `AppContainer.create(context, database)` from the real seams (device clock and zone, UUID v4, `ACTION_VIEW` opener, Storage Access Framework gateway); tests build the same class from fakes. `MainActivity` is the launcher activity and hosts `RiffsApp`; with `share.ShareActivity` it is one of the two exported components, and both read the container from the application. The database is `RiffsDatabase.open(context)`: the private file `riffs.db`, every additive migration registered, destructive migrations registered only after the backup and confirmation, no destructive fallback and no deletion on corruption; `RiffsApplication` also builds the `MigrationBackup` that reads the old schema file without Room. Both activities show their screens through `DataRecoveryGate`, which opens the file first, so the failure paths below start there. The clock is a `DeviceClock`, which reads the zone on every call; `Alarms` is the `ScheduleRebuilder` of the import; `Scheduler` and `Notifier` are built from `AndroidAlarmScheduler` and `Notifications`, and the backup has no screen yet: both are wired but have no caller in the UI.

### Startup and recovery

On open, a database that cannot be read or migrated, or a query that returns `SQLITE_CORRUPT`/`SQLITE_NOTADB`, is never deleted silently or presented as an empty list. The framework deletes a corrupt file by default; the open helper of `RiffsDatabase` replaces that handler with one that only reports the damage. `database.LocalData` tells damage apart from a temporary failure by the type of the exception: full storage, I/O, cannot open, locked, read-only, permission and memory errors are temporary, during a migration too; any other failure is damage. For a temporary failure the application shows only **Retry**, tries again on resume, and removes nothing; alarm recovery runs once the data is read again. For damage it shows a recovery screen with **Retry**, which reopens the same file, and **Delete local data**, which is destructive and requires an explicit second confirmation. The corrupt file is kept until that confirmation; cancelling returns to the recovery screen. The instance is closed only while it still cannot be read, and the file removed only while it is still damaged, so a retry or a confirmation left open on one activity cannot undo what the other has recovered. Once SQLite has reported the damage, the alarm paths, which run without a screen, write nothing; before that first report a process cannot know of it. Confirmed deletion removes the database and the preferences and dismisses the notifications shown, so the application returns to first launch; the preferences live in that database, so they go with it. Room cannot reopen an instance it has closed, so Retry and Delete make `LocalData` open a new one and `AppContainer` is built again over it; the activities follow that instance and drop the screens built over the old one, and after a deletion they also drop the saved navigation. An ordinary query error is shown as an operation error, not as corruption, and the MVP does not run `PRAGMA quick_check` on every start. Backup restore is the P1 recovery path after deletion; the MVP does not repair the file in place.

A pending destructive migration is a startup state of its own: before Room opens the file, `LocalData` checks the file's `user_version` against `RiffsDatabase.DESTRUCTIVE_MIGRATIONS` and returns `MIGRATION_REQUIRED` without opening it. The gate reads the old schema through plain SQLite, writes the version 1 JSON backup with the same validator and asks for confirmation. Only after the export succeeds and the user confirms does `LocalData.migrate()` replace the instance with one that registers the destructive migrations; a cancelled or failed export keeps the old schema and shows `export_error`. While the migration is pending the alarm and query paths write nothing, and the exported backup is restored with the JSON import after the migration.

## Cross-cutting rules

- **Errors:** each module returns a `Result` with a `DomainError`; exceptions do not cross a module boundary. The UI maps the errors to [`ui-copy.md`](./ui-copy.md).
- **Logs:** structured, with item IDs and error codes. Never URLs, titles, notes, backup content or credentials.
- **Time and randomness:** `Clock`, `TimeZoneSource` and `IdGenerator` are injected. `java.time` is the only date library.
- **Time zone:** local time is the source and the calculation uses `TimeZoneSource.current()`. The stored `zoneId` is the zone of the last interpretation; on a time zone change, the local time is kept, the `zoneId` is updated and the instant is recalculated before rescheduling. Decisions: [ADR 0003](./adr/0003-wall-clock-recurrence.md) and [ADR 0007](./adr/0007-calculation-zone.md).
- **Concurrency:** coroutines and `Flow`; Room transactions for multi-row writes; one writer per table; I/O on `Dispatchers.IO`. An alarm that fires during an edit, postponement, deletion or import re-reads the item and the effective date: if the item was deleted or the date changed, it does not present a notification; if it still matches, it presents. Import cancels and rebuilds the alarms only after the commit.
- **Verifiable boundaries:** the package boundaries in this document are checked by an architecture test (Konsist on the JVM, `make test`) that fails when a domain package imports `android.*` or when a package depends on one it does not own; only platform adapter files named `Android*` may import `android.*`. See [`conventions.md`](./conventions.md) §1.17. If Konsist is rejected, an equivalent detekt import rule runs in `make lint`.
- **Configuration:** [`configuration.md`](./configuration.md).
- **Security:** [`security.md`](./security.md).
- **Offline:** there is no network in the MVP. Future metadata providers are optional and fail without blocking local operations.

## Repository structure

```
app/
  src/main/kotlin/io/github/creativedean/riffs/
    capture/          link extraction, validation and comparison
    items/            Item lifecycle and persistence
    reminders/        reminder, rule, effective occurrence, postpone/complete
    recurrence/       date arithmetic and DST
    share/            share intent adapter
    schedule/         AlarmManager adapter and receivers
    notification/     notification content and actions
    backup/           JSON codec, export and import
    preferences/      preferences
    ui/               Compose screens, navigation and view models
    AppContainer.kt   manual dependency graph
  src/test/kotlin/io/github/creativedean/riffs/          unit and integration tests
  src/androidTest/kotlin/io/github/creativedean/riffs/   instrumented tests
api/
  backup.schema.json                  backup contract
docs/
```

`io.github.creativedean.riffs` is the application package. It is fixed before the first release; changing it later is a rename, not a data migration.

## Tests in the architecture

See [`testing.md`](./testing.md). A module's interface is its test surface. Temporal rules are tested through `recurrence` with a fixed clock and time zone; scheduling through the `Scheduler` seam; backup through a round-trip and a suite of invalid files.
