# PRD — Product Requirements Document

> [Português](pt/prd.md)

## Android Application for Musical Revisiting

| Field | Value |
|---|---|
| Project name | Riffs |
| Document type | Product Requirements Document |
| Platform | Android |
| Target audience | Individual user |
| Language | Portuguese (pt-PT) |
| Operating model | Local-first, no mandatory account |
| Terms | [`CONTEXT.md`](../CONTEXT.md) |
| Requirements | This document (ADR 0001) |

---

# 1. Product vision

## 1.1. Summary

Riffs is an Android application for saving links to songs, albums, playlists and other musical content, allowing the user to define when they should be revisited through custom reminders.

The application must allow saving a link from any application compatible with the Android sharing mechanism, associating a date with it and receiving a notification when the moment comes to return to the content.

The system must favour fast use, local storage, independence from external services and the ability to export data for backup.

## 1.2. Problem

When a user finds music they want to listen to again, they may save the link in a note, in a playlist, in a conversation or in a platform's favourites.

These solutions do not necessarily offer a simple mechanism for defining when that content should return to the user's attention.

As a consequence, much content is forgotten, despite having been saved with the intention of being revisited.

## 1.3. Proposed solution

Create a personal application that turns saved links into time-based reminders.

The central flow will be:

1. Discover musical content.
2. Share the link with the application.
3. Define when to listen to it again.
4. Receive a notification.
5. Open the original content.
6. Decide whether to be reminded of that content again.

## 1.4. Value proposition

**Saving music is easy. Rediscovering it at the right moment should be too.**

The application sets itself apart through the combination of fast capture, customisable recurrence and temporal management of content.

## 1.5. Product principles

### P1 — Capture with the least possible friction

The user must be able to start the saving process directly from the application where they found the content.

### P2 — Musical memory belongs to the user

Records must remain available locally and be exportable, without depending on an external account.

### P3 — The user controls time

The dates, the recurrence, the postponement and the completion of reminders must be controlled by the user.

### P4 — Offline-first

The essential features must work without Internet.

### P5 — Optional integrations

The unavailability of Spotify, Google Drive or any other external service must not compromise the essential features.

### P6 — Simplicity before complexity

The first version must solve the cycle of saving, scheduling, notifying and revisiting well, before introducing advanced features.

---

# 2. Objectives and success metrics

## 2.1. Objectives

- Allow musical links to be saved quickly.
- Manage one-off and recurring reminders.
- Keep records consistent after changes and restarts.
- Make it easy to search and consult saved content.
- Allow data to be exported and recovered.
- Create a technical foundation prepared for future integrations.

## 2.2. Proposed metrics

The following metrics are initial quality objectives, to be validated during testing.

| Metric | Proposed objective |
|---|---|
| Time to save through sharing | Up to 10 seconds and at most 3 taps, not counting the time to select the date |
| Capture success for supported links | Every supported link in the fixture suite is captured |
| Record loss during normal operations | Zero |
| Duplicate schedules after editing | Zero |
| Export of a valid backup | Every exported document validates against the schema |
| Essential operations without Internet | Saving, listing, detailing, editing, postponing, completing and exporting work without a network |
| Manual creation of a reminder | ≤ 30 s on the reference device, measured in a test with 3 participants |

The capture time must be measured in user tests. The targets are not performance guarantees before validation.

## 2.3. Future product indicators

If the application evolves towards prolonged use, the following may be tracked:

- Number of saved items.
- Number of content items revisited.
- Percentage of completed reminders.
- Average number of postponements per item.
- Frequency of use of sharing.
- Frequency of use of search.
- Success rate of backup operations.

These indicators must be calculated locally, wherever possible.

---

# 3. Target audience and context of use

## 3.1. Main user

An individual user who discovers music through streaming services, social networks, browsers or other applications.

They want to preserve content in order to revisit it in the future, without having to keep manual lists or rely on their own memory.

## 3.2. Contexts of use

- When discovering an album on Spotify.
- When receiving a music recommendation in a conversation.
- When finding a link in a browser.
- When wanting to listen to an album again in a few days or months.
- When consulting saved content.
- When receiving a notification.
- When organising old content.
- When transferring data to another device.

## 3.3. Main needs

- Save quickly.
- Define a deadline.
- Repeat reminders flexibly.
- Consult everything in a single place.
- Change plans without losing the record.
- Back up without complexity.
- Keep using the application without Internet.

---

# 4. Scope and priorities

## 4.1. Definition of priorities

Features will be classified as follows:

- **P0 — Mandatory:** required for the first functional MVP.
- **P1 — Important:** required to consolidate the experience and reliability.
- **P2 — Evolution:** planned improvement after MVP validation.
- **P3 — Future:** depends on integrations or a significant evolution.

## 4.2. Feature matrix

| Feature | Priority | Phase |
|---|---|---|
| Save a link manually | P0 | MVP |
| Receive links via Android sharing | P0 | MVP |
| Validate links | P0 | MVP |
| Duplicate detection with warning | P0 | MVP |
| Supported music services with confirmation for others | P0 | MVP |
| Define date and time | P0 | MVP |
| Daily and weekly recurrence | P0 | MVP |
| Change date and recurrence | P0 | MVP |
| List items | P0 | MVP |
| Consult details | P0 | MVP |
| Edit and delete items | P0 | MVP |
| Postpone occurrences | P0 | MVP |
| Complete occurrences | P0 | MVP |
| Local notifications | P0 | MVP |
| Local persistence | P0 | MVP |
| Recover from local database corruption | P0 | MVP |
| Export JSON backup | P0 | MVP |
| Recover schedules | P0 | MVP |
| Update schedules on time or time zone change | P0 | MVP |
| Import JSON backup (replace) | P1 | Consolidation |
| Search and filters | P1 | Consolidation |
| Archive items | P1 | Consolidation |
| Suspend reminders | P1 | Consolidation |
| Monthly recurrence and custom interval | P1 | Consolidation |
| Monthly calendar view | P1 | Consolidation |
| Postpone and complete actions on the notification | P1 | Consolidation |
| Recurrence after completion | P2 | Evolution |
| Advanced recurrence rules | P2 | Evolution |
| Tags and favourites | P2 | Evolution |
| Occurrence history | P2 | Evolution |
| Import JSON backup (merge) | P2 | Evolution |
| Encrypted backup (optional password) | P2 | Evolution |
| Spotify Web API | P3 | Integrations |
| Covers and automatic metadata | P3 | Integrations |
| Google Drive | P3 | Integrations |
| Synchronisation between devices | P3 | Integrations |

The MVP is the P0 set of this matrix. A P1 feature only enters the MVP if it is explicitly promoted in this table and in the completion criteria of section 17.

---

# 5. Functional requirements

Each requirement has a unique identifier to make traceability easier between the PRD, the Figma designs, the development tasks and the tests.

## 5.1. Capture and creation of items

### FR-CAP-001 — Manual creation

**Priority:** P0

The system must allow creating an item through the application's interface.

