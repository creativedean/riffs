# Testing

> [Português](pt/testing.md)


The naming and organisation rules live in [`conventions.md`](./conventions.md). The test surface is each module's interface in [`ARCHITECTURE.md`](./ARCHITECTURE.md).

## 1. Principles

- **The interface is the test surface.** A test goes through the same interface the caller uses. If a module cannot be tested this way, it probably has the wrong shape.
- **Real storage, no fakes of what is ours.** Use Room against a real, disposable SQLite database, in a file or in memory, with the migrations applied.
- **Fakes only at the seams** named in `ARCHITECTURE.md`: `Scheduler`, `Clock`, `TimeZoneSource`, `FileGateway`, `IdGenerator`, `Logger`.
- **Deterministic.** No waits, no real network, controlled clock and time zone, fixed IDs.
- **Coverage supports the behaviour, it does not replace it.** The line-coverage target is 80% in the domain modules (section 7), measured with Kover; Compose UI, generated code and adapters are excluded. The behaviour that matters is still covered on purpose (section 6).
- **Red, green, refactor.** The failing test comes first.
- **Acceptance with proof.** Each acceptance line is an automated test or a record with screen, step and result. Qualitative UX criteria are recorded checks, not acceptance lines.

## 2. Test types

| Type | What it proves | Where |
|---|---|---|
| Unit / table | A rule at its limits, especially recurrence and URLs | `app/src/test/` |
| Property | A recurrence invariant across many dates and time zones | `app/src/test/` |
| Contract | Every implementation of a seam behaves the same | Shared suite in `app/src/test/`, instrumented when necessary |
| Integration | The modules work with real Room | `app/src/test/` with in-memory SQLite |
| Migration | A Room migration preserves the data; a destructive one requires export and confirmation | `app/src/test/` with Robolectric and `MigrationTestHelper`, against an anonymised database |
| End to end | Capture, schedule, notify, postpone and complete as the user sees it | `app/src/androidTest/` on a device |
| Benchmark | Startup and list scroll within the NFR budgets | Macrobenchmark, before a release |
| Architecture | A domain package does not import `android.*` and no package depends on one it does not own | `app/src/test/` (Konsist) |

Instrumented tests need a device or emulator. CI runs unit tests, lint, docs and backup schema validation; device tests run before a release and on request.

The unit stack stays on JUnit 4 with Truth, Turbine and Robolectric until 0.5.0; JUnit 5/6 is re-evaluated at MVP consolidation ([ADR 0005](./adr/0005-native-kotlin-stack.md)).

For the `Scheduler`, the contract suite runs against the fake in JVM tests and against `AndroidAlarmScheduler` under Robolectric (`app/src/test/`), where the shadow `AlarmManager` exposes the scheduled alarms; the contract is the same in both. Instrumented tests of the real alarm and notification delivery, including the delay in Doze, run before a release.

Migration tests use `room-testing` and `MigrationTestHelper` against the schemas exported to `app/schemas/`; a schema mismatch fails the test. The build adds `app/schemas/` to the debug assets only, so the helper finds the schemas on the JVM and the release build never contains them. Each version bump adds a migration test; the suite proves that the entities match the latest `<version>.json`, that every version between `1` and the latest has one migration, and that data from versions `2`, `3` and `4` survives to the latest schema. A destructive migration is tested through the preflight plan and the startup gate: the old file is not opened while the migration is pending, a failed or cancelled backup keeps the old schema, confirmation reopens with the migration, and a backup taken from the old schema restores through the JSON import. `fallbackToDestructiveMigration` is not a substitute for a migration test, and detekt forbids it in `make lint`.

The architecture test runs with the JVM tests in `make test`; it sees the package boundaries of [`conventions.md`](./conventions.md) §1.17 and fails the build when the domain imports `android.*` or when a package depends on one it does not own. Platform adapter files named `Android*` (currently `AndroidFileGateway` and `AndroidOldSchemaReader`) are the only domain-package files allowed to import `android.*`. If Konsist is rejected, the equivalent detekt import rule runs in `make lint` instead.

Test names follow the naming table in [`conventions.md`](./conventions.md) §1.18: `snake_case`, describing the behaviour, without backticks or spaces so that instrumented tests run them too.

## 3. Fixtures

Small, representative and **anonymised**. Real data never enters the repository.

A fixture is produced by choosing a real record, removing names and identifiers, replacing them without breaking relations, shifting the instants to a fixed date and documenting the case in a README next to the fixture. URLs point to `example.com`.

Fixed clock: `2026-11-15T09:00:00` in `Europe/Lisbon`. Fixed time zones for DST tests: `Europe/Lisbon` and `America/New_York`.

Not verified: the exact reference-device model for the performance budgets. Verify at 0.1.0 and update this paragraph; until then, use a mid-range Android from 2023 or later with API 33+.

## 4. Golden files

The golden JSON lives in `app/src/test/resources/golden/`. A golden file is regenerated only by an explicit command, and the diff is reviewed as code. The schema in `api/backup.schema.json` validates all golden documents in `make schema-check`.

## 5. Running

`make test` runs the unit and integration tests, writes the Kover HTML report for `debug` and enforces the domain line-coverage threshold in section 7. `make check` runs docs, backup schema validation, the secret scan, format verification, lint and tests, and is what CI runs. Instrumented tests run with `./gradlew connectedDebugAndroidTest` on a connected device.

## 6. What must be covered on purpose

**Time and recurrence**

- Daily and weekly dates crossing months and years.
- A weekly rule keeps the day of the week and the wall-clock time.
- A time-zone change keeps the local time; the stored `zoneId` is updated and the absolute instant changes.
- Spring: a non-existent hour (02:30) moves to the first valid hour; no occurrence is lost.
- Autumn: an ambiguous hour (02:30) uses the first occurrence; there is no duplicate.
- A single effective occurrence: the postponed one and the regular one never coexist.
- A regular occurrence that arrives before the postponed one replaces it, and the regular one's alarm is scheduled even if the postponed one is ignored.
- Completing twice does not create two future occurrences.
- Completing a one-off reminder leaves no future occurrence.
- Anchor day 31 (P1): 31 → last day of the short month → 31.

**Capture and data**

- URL validation: valid, invalid, no scheme, surrounding text, very long input, `javascript:` and `mailto:` rejected with `invalid_url`.
- Share extraction: `EXTRA_TEXT` preferred, decoded `EXTRA_HTML_TEXT` fallback, first `http(s)` URL, trailing punctuation trimmed, 64 KiB cap rejected with `share_too_large`.
- Supported services: every apex and subdomain in FR-CAP-007 is accepted without a prompt; an unknown host returns `NeedsDomainConfirmation`; cancelling saves nothing and confirming saves; a navigation path returns `navigationWarning` and still saves.
- Duplicate comparison: spaces and case in the scheme/domain are equivalent; path, query and fragment are not; editing a link to an equivalent URL produces the same warning.
- Share text without a URL fills the Link field and shows `invalid_url`; text above 64 KiB is rejected with `share_too_large`.
- Manual Link field above 64 KiB shows `invalid_url` and does not save.
- Unknown host confirmation is requested on every link, including after a previous confirmation; `itunes.apple.com` is accepted; `amazon.com/music/...` and look-alikes such as `music.amazon.evil.example` require confirmation.
- Create, edit, delete and cascade delete.
- `reminders.createWithItem` creates item and reminder in a single transaction: a failure halfway leaves no item without a reminder.
- `EditReminder` stores nothing and returns `NotEditable` for a completed item; the detail hides Edit for it and the edit screen shows `edit_completed_notice`.
- `reminders.edit` replaces the link and the schedule in a single transaction, keeps the identifier and the save date, never adds a second reminder, and a failure keeps the previous link and schedule.
- `reminders.complete` commits or rolls back both tables together.
- `items.insert` and `items.restoreAll` are internal and are not a test surface outside the owner.
- A postponed occurrence later than the regular one is replaced when the regular one fires; an alarm for the postponed one never comes to exist, only the regular one's.
- `Item.status` is written only by `items`; a completed item has `effectiveLocal` null and `lastCompletedAt` filled.
- Persistence after process death.
- Identifiers stable between export and import.

**Notifications and recovery**