**Mandatory data:**
- A valid URL.
- The date and time of the reminder.

In the MVP, every item created has exactly one reminder. A future version may allow items without a reminder, but that state does not exist in the MVP. The Link field accepts at most 64 KiB; above that it shows `invalid_url` and does not save.

**Optional data:**
- Title (P1).
- Content type (P1).
- Notes (P1).
- Recurrence.

**Acceptance criteria:**
- The user can open a creation form.
- The system validates the URL.
- The user can save the item with a valid URL and a date.
- Saving without a date is rejected with a message.
- The item appears in the list after saving.
- The application shows a success confirmation and opens the detail of the new item.
- If saving fails, the data entered is not silently discarded.
- A Link field above 64 KiB shows `invalid_url` and does not save.

### FR-CAP-002 — Receiving shared links

**Priority:** P0

The application must appear in the Android share sheet for `text/plain` and `text/html`.

**Acceptance criteria:**
- A link shared from Spotify is received when the source sends plain text or HTML containing a URL.
- The URL is filled in automatically.
- The user can confirm or edit the data before saving.
- The user can cancel without creating a record.
- The application does not depend on having been opened beforehand.
- Receiving a link does not by itself create duplicates.

### FR-CAP-003 — URL extraction

**Priority:** P0

The system must try to identify a valid URL when the shared content contains additional text. It prefers `EXTRA_TEXT`; when it is absent, it uses the decoded `EXTRA_HTML_TEXT`. It takes the first `http` or `https` URL and trims trailing `.,;:!?)]}`. When no URL is found, it fills the Link field with the received text and shows `invalid_url`; the user can correct it. The input is capped at 64 KiB; above that the share is rejected with `share_too_large` and the form is not filled.

**Acceptance criteria:**
- An isolated URL is recognised.
- A URL accompanied by text can be identified.
- Content without a usable URL shows the string `invalid_url`.
- The system preserves the link's original parameters.
- The user can correct the URL before saving.
- `EXTRA_TEXT` wins over `EXTRA_HTML_TEXT` when both are present.
- HTML is decoded, never rendered.
- Trailing punctuation is not part of the URL.
- Input above 64 KiB is rejected with `share_too_large` and does not fill the form.
- Text without a URL fills the Link field and shows `invalid_url`.

### FR-CAP-004 — Content type

**Priority:** P1

The user must be able to classify an item.

Initial types:
- Song.
- Album.
- Playlist.
- Other.

The system must allow saving the item even when the type is unknown.

### FR-CAP-005 — Title and notes

**Priority:** P1

The user must be able to add or change a title and notes.

In the absence of a title, the application shows the truncated URL.

### FR-CAP-006 — Duplicate detection

**Priority:** P0

The system should detect a URL that is already saved and allow the user to decide how to proceed.

**Rule:** show a non-blocking warning when an equivalent URL exists, allowing the existing item to be opened or the item to be saved anyway. The same warning appears when an edit changes the link to an equivalent URL.

The comparison is conservative:
- Ignore spaces around the URL.
- Ignore case in the scheme and the domain.
- Preserve the path, the parameters and the fragment, because they may change the destination or the behaviour of the link.
- Do not remove tracking parameters in this version.

**Acceptance criteria:**
- A URL that is exactly equivalent, apart from spaces and case in the scheme/domain, produces a warning.
- URLs that differ in the path, parameters or fragment do not produce a warning.
- The user can save anyway.
- The warning does not lose the data already entered.
- Editing a link to an equivalent URL produces the same warning.

### FR-CAP-007 — Supported music services

**Priority:** P0

The system validates the host against a fixed allow-list of music services:

- Spotify: `open.spotify.com`, `spotify.link`
- Apple Music: `music.apple.com`, `itunes.apple.com`, `*.itunes.apple.com`
- YouTube: `youtube.com`, `*.youtube.com`, `youtu.be`
- Bandcamp: `bandcamp.com`, `*.bandcamp.com`
- SoundCloud: `soundcloud.com`, `*.soundcloud.com`
- Deezer: `deezer.com`, `*.deezer.com`, `deezer.page.link`
- Tidal: `tidal.com`, `*.tidal.com`
- Amazon Music: the fixed country hosts `music.amazon.com`, `music.amazon.co.uk`, `music.amazon.de`, `music.amazon.fr`, `music.amazon.es`, `music.amazon.it`, `music.amazon.co.jp`, `music.amazon.in`, `music.amazon.com.br`, `music.amazon.com.mx`, `music.amazon.com.au`, `music.amazon.ca`, `music.amazon.nl`, `music.amazon.se`, `music.amazon.pl`, `music.amazon.com.tr`, `music.amazon.ae`, `music.amazon.sg`; other Amazon hosts, including `amazon.com/music/...`, are outside the list and require confirmation
- Mixcloud: `mixcloud.com`, `*.mixcloud.com`

A host matches when it equals an apex or ends with `.` plus an apex. A URL outside the list requires an explicit confirmation before saving. The confirmation is requested every time; it is not remembered between links or sessions.

A link whose path is empty (`/`) or is `/home`, `/feed`, `/search`, `/results`, or starts with `/search/` or `/results/` shows a non-blocking navigation warning; the user may still save.

**Acceptance criteria:**
- Each listed apex or subdomain is accepted without a domain prompt.
- `https://example.com` requires confirmation; cancelling saves nothing.
- `javascript:` and `mailto:` are rejected with `invalid_url`.
- A navigation path shows the warning and still allows saving.
- The domain comparison ignores case.
- `itunes.apple.com` is accepted without a prompt.
- `amazon.com/music/...` requires confirmation.
- A confirmed unknown host is asked again on the next link.

---

## 5.2. Scheduling and recurrence

### FR-SCH-001 — Define date and time

**Priority:** P0

The system must allow defining the date and the time of the reminder.

**Acceptance criteria:**
- The user can select a future date.
- The user can select a time.
- The application shows the selected date and time before saving.
- Dates in the past are rejected with an indication of the reason; today's date is only accepted if the time has not yet passed.
- Invalid or disallowed dates are rejected with an indication of the reason.
- The date is persisted and presented consistently.

### FR-SCH-002 — Reminder without recurrence

**Priority:** P0

The system must allow scheduling a single occurrence.

When this occurrence is completed, another one must not be created automatically.

**Acceptance criteria:**
- A one-off reminder creates exactly one effective occurrence.
- Completing it leaves no future occurrence.

### FR-SCH-003 — Daily recurrence

**Priority:** P0

The system must allow a reminder to be repeated daily.

The user must be able to define the reference time.

**Acceptance criteria:**
- The next occurrence is the next day at the same local time.
- A timezone change keeps the local time.

### FR-SCH-004 — Weekly recurrence

**Priority:** P0

The system must allow a reminder to be repeated weekly.

The repetition occurs on the same day of the week and at the same local time as the reference occurrence.

**Acceptance criteria:**
- The next occurrence is the same weekday at the same local time.
- Month and year boundaries keep the weekday.