- Approximate scheduling through the `Scheduler` seam.
- Startup, reboot, application update, clock change, time-zone change, permission change and import rebuild the schedule without duplicating alarms, including the hour skipped in spring and the one repeated in autumn.
- A stale notification action, with an effective date that is no longer the current one, does nothing wrong.
- An alarm that fires during an edit, postponement, deletion or import re-reads the state and does not execute a stale action.
- Notification permission denied: the application keeps storing and listing.
- Scheduling failure: the item and the occurrence are preserved.
- A delayed or missed notification sends no catch-up notification; the occurrence is overdue on the next open.
- The notification rationale appears before the system prompt when the first reminder is created; the channel is `reminders` at default importance and private on the lock screen.
- A corrupt database shows the recovery screen; retry reopens the same file; deletion requires explicit confirmation; cancelling keeps the file; confirmed deletion removes the database and the preferences and returns to first launch; the application never claims success after a failed open or delete.
- A temporary open failure (storage full, I/O error, file that cannot be opened) shows retry only, never says the file is damaged, and a confirmation left open removes nothing. The test seam of `RiffsDatabase.open` raises the failures a test cannot cause for real.
- `SQLITE_CORRUPT` or `SQLITE_NOTADB` from a query opens the recovery screen; an ordinary query error shows an operation error instead.

**Backup**

- The export meets the schema and the golden document.
- The export uses the same validation as import: a snapshot the import would reject is reported as `export_error` and nothing is written.
- The suggested file name is `riffs-YYYY-MM-DD-HHmm.json` with the device's local time, and the export declares `application/json`.
- An export above 5 MiB fails with `export_too_large` and leaves no partial file.
- A copy failure reports `export_error`, leaves no partial destination file and never claims success; the direct-write fallback behaves the same after the destination is opened, deleting a partial destination file and warning when deletion also fails; a failed temporary write or a destination that cannot be opened leaves an existing backup untouched.
- A failed temporary-file write reports `export_error` and leaves an existing destination backup untouched; a revoked permission (`SecurityException`) in any gateway operation maps to an export or import error instead of crashing.
- The round-trip restores items, reminders, rules and preferences.
- Unknown properties at the document, item, reminder and preferences levels are ignored on import, and known fields are still validated; the schema golden includes a document with additive fields.
- Invalid JSON, malformed UTF-8 (`invalid_json`), unsupported version, duplicate IDs, dangling references, incoherent state (`invalid_state`) and a too-large file leave the data intact.
- The importer reads in bounded chunks and rejects a file above 5 MiB after the first extra byte, without buffering the whole file.
- The import picker accepts `application/json` and `text/plain`; a valid document is accepted regardless of the declared MIME type.
- A backup URL outside the current allow-list is accepted when it is a valid absolute `http(s)` URL with a host.
- A backup URL above 64 KiB in UTF-8 bytes or without a host rejects the file with `invalid_document` and leaves the data intact.
- A title of 200 code points and notes of 10 000 are accepted by the form and the import; one above, the form leaves it out and the import rejects the file with `invalid_document` and leaves the data intact.
- An uppercase scheme is accepted end to end: capture, create/edit, export and import preserve the URL as typed, and the RFC 3986 scheme comparison is case-insensitive in both the validator and the schema.
- An uppercase UUID, a fixed-offset `zoneId` or a reminder with `updatedAt < createdAt` rejects the file with `invalid_document` or `invalid_state`.
- Import is atomic: a failure halfway rolls back.
- Import commits the restored data before rebuilding the schedule; a rebuild failure keeps the restored data, reports `schedule_error`, does not roll back and calls the rebuild once (no automatic retry).
- Export and import do not run concurrently with a write that changes the exported set.

**Interface**