### FR-SCH-005 — Monthly recurrence

**Priority:** P1

The system should allow a reminder to be repeated monthly.

**Rule for non-existent days:** preserve the anchor day. A reminder on the 31st occurs on the last day of a shorter month and returns to the 31st in the following month. A reminder on 29 February occurs on the 28th in non-leap years and returns to the 29th in the next leap year.

**Acceptance criteria:**
- 31 January → 28 or 29 February → 31 March.
- 29 February → 28 February of the following year → 29 February in the next leap year.
- The anchor date is not changed by the occurrence in a shorter month.

### FR-SCH-006 — Custom interval

**Priority:** P1

The system should allow a repetition interval to be configured.

Examples:
- Every 3 days.
- Every 2 weeks.
- Every 6 months.

The supported units are days, weeks and months; the interval is an integer between 1 and 99. Monthly rules use the anchor day from FR-SCH-005.

### FR-SCH-007 — Change schedule

**Priority:** P0

The user must be able to modify the date, the time and the recurrence of an existing item.

**Acceptance criteria:**
- The changes are saved.
- The next occurrence is recalculated.
- The previous schedule is cancelled or replaced.
- No duplicate reminders are created.
- The interface shows the new date.

### FR-SCH-008 — Suspend reminders

**Priority:** P1

The user should be able to temporarily suspend an item's reminders without deleting its data.

When reactivating the item, the system should request or calculate the next occurrence according to an explicit rule.

### FR-SCH-009 — Advanced recurrence rules

**Priority:** P2

The system may support:
- Specific days of the week.
- End date.
- Maximum number of occurrences.
- Repetition after manual completion.
- Advanced custom intervals.

These options are not mandatory for the MVP.

---

## 5.3. Occurrence management

### FR-OCC-001 — Postpone occurrence

**Priority:** P0

The user should be able to postpone the effective occurrence of a reminder.

Initial options:
- Later the same day.
- Tomorrow.
- In a week.
- Choose date and time.

The preset options are fixed in the MVP: later today, tomorrow, in 7 days and choose a date. They are adapted so as not to suggest the past.

**Rule:** postponing only moves the effective occurrence. The recurrence rule does not change. There is at most one effective occurrence per item: if the postponed date is later than the next regular occurrence, the regular occurrence replaces the postponed one when it arrives.

**Acceptance criteria:**
- The effective date becomes the chosen date.
- The recurrence rule stays the same.
- The postponed occurrence does not coexist with the next regular occurrence.
- The interface shows the new effective date and the original rule.
- Postponing a one-off reminder does not create a recurrence.

### FR-OCC-002 — Complete occurrence

**Priority:** P0

The user should be able to indicate that they have already revisited the content.

**Rule:** completing marks the current occurrence as lived. In **Fixed calendar**, the next regular occurrence is already determined by the rule; completing does not create a second occurrence. In a one-off reminder, the item becomes completed and generates no future occurrences. The MVP does not keep occurrence history.

**Acceptance criteria:**
- The system stores the date of the last completion in the reminder, without creating a history record.
- A one-off reminder stops having future occurrences.
- In a recurring reminder, the next regular occurrence remains the one determined by the rule.
- The operation does not delete the item.
- Completing the same occurrence twice does not create two future occurrences.
- If the write fails, the item and the occurrence remain and the application shows `complete_error`.
- Completing early or after the due date is allowed; a recurring reminder moves to the first regular occurrence after now.
- Completing cancels the current alarm and dismisses the notification.
- A completed one-off item offers only open and delete; to revisit the content, the user creates a new item. A dedicated "Revisit" action is P1.

### FR-OCC-003 — Ignore an occurrence

**Priority:** P2

Outside the MVP. The system may allow an occurrence to be ignored without deleting the item.

Without history, ignoring does not produce a persistent state distinct from letting the occurrence become overdue. The action and the `Ignored` state only make sense once history exists.

### FR-OCC-004 — History

**Priority:** P2

Outside the MVP (decision D-008).

The system may record previous occurrences and the actions performed by the user.

---

## 5.4. Consultation and organisation

### FR-MGT-001 — Item list

**Priority:** P0

The application must present the saved items.

Each item should show, at minimum:
- The title or identification of the content.
- The date of the next occurrence, where applicable.
- The item's state.
- The content type, where available.

**Acceptance criteria:**
- The list shows active items ordered by next occurrence.
- Completed items appear in the "Completed" section.
- An empty list shows `empty_title` and `empty_body`.

### FR-MGT-002 — Ordering

**Priority:** P0

The list should allow the next reminders to be identified.

The initial ordering will be by next occurrence, from the nearest to the furthest. Completed items appear in a "Completed" section at the end of the list, with open and delete actions.

**Acceptance criteria:**
- Active items are ordered by next occurrence, nearest first.
- Completed items are last.

### FR-MGT-003 — Details

**Priority:** P0

The user must be able to consult the complete data of an item.

The view should include the URL, the title, the type, the notes, the state and the next occurrence, where applicable.

**Acceptance criteria:**
- The detail shows URL, title or URL fallback, state, next effective date and actions.
- After deletion, the item no longer appears in the list.

### FR-MGT-004 — Editing

**Priority:** P0

The user must be able to change the editable fields of an item.

Editing the descriptive data should not modify the recurrence, except when the user explicitly changes the temporal fields.

**Acceptance criteria:**
- Link, date, time and recurrence are editable.
- Saving persists and recalculates the next occurrence.
- A failed save keeps the previous values.

### FR-MGT-005 — Deletion

**Priority:** P0

The user must be able to delete an item.

**Acceptance criteria:**
- The application asks for mandatory confirmation before deleting.
- The record is removed from operational storage.
- The associated schedules are cancelled.
- The list is updated.
- The system does not show old notifications relating to the deleted item.

### FR-MGT-006 — Search

**Priority:** P1

The user should be able to search items by title and URL.

Search should work locally.

### FR-MGT-007 — Filters

**Priority:** P1

The application should allow filtering by:
- State.
- Content type.
- With or without recurrence.
- With or without active reminders.

### FR-MGT-008 — Archive

**Priority:** P1

The user should be able to archive an item without deleting it.

Archived items should not generate new active reminders.

### FR-MGT-009 — Favourites and tags

**Priority:** P2

The system may allow marking favourites and assigning tags to improve organisation.

### FR-MGT-010 — Monthly calendar view

**Priority:** P1

The user should be able to see the active reminders of a month in a calendar and open the reminders of a day.

The calendar counts the effective occurrences of active reminders. The regular dates of weekly recurrences appear as projected occurrences: derived from the rule, never stored, scheduled or notified. Daily recurrences are summarised under the month title and are not projected on every day. The calendar covers the current month and the next eleven months; past months are not navigable. Overdue occurrences appear in a section above the grid.

**Acceptance criteria:**
- The grid counts only active reminders, by effective date.
- A weekly recurrence shows projected occurrences, visually distinct and not counted.
- A daily recurrence is summarised, not painted on every day.
- The overdue section lists the same occurrences as the Reminders screen.
- Tapping a day lists that day's active reminders; an empty future day offers creation with the date filled in.
- The calendar never presents a projected date as scheduled or notified.

---

## 5.5. Notifications

### FR-NOT-001 — Scheduled notification

**Priority:** P0

The system must ask Android to schedule a notification for the effective occurrence of each active item.

Delivery is approximate. The application does not promise the minute: it asks Android to present the notification around the effective time. The target is 15 minutes under normal conditions; in Doze the system may delay delivery. There is no guaranteed window provided by the API. If the device is off or Android delays the notification past the effective time, the MVP does not send a catch-up notification: the occurrence appears as `Overdue` the next time the application opens. A single catch-up summary notification is P1. Decision: [ADR 0004](./adr/0004-approximate-notification-delivery.md).

**Acceptance criteria:**
- The schedule corresponds to the stored effective date and time.
- Under normal conditions, the notification arrives close to the effective time; in Doze it may be delayed and the test records the delay.
- The notification identifies the item.
- The notification opens the correct record.
- The application handles the necessary permissions.
- A scheduling failure is communicated and does not cause the item to be lost.
- The interface does not promise an exact delivery time.
- A delayed or missed notification does not produce a catch-up notification in the MVP; the occurrence is overdue on the next open.

### FR-NOT-002 — Notification content

**Priority:** P0

The notification should show:
- The item's title or, if there is none, the truncated URL.
- A short message.
- An action to open the record.

The cover and other metadata will be optional in a future phase.

**Acceptance criteria:**
- The notification shows the title or truncated URL, a short message and an open action.
- Tapping opens the correct detail.

### FR-NOT-003 — Postpone action

**Priority:** P1

The notification may include a postpone action, without requiring full navigation to the details screen.

The action uses the same options and the same rules as the postpone screen: it moves the effective occurrence and does not change the recurrence. The action carries the item and the effective date; if the date is no longer the current one, it does not execute.

### FR-NOT-004 — Complete action

**Priority:** P1

The notification may include an action to complete the occurrence.

The action should update the date of the last completion and the effective occurrence consistently, without creating a second occurrence. The action carries the item and the effective date; if the date is no longer the current one, it does not execute.

### FR-NOT-005 — Schedule recovery

**Priority:** P0

The system should be able to rebuild the necessary schedules after a device restart or other system events that invalidate them.

**Acceptance criteria:**
- After reboot, app update, time or time-zone change, permission change or import, every future effective occurrence has an alarm.
- Recovery does not duplicate alarms.

### FR-NOT-006 — Permission management

**Priority:** P0

The application should:
- Explain why the permissions are needed.
- Request authorisation when required.
- Detect when notifications are disabled.
- Inform the user that delivery may be affected.
- Continue to allow data to be saved and consulted.

**Acceptance criteria:**
- The rationale is shown before the system prompt, when the first reminder is created.
- The first request uses the `reminders` channel at default importance and private visibility on the lock screen.
- Without permission, saving and listing still work.
- The list shows `notifications_off` with an `open_settings` action.

### FR-NOT-007 — Changes to the system time

**Priority:** P0

The system should review the schedules affected by time changes, time zone changes or other relevant system changes.

Recurrence is local wall-clock time: "at 9am" remains 9am after a time zone change. The calculation uses the device's current zone. In spring, a non-existent time (for example 02:30) moves to the next valid time. In autumn, an ambiguous time (for example 02:30) uses the first occurrence. Decisions: [ADR 0003](./adr/0003-wall-clock-recurrence.md) and [ADR 0007](./adr/0007-calculation-zone.md).

**Acceptance criteria:**
- Changing time zone does not move the local time of the recurrence.
- The non-existent time in spring neither creates nor loses an occurrence.
- The ambiguous time in autumn does not create two occurrences.
- Each schedule whose effective date depends on the time zone or the time is recalculated once per event.

### FR-NOT-008 — Duplicate notifications

**Priority:** P0

The application should prevent the creation of duplicate schedules for the same logical occurrence.

The logical occurrence is identified by the item and the effective date. Rescheduling, restarting the device or completing the occurrence cannot leave two live schedules for the same occurrence.

**Acceptance criteria:**
- Rescheduling, reboot or completion leaves at most one alarm per item and effective date.
- A second completion does not create a duplicate.

---

## 5.6. Local storage

### FR-DAT-001 — Persistence

**Priority:** P0

Items should be stored in a local database.

**Acceptance criteria:**
- Closing and reopening the app keeps the data.
- Destroying a screen does not delete data.
- Data logic can be exercised without starting a screen.
- A write failure does not silently discard input.

### FR-DAT-002 — Independence from the interface

**Priority:** P0

Closing the application or destroying a screen should not delete the stored data.

**Acceptance criteria:**
- Data logic runs through module interfaces without the UI.
- Destroying a screen does not delete data.

### FR-DAT-003 — Consistency

**Priority:** P0

The database should be the main source of truth.

Android schedules should be rebuildable from the persisted data.

**Acceptance criteria:**
- The database commit happens before the alarm update.
- If the alarm update fails, the record is preserved and recovery retries.
- A failed database write leaves the previous record and alarm unchanged.

### FR-DAT-004 — Migrations

**Priority:** P1

Future changes to the data model should use controlled migration mechanisms.

### FR-DAT-005 — Stable identifiers

**Priority:** P0

Each item should have a persistent identifier, independent of the title and the URL.

**Acceptance criteria:**
- Editing the title or URL does not change the ID.
- Export preserves the ID; import preserves it when the P1 import arrives.

---

## 5.7. Backup and recovery

### FR-BKP-001 — JSON export

**Priority:** P0

The user should be able to export the data to a JSON file. If the document exceeds 5 MiB, the export fails with a message and does not write a partial file.

The export reads items and reminders in a single transaction and serialises and validates the whole document with the same validator as import before opening the destination, so it never produces a file it would refuse to restore. If writing the temporary file fails, it reports `export_error` and leaves an existing destination file untouched. It copies the temporary file to the chosen URI and deletes the temporary file. If the copy fails after the destination is opened, it reports `export_error`, never `export_success`, and deletes the partial destination file; if deletion also fails, it reports `export_error` and warns that a partial file may remain. When a temporary file is unavailable, it writes directly and validates the result before claiming success. If the direct write fails before the destination is opened, it reports `export_error` and leaves an existing destination file untouched; if it fails after opening, it deletes the partial destination file and warns when deletion also fails. Platform failures such as a revoked storage permission report `export_error` and never crash.

The file should include:
- Schema version.
- Identifiers.
- URLs.
- Descriptive data.
- Item states.
- Recurrence rules.
- Next effective date and date of the last completion.
- Definitions relevant to recovery.