- Saving opens the detail of the new reminder and shows `save_success`; editing returns to the updated detail with `updated_success`.
- Empty state, no results, validation error and permission notice.
- With no data the list welcomes the user and offers the first reminder. Settings opens from the bottom navigation: export and import hand off to the system file picker with the types of FR-BKP-002 and FR-BKP-003, nothing is replaced without confirmation, the permission entry shows the status and opens the system settings, the notifications section shows `notification_public` with `notification_lock_note`, and About shows the installed version and returns.
- Postpone shows a single effective date and keeps the rule.
- Complete shows the next regular date or the completed item.
- The detail shows the link, the save date, the next date, the state and the open-content row; a completed item has no next date.
- The edit form opens filled with the stored link, date and time, uses `edit_title` and `edit_error`, applies the same link and date checks as creation (an invalid or oversized link shows `invalid_url`, a past date `past_date`), asks for the unknown-service confirmation, keeps an unchanged past schedule valid, and returns to the updated detail after saving; the detail offers the `edit` action.
- Name, type and notes are optional on the create and edit forms: they are saved without surrounding spaces, a blank field is absent, the edit form opens filled with the stored values and can clear them, the list and the detail are named by the title or else the truncated link, and the values survive export and import.
- Open content hands the saved link to Android; a failed open shows `open_content_error` (no connectivity check, since the app holds no network permission), and the reminder stays unchanged.
- Delete asks for confirmation naming the reminder; "Keep reminder" is the filled button with first focus, "Delete" is outlined, and keeping deletes nothing. A confirmed delete removes the reminder and the detail leaves for the list; a storage failure shows `delete_error`, keeps the reminder and allows another attempt; a second confirmation while deleting is ignored. First focus on "Keep reminder" is checked on a device, because Robolectric gives the dialog window no focus.
- Saving from the create or edit form never leaves the button stuck: any failure other than cancellation, expected or not, frees the button, keeps the form as typed and shows the storage error. Derived state follows the clock: the list, the detail and the groups are derived again every minute, so a reminder that comes due while its screen stays open turns overdue (and a postponed one that is reached stops being postponed) without a change in the stored data; tests drive the tick and a clock they control.
- Accessibility: TalkBack labels, text at 200%, contrast, 48 dp targets.

## 7. Definition of Done and coverage

A change is done when every "Done when" line is verified by a test or a recorded check, `make check` passes, the owning document and its Portuguese mirror are updated, and no real data is included; the full checklist is in [`conventions.md`](./conventions.md) §8.

Line coverage is measured with **Kover** and is at least **80% in the domain modules**; Compose UI, generated code and adapters are excluded. `make test` runs `koverVerifyDebug` with the 80% line threshold, so a result below it fails `make check`.

## 8. On-device checks

These checks run on a real Android device with notifications allowed and a system file picker, before a release. Record the device and Android version, the step and the result for each one on the pull request; the unit and integration tests remain the proof of each rule.

- **Delivery:** create a reminder due within a few minutes and confirm `adb shell dumpsys alarm` lists one `RTC_WAKEUP` alarm for `AlarmReceiver`. Lock the screen, wait for the notification, record the delay from the effective time, check the content and the private lock-screen text, and open the reminder from the notification. Schedule the reminder before locking the screen, force the device into deep idle (`adb shell dumpsys deviceidle force-idle deep`), and record the delay in Doze.
- **Reboot:** schedule a future reminder, note its stored data and pending alarm, reboot the device, and before opening the app confirm the reminder is stored and `adb shell dumpsys alarm` lists the single alarm rebuilt after `BOOT_COMPLETED`.
- **Time change:** with a future reminder scheduled, disable automatic time and move the clock with `adb shell cmd alarm set-time`; confirm `TIME_SET` leaves one alarm at the same local time. Change the time zone with `adb shell cmd alarm set-timezone`; confirm the local time is kept, the stored `zoneId` follows the device and one alarm is scheduled for the new instant. Restore the automatic time and zone afterwards.
- **Share:** send text with an `http(s)` link from another app, or with `adb shell am start -a android.intent.action.SEND -t text/plain --es android.intent.extra.TEXT 'text with https://example.com/link' -n io.github.creativedean.riffs/.share.ShareActivity`; confirm the create form opens filled in with the link and the source, save it, and on the first reminder confirm the notification rationale appears before the system permission prompt.
- **Export and import:** export from Settings through the system picker and confirm the suggested name `riffs-YYYY-MM-DD-HHmm.json` uses the device's local time; validate the exported document against the schema. Delete the reminders from the detail with confirmation, or clear the app data with `adb shell pm clear io.github.creativedean.riffs`; import the file through the system picker, confirm the replacement, and confirm the data and alarms are restored. Real data never enters the repository.