**Acceptance criteria:**
- The file matches `api/backup.schema.json`.
- Export above 5 MiB fails with `export_too_large` and leaves no partial file.
- A failed copy reports `export_error` and never reports success.
- A failed temporary write reports `export_error` and leaves an existing destination backup untouched; a platform failure is reported as an export or import error and never crashes.
- A failed direct write before the destination is opened leaves an existing destination backup untouched; a failure after opening deletes the partial file, and if it cannot, the error warns that a partial file may remain.
- The exported data includes items, reminders, rules and preferences.

### FR-BKP-002 — File destination

**Priority:** P0

The user should be able to choose where to save the backup through a file selection interface compatible with Android. The picker suggests the name `riffs-YYYY-MM-DD-HHmm.json`, using the device's local time, and declares the MIME type `application/json`.

**Acceptance criteria:**
- The user chooses the destination through the Android file picker.
- The suggested file name follows `riffs-YYYY-MM-DD-HHmm.json` and uses the device's local time.
- The export declares `application/json`.
- Cancelling the picker writes no file.

### FR-BKP-003 — JSON import

**Priority:** P1

The system should import a valid backup.

Before making changes, it should validate the structure, the schema version and the compatibility of the file. Unknown versions are rejected with the string `import_error`. The picker accepts `application/json` and `text/plain`; the content is validated regardless of the declared MIME type.

**Acceptance criteria:**
- A valid backup is imported.
- An invalid or unknown version is rejected with `import_error`.
- The picker accepts `application/json` and `text/plain`, and validation depends on the content, not the MIME type.

### FR-BKP-004 — Import policy

**Priority:** P1

The first import has a single policy: **replace**. The system deletes the existing operational data and preferences and writes the ones from the backup, in a transaction. The user confirms after seeing a summary of what will be replaced.

**Merge** is left for P2/P3 (decision D-006): without synchronisation between devices, it would require tombstones and conflict rules that the product does not yet need.

**Acceptance criteria:**
- The user sees the summary before confirming.
- The replacement is atomic: either everything goes in, or nothing goes in.
- Cancelling does not change the existing data.
- There is no merge option in this version.

### FR-BKP-005 — Protection against failures

**Priority:** P1

An invalid or incompatible file should not cause the loss of existing data.

**Acceptance criteria:**
- A failure halfway leaves the previous data intact.
- The restored data is committed before the alarms are rebuilt.
- A rebuild failure keeps the restored data and reports `schedule_error` without rolling back or automatic retry.

The import is executed in a transaction and commits before `schedule.rescheduleAll()` runs.

### FR-BKP-006 — Integrity check

**Priority:** P1

The system should verify that the imported records have valid identifiers, URLs and mandatory fields. URL validation accepts any absolute `http` or `https` URL with a host and rejects a URL above 64 KiB in UTF-8 bytes with `invalid_document`; the capture allow-list is not applied on import, so a backup keeps links the user previously confirmed.

**Acceptance criteria:**
- Missing mandatory fields or dangling references reject the file.
- No partial data is written.
- A URL outside the current allow-list is accepted when it is a valid absolute `http(s)` URL with a host.
- A URL without a host or above 64 KiB in UTF-8 bytes rejects the file with `invalid_document`.

### FR-BKP-007 — Local database corruption

**Priority:** P0

When the item database cannot be opened, the application must not delete it silently.

**Rule:** recovery is triggered by a failure to open or migrate the database, or by `SQLITE_CORRUPT`/`SQLITE_NOTADB` from a query; an ordinary query error is shown as an operation error, not as corruption. The MVP does not run `PRAGMA quick_check` on every start. A temporary failure to open is not corruption, including one raised during a migration: storage full, I/O error, a file that cannot be opened or is locked, read-only or denied, and out of memory. It shows that the data could not be opened, without calling the file damaged, and offers only retry. For the other failures, show a recovery screen with two actions: retry opening the same file, and delete the local data. Deletion removes the database and the preferences and returns the application to first launch; it is destructive and requires explicit confirmation. The corrupt file is kept until that confirmation. In the MVP, restoring an exported backup is the P1 recovery path. In-place repair and automatic restore are out of scope for the MVP.

**Acceptance criteria:**
- A corrupt database shows the recovery screen instead of an empty list.
- Retry reopens the same file and does not delete anything.
- A temporary open failure offers retry and no way to delete the data, and a delete confirmation left open removes nothing while the failure is temporary.
- Deleting requires a second, explicit confirmation.
- Cancelling the deletion keeps the file and the screen.
- Deletion removes the database and the preferences and returns the application to first launch.
- The application never reports success after failing to open or delete the database.

### FR-BKP-008 — Cloud backup

**Priority:** P3

The system may allow backups to be exported to or synchronised with Google Drive, upon authorisation.

### FR-BKP-009 — Encrypted backup

**Priority:** P2

The system may offer an optional password-protected export. The decrypted document is the same JSON backup; the encrypted envelope is not part of `schemaVersion` 1 and is not accepted by the MVP importer.

**Acceptance criteria:**
- The user can export with or without a password.
- The password is never stored and cannot be recovered by the application.
- Without the correct password, the file cannot be imported.
- Losing the password means losing that backup.

---

## 5.8. Spotify integration

### FR-SPT-001 — Spotify link detection

**Priority:** P3

The system should identify recognised Spotify links and classify them, where possible, as song, album or playlist.

### FR-SPT-002 — Metadata lookup

**Priority:** P3

The application may obtain:
- Title.
- Artist.
- Album name.
- Year or release date.
- Cover.
- Duration, where applicable.
- External identifier.

### FR-SPT-003 — Fallback

**Priority:** P3

If the API is unavailable, the user should still be able to save the link manually.

### FR-SPT-004 — Metadata storage

**Priority:** P3

The metadata obtained should be stored locally to allow later consultation without depending on further API calls.

### FR-SPT-005 — Authentication and permissions

**Priority:** P3

The integration should use the authentication mechanisms and the permissions allowed by Spotify for the chosen features.

---

## 5.9. Google Drive integration

### FR-GDR-001 — Authorisation

**Priority:** P3

The user should explicitly authorise the access required to the Google account.

### FR-GDR-002 — Manual backup

**Priority:** P3

The user may send a backup to Drive and select a backup to recover.

### FR-GDR-003 — Automatic backup

**Priority:** P3

The application may perform automatic backups according to a configurable frequency.

### FR-GDR-004 — Synchronisation failures

**Priority:** P3

The application should communicate network, authentication or remote storage errors, without deleting local data.

Automatic bidirectional synchronisation is not part of the initial scope and will require its own conflict resolution requirements.

---

# 6. Business rules

This section defines the behaviour that must remain consistent regardless of the interface or the technical implementation.

## BR-001 — Item identity

Each item has a stable identifier. The URL will not be used as a primary key.

## BR-002 — Persistence before scheduling

The item and the reminder are persisted in the same transaction before the application communicates success. If any part fails, neither of them is saved.

The system should then schedule the notification and keep enough information to recover the schedule if a failure occurs.

## BR-003 — One effective occurrence

Each item has at most one effective occurrence. The postponed occurrence and the next regular occurrence never coexist: whichever arrives first replaces the other. Decision: [ADR 0002](./adr/0002-derived-occurrences.md).

## BR-004 — Temporal change

Any change to the date, time or recurrence should invalidate or replace the previous schedule.

## BR-005 — One-off reminder

An item without recurrence should not create a new occurrence after completion.

## BR-006 — Recurring reminder

A recurring item advances to the next occurrence according to the configured rule.

In the MVP, the only advance policy is **Fixed calendar**: the next occurrence exists whether or not the current one is completed. **After completion** is P2 and is not offered in the MVP.

## BR-007 — Postponement

Postponing an occurrence changes the effective date without deleting the item or changing the original recurrence rule.

If the next regular occurrence arrives before the postponed occurrence is completed, the regular one replaces the postponed one. Two pending occurrences do not remain.

## BR-008 — Deletion

Deleting an item should cancel its schedules and prevent new notifications relating to that item from being presented.

## BR-009 — Archive

An archived item remains stored, but should not produce new notifications.

## BR-010 — Offline availability

Local operations should not depend on responses from external services.

## BR-011 — Independent backup

The backup should not depend directly on the internal format of the database.

## BR-012 — Safe import

The import should validate the data and protect the existing records against partial errors.

## BR-013 — Time and time zone

The system distinguishes the date and time intended by the user from the absolute instant used for scheduling.

The source date and time are **local wall-clock time**; the absolute instant is derived. The calculation uses the device's current zone; the stored `zoneId` is updated on the change, preserving the local time. Changing time zone does not move the local time of the recurrence. In spring, a non-existent time moves to the next valid time. In autumn, an ambiguous time uses the first occurrence. Decisions: [ADR 0003](./adr/0003-wall-clock-recurrence.md) and [ADR 0007](./adr/0007-calculation-zone.md).

## BR-014 — External links

The application stores a reference to the content; it does not guarantee that the source service remains available or that the user has access to the content.

## BR-015 — Notification errors

The inability to present a notification should not be treated as deletion or completion of the item.

---

# 7. States and lifecycle

## 7.1. Item states

The definition of the terms is in [`CONTEXT.md`](../CONTEXT.md); this table is the source of the behaviour.

In the MVP, an item is **Active** or **Completed**. **Deleted** is not a stored state: it is the absence of the record.

| State | Description | Phase |
|---|---|---|
| Active | The item has an effective occurrence and takes part in the reminder cycle. | MVP |
| Completed | The one-off reminder was completed and generates no future occurrences. | MVP |
| Without reminder | The item exists without an associated reminder. The model allows it; the MVP does not create this state. | P1 |
| Suspended | The item exists, but temporarily generates no notifications. | P1 |
| Archived | The item is kept outside the main operational list. | P1 |

Completing a recurring occurrence does not complete the item: the series remains active.

## 7.2. States of an occurrence

The MVP does not store occurrences as records. Only the next effective occurrence exists; the presented state is derived from the effective date and the last action. Decision: [ADR 0002](./adr/0002-derived-occurrences.md).

| State | Description | Persisted? |
|---|---|---|
| Pending | The effective date has not yet passed. | Derived |
| Overdue | The effective date passed without completion and without replacement by the next regular occurrence. | Derived |
| Postponed | The occurrence is pending and the effective date has been moved. The rule has not changed. | Derived from the effective date |
| Complete | The user marked the occurrence as lived. Updates the date of the last completion; does not create a history record. | Action |
| Missed | The occurrence was replaced by the next regular one without any action. Only recorded once history exists. | P2 |

`Notified`, `Cancelled` and `Ignored` are not MVP states:
- **Notified** is a delivery event, not observable with any guarantee.
- **Cancelled** is a transition to deletion or replacement, not a stored state.
- **Ignored** requires history to be distinguished from an overdue occurrence.

## 7.3. Main transitions

- **Active → Completed**: complete the one-off reminder.
- **Active → Deleted**: delete the item.
- **Pending → Postponed**: postpone the effective occurrence.
- **Pending or Overdue → Complete**: complete the occurrence. If it is recurring, the item remains Active; if it is one-off, it becomes Completed.
- **Pending or Overdue → replaced**: the next regular occurrence arrives and the previous one without action ceases to exist. With history it would be `Missed`.
- **Suspended ↔ Active** and **Archived ↔ Active**: P1.

Invalid transitions are prevented. Completing the same occurrence twice does not create two future occurrences.

---

# 8. User experience and interface requirements

## 8.1. UX principles

- Fast capture.
- Clear visual hierarchy.
- Main actions easily identifiable.
- Consistency between screens.
- Immediate feedback after operations.
- Useful empty states.
- Understandable error messages.
- Accessibility and comfortable use on small screens.

## 8.2. Screens, states and design

The source of the screens, flows, visual states, navigation and interaction rules is the [UX Specification](./ux-specification.md). The `SCR-*` identifiers are defined and numbered only in that document (ADR 0001). The design system and the tokens live only in [design-brief.md](./design-brief.md).

The PRD does not repeat screens, visual states or components.

---

# 9. Conceptual data model

The source of the entities, keys, invariants and derived data is [data-model.md](./data-model.md). The PRD does not repeat the data model.

The rule the model must respect is in section 7: there is a single effective occurrence per item, occurrences are not stored as records in the MVP and history is outside the MVP. Decision: [ADR 0002](./adr/0002-derived-occurrences.md).

---

# 10. Non-functional requirements

## NFR-001 — Data reliability

The application should persist records before communicating success to the user.

## NFR-002 — Temporal consistency

Data and schedules should remain coherent after creation, editing, postponement, completion and deletion operations.

## NFR-003 — Offline operation

Consulting and managing local data should not require connectivity.

## NFR-004 — Performance

On a reference device defined in [`testing.md`](./testing.md) — a mid-range Android device from 2023 or later, API 33+; the exact model is unverified until 0.1.0:
- Cold start up to the interactive list: ≤ 2 s.
- Saving or editing an item: ≤ 200 ms p95.
- Scrolling list: 60 fps.
- Any operation taking more than 100 ms shows a loading state.
- No storage operation blocks the interface.

## NFR-005 — Privacy

Data should remain local by default. Any transfer to external services should correspond to a feature explicitly used by the user.

## NFR-006 — Security

The application should validate imported data and avoid executing received content as if it were code.

URLs will be treated as data, not as executable instructions.

## NFR-007 — Maintainability

The recurrence, storage, notification and backup logic should be separated from the interface.

## NFR-008 — Compatibility

The application works from API 26 (Android 8.0). The `targetSdk` follows the latest stable version at the time of implementation. Decision: [ADR 0005](./adr/0005-native-kotlin-stack.md).

## NFR-009 — Accessibility

- Minimum contrast of 4.5:1 for normal text and 3:1 for large text.
- Touch targets of at least 48 × 48 dp.
- TalkBack announces the name, state and action of each control.
- The main actions do not depend on non-obvious gestures.

## NFR-010 — Recovery

The application should be able to rebuild the schedules from the persisted data when the system mechanisms invalidate them.

## NFR-011 — Portability

The backup should use a versioned format independent of the internal database schema.

## NFR-012 — Evolution

External integrations should be optional modules, with no mandatory dependencies in the central logic.

## NFR-013 — Resource consumption

The application does not poll. Background work is limited to scheduling, rescheduling and recovering occurrences; it does not maintain constant periodic activity.

## NFR-014 — Transparency

The system should clearly communicate permission limitations, scheduling failures and backup errors.

## NFR-015 — Local capacity

Local storage supports 10,000 items on the reference device. A backup that would exceed 5 MiB fails with `export_too_large` instead of producing a partial file.

---

# 11. Technical architecture

The source of the architecture, the layers, the modules and the seams is [`ARCHITECTURE.md`](./ARCHITECTURE.md). The decisions that are hard to reverse live in [`adr/`](./adr/). The PRD does not fix the stack or the internal organisation.

The stack is chosen in [ADR 0005](./adr/0005-native-kotlin-stack.md); the architecture and the modules are in [`ARCHITECTURE.md`](./ARCHITECTURE.md).

---

# 12. Notification strategy

The source of the mechanism, the scheduling flow and the recovery is [`ARCHITECTURE.md`](./ARCHITECTURE.md), with the approximate delivery decision in [ADR 0004](./adr/0004-approximate-notification-delivery.md).

The PRD fixes the behaviour: one effective occurrence per item, approximate delivery with a target of 15 minutes under normal conditions and recovery after a restart, a time change, a time zone change, an application update, an import and a change of permissions.

---

# 13. Backup strategy

The source of the file format, the compatibility between versions and the import is [`data-model.md`](./data-model.md) and [`api.md`](./api.md), with the versioned JSON contract in `api/`.

The PRD fixes the behaviour: export P0; import P1 only with **replace**, atomic and preceded by validation and a summary; **merge** is left for P2/P3 (D-006).

---

# 14. Security and privacy

The source of the assets, actors, trust boundaries, threats and rules is [`security.md`](./security.md).

The PRD fixes the behaviour: the first version does not send data to a server of its own; external integrations are optional and use the minimum permissions; the backup may contain personal data and the user chooses the destination.

---

# 15. Test plan

The source of the strategy, the test types, the fixtures and what must be covered is [`testing.md`](./testing.md).

The PRD fixes what cannot go untested: recurrence and anchor day calculation; local wall-clock time and DST; one effective occurrence; postponing without changing the rule; completing without duplicating; validation and duplicate warning; schedule recovery; atomic export and import; permissions; and the main flows on a real device.

---

# 16. Development plan

The source of the phases, milestones, issues and delivery criteria is [`process.md`](./process.md) and the issue tracker. The PRD does not fix the order of implementation or the stack.

The backlog cuts vertical slices by risk: first the foundation that compiles, tests and installs; then capture, persistence and backup; then time and notifications; then sharing; finally the consolidation of the MVP. Search, archive, monthly and custom recurrence do not block the MVP.

---

# 17. MVP completion criteria

The MVP will be considered complete when:

- [ ] It is possible to save links manually.
- [ ] The application receives links through Android sharing.
- [ ] URLs are validated.
- [ ] A URL that is already saved produces a non-blocking warning.
- [ ] A link outside the supported services is confirmed before saving.
- [ ] It is possible to define date and time; there is no creation without a date.
- [ ] It is possible to define daily and weekly recurrence.
- [ ] It is possible to change the date, the time and the recurrence of an existing item.
- [ ] Items can be listed, consulted, edited and deleted.
- [ ] The notification shows the title or the URL and opens the correct record.
- [ ] It is possible to postpone the effective occurrence without changing the rule.
- [ ] It is possible to complete an occurrence; a one-off reminder ends and a recurring one keeps the next regular occurrence.
- [ ] There is at most one effective occurrence per item; postponed and regular never coexist.
- [ ] Reminders are scheduled through `AlarmManager.setAndAllowWhileIdle()`, with approximate delivery and without promising the minute.
- [ ] Schedules are updated when the temporal data changes, including time zone changes and daylight saving time changes.
- [ ] Schedule recovery has been tested.
- [ ] Permission limitations are communicated.
- [ ] It is possible to export the data to JSON, choosing the destination.
- [ ] A failed export reports `export_error` and never reports success.
- [ ] A corrupt local database offers retry and requires explicit confirmation before deletion.
- [ ] Share text without a URL fills the Link field and shows `invalid_url`.
- [ ] Editing a link to an existing URL shows the non-blocking duplicate warning.
- [ ] A failed direct export write leaves no partial file, or warns that one may remain.
- [ ] A manual link above 64 KiB shows `invalid_url` and is not saved.
- [ ] Confirmed recovery deletion removes the database and preferences and returns to first launch.
- [ ] Identifiers remain stable after editing and backup.
- [ ] Data persists after closing and reopening the application.
- [ ] The application works offline for the essential operations.
- [ ] The MVP does not keep occurrence history.
- [ ] The main flows have been tested on a real device.
- [ ] The P0 requirements have approved acceptance tests.

---

# 18. Product decisions

Closed decisions do not become open questions again. A change requires a new ADR or an explicit revision of this PRD.

| ID | Decision | Where it is recorded |
|---|---|---|
| D-001 | In the MVP, the advance policy is **Fixed calendar**. **After completion** is P2. | Section 5.2, BR-006 |
| D-002 | **Ignore** is P2 and does not exist in the MVP; without history it does not produce a state distinct from becoming overdue. | Sections 5.3, 7.2 |
| D-003 | Notification delivery is approximate, with a target of 15 minutes under normal conditions; there is no guaranteed window or exact alarms in the MVP. | FR-NOT-001, ADR 0004 |
| D-004 | Duplicates are allowed with a non-blocking warning. The comparison is conservative and detection is P0. | FR-CAP-006 |
| D-005 | Monthly recurrence preserves the anchor day: 31 → last day of the short month → 31. | FR-SCH-005 |
| D-006 | The P1 import only **replaces**, in a transaction. **Merge** is left for P2/P3. | FR-BKP-004 |
| D-007 | Minimum Android version: API 26 (Android 8.0); the `targetSdk` follows the latest stable version. | ADR 0005, NFR-008 |
| D-008 | The MVP does not keep occurrence history. | FR-OCC-004, section 7.2 |
| D-009 | Tags and favourites are P2. | Section 4.2 |
| D-010 | The first distribution is personal (direct installation); public release comes later. | `PRODUCT.md`, architecture phase |
| D-011 | Recurrence is local wall-clock time; the calculation uses the device's current zone and changing time zone does not move the time. DST: a non-existent time moves to the next one; an ambiguous one uses the first. | BR-013, ADR 0003, ADR 0007 |
| D-012 | Postponing moves only the effective occurrence; the rule does not change and two occurrences do not coexist. | FR-OCC-001, ADR 0002 |
| D-013 | Occurrences are not stored as records in the MVP; the state is derived. | Section 7.2, ADR 0002 |
| D-014 | In the MVP, every item created has a date; there is no creation of an item without a reminder. | FR-CAP-001, `CONTEXT.md` |
| D-015 | The licence is **AGPL-3.0-or-later**. The MVP is for personal use; public distribution follows the same licence. | `README.md`, `LICENSE`, `docs/process.md` |
| D-016 | Share extraction prefers `EXTRA_TEXT`, falls back to decoded `EXTRA_HTML_TEXT`, takes the first `http(s)` URL, trims trailing punctuation and stops at 64 KiB. | FR-CAP-003 |
| D-017 | Export validates the whole document, writes a temporary file, copies it to the chosen URI and deletes the temporary file; a failed temporary write leaves the destination untouched, a failed copy reports `export_error` and never claims success, and platform failures map to errors, with a direct-write fallback when no temporary file is available. | FR-BKP-001 |
| D-018 | Import commits the restored data first and rebuilds alarms afterwards; a rebuild failure keeps the data and reports `schedule_error` without rolling back or automatic retry. | FR-BKP-005 |
| D-019 | A corrupt item database shows a recovery screen with retry and a confirmed destructive delete; the corrupt file is kept until confirmation, and backup restore is the P1 recovery path. | FR-BKP-007 |
| D-020 | The notification rationale is shown when the first reminder is created, before `POST_NOTIFICATIONS`; the channel is `reminders` at default importance, private on the lock screen, and no exact-alarm permission is requested. | FR-NOT-006 |
| D-021 | The music-service allow-list is advisory: an unknown host requires explicit confirmation, and a navigation path only warns; neither is silently rejected or silently saved. | FR-CAP-007 |
| D-022 | Share text without a URL fills the Link field with the received text and shows `invalid_url`; the user can correct it. | FR-CAP-003 |
| D-023 | The unknown-host confirmation is requested every time; it is not remembered between links or sessions. | FR-CAP-007 |
| D-024 | The allow-list includes the legacy Apple Music hosts `itunes.apple.com` and its subdomains. | FR-CAP-007 |
| D-025 | Only the fixed Amazon Music country hosts listed in FR-CAP-007 are treated as Amazon Music; the `music.amazon.` prefix alone does not match, and other Amazon hosts, including `amazon.com/music/...`, require confirmation. | FR-CAP-007 |
| D-026 | A failed direct export write deletes the partial destination file only after the destination is opened; if opening fails, an existing backup stays untouched, and if deletion also fails, `export_error` warns that a partial file may remain. | FR-BKP-001 |
| D-027 | Recovery deletion removes the database and the preferences and returns the application to first launch. | FR-BKP-007 |
| D-028 | The non-blocking duplicate warning also applies when an edit changes the link to an equivalent URL. | FR-CAP-006 |
| D-029 | The manual Link field is capped at 64 KiB; above that it shows `invalid_url` and does not save. | FR-CAP-001 |
| D-030 | The application package is `io.github.creativedean.riffs`, fixed before the first release. | `ARCHITECTURE.md`, `configuration.md` |
| D-031 | Saving a reminder opens its detail screen. | FR-CAP-001, SCR-002 |
| D-032 | The export picker suggests `riffs-YYYY-MM-DD-HHmm.json`, using the device's local time. | FR-BKP-002 |
| D-033 | Export declares `application/json`; import accepts `application/json` and `text/plain`, validating the content regardless of MIME type. | FR-BKP-002, FR-BKP-003 |
| D-034 | Import accepts any absolute `http(s)` URL; the capture allow-list is not applied to backup content. | FR-BKP-006 |
| D-035 | The MVP sends no catch-up notification when delivery is delayed or missed; the occurrence is overdue on the next open. A summary catch-up is P1. | FR-NOT-001 |
| D-036 | Until import ships in 0.2.0, Room migrations are additive only; a destructive migration blocks the release. | `data-model.md`, `process.md` |
| D-037 | Import rejects a host-less URL or a URL above 64 KiB in UTF-8 bytes with `invalid_document`, in addition to validating an absolute `http(s)` URL. | FR-BKP-006 |
| D-038 | A completed one-off item has no "Revisit" action in the MVP; the user creates a new item. "Revisit" is P1. | FR-OCC-002, SCR-005 |
| D-039 | Recovery triggers on open or migration failure and on `SQLITE_CORRUPT`/`SQLITE_NOTADB`; no `quick_check` on every start. A temporary open failure offers only retry and never deletion. | FR-BKP-007 |
| D-040 | Encrypted backup is P2 and optional; the MVP and P1 export unencrypted JSON, and the password is never stored. | FR-BKP-009, `security.md` |
| D-041 | Public distribution uses GitHub Releases with a signed APK and a source tag; `PRIVACY.md` is published before it, and stores require a new decision. | `process.md` |
| D-042 | The calendar is P1 and counts only effective occurrences; weekly regular dates are projected as forecasts, never stored or scheduled, daily recurrences are summarised, and the view covers the current month and the next eleven months. | FR-MGT-010, SCR-016 |

---

# 19. Traceability

Identifiers are stable, unique and never reused. The register of prefixes, ranges and owners lives in [`traceability.md`](./traceability.md).

Rules:
- A requirement has an `FR-*`; a business rule has a `BR-*`.
- A screen has an `SCR-*` defined only in the UX Specification.
- An architectural decision has a numbered ADR in `docs/adr/`.
- An issue or test cites the requirement it verifies; it does not invent a new identifier for the same requirement.
- A removed identifier is not reused.

Traceability makes it possible to answer: which requirement originated the feature, where it is represented in the design, where it was implemented, how it is tested and what remains to be implemented.

---

# 20. Technical references

- Android Developers — Receive data from other apps: https://developer.android.com/training/sharing/receive
- Android Developers — Create notifications: https://developer.android.com/develop/ui/compose/notifications/create-notification
- Android Developers — Schedule alarms: https://developer.android.com/develop/background-work/services/alarms
- Android Developers — WorkManager: https://developer.android.com/topic/libraries/architecture/workmanager
- Android Developers — Room: https://developer.android.com/training/data-storage/room
- Android Developers — Access documents and files: https://developer.android.com/training/data-storage/shared/documents-files
- Spotify for Developers — Web API: https://developer.spotify.com/documentation/web-api/

---

# 21. Conclusion

Riffs should be developed as a local-first Android application, centred on the fast capture of musical content and on revisiting it through reminders.

The first version focuses on local persistence, capture by sharing, daily and weekly recurrence on a fixed calendar, approximate notifications, postponing and completing, and JSON backup. Outside the MVP are monthly and custom recurrence, recurrence after completion, import (replace is P1; merge is P2/P3), search, archive, suspension, history, tags and external integrations.

The product decisions are closed in section 18. The product's success will depend less on the number of features and more on the ability to make the process of saving and revisiting music simple, reliable and predictable.

The stack, the architecture, the data model and the backup contract are defined before the code.
