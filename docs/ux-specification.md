# UX Specification — Riffs

> [Português](pt/ux-specification.md)

**User experience and interface**

| Field | Definition |
|---|---|
| Product | Riffs |
| Platform | Android |
| Reference document | [PRD](./prd.md) |
| Stack | [ADR 0005](./adr/0005-native-kotlin-stack.md) |
| Terms | [`CONTEXT.md`](../CONTEXT.md) |

---

## 1. Purpose of this document

This specification defines how the user interacts with the Riffs application, from the moment a music or album link is saved until the moment a reminder arrives and the user listens to that content again.

The document serves as a reference for:
- Creating the wireframes and prototypes in Figma.
- Defining the visual hierarchy and the interface components.
- Implementing the screens and behaviours on Android.
- Ensuring consistency between navigation, notifications, scheduling and data management.
- Testing the main user flows.

Composition, dimensions, colours and typography live in [`design-brief.md`](./design-brief.md).

## 2. UX principles

### 2.1. Capture first, configure later

The main goal is to let a song or an album be saved with the least possible effort. The user must not be forced to fill in many fields before being able to save a link.

### 2.2. Time is the central element

The application organises content by the date on which it should return to the user's attention. It is not, first and foremost, a music library nor a music player.

### 2.3. The next action must be obvious

On every screen, it must be clear what the user can do next: open a content, postpone a reminder, complete an occurrence or create a new reminder.

### 2.4. Recurrence must be predictable

A recurring rule represents a stable pattern. Postponing an occurrence does not change that pattern. The application calculates and presents the next occurrence according to the defined rules.

### 2.5. The data belongs to the user

Reminders must remain accessible without an Internet connection. Exporting and importing data must be understandable, and external integrations must be optional.

### 2.6. The interface must be light

Avoid complex dashboards, decorative charts, social features and elements that draw attention away from the reminder list.

---

## 3. The user's mental model

The application must present three distinct concepts:

**Reminder:** the schedule that determines when an item returns to the user's attention. In the interface, the card is called "reminder" and shows the item and the effective date.

**Occurrence:** a concrete instance of that reminder, associated with a date. A recurring reminder may produce several over time; the MVP stores only the next one.

**Content:** the external resource identified by the saved link. The item stores the link and the user's data.

Example:

- Reminder: "Listen again — Discovery, Daft Punk".
- Recurrence: every week.
- Effective occurrence: 20 November, postponed from 15 November.
- Next regular occurrence: 22 November, calculated by the weekly rule.

Postponement does not permanently shift the calendar. The application stores the effective date and the postponed flag; the regular date is derived from the rule.

---

## 4. Information architecture

The main navigation must be simple and centred on reminders.

### 4.1. Main navigation

The bottom navigation bar has three destinations. The calendar joins in P1 as the second destination; the MVP ships Reminders and Settings.

1. **Reminders** — main chronological view, including overdue, upcoming and completed reminders (MVP).
2. **Calendar** — monthly view of the active reminders, with the selected day's reminders and the overdue section (P1).
3. **Settings** — preferences, notifications, export and application information (MVP); import (P1).

Search is not a destination: it is an action in the Reminders header and opens the search screen (SCR-009, P1).

The add action is always available in the Reminders header.

No music library section is needed in the MVP. Music information appears inside the reminder cards.

### 4.2. Navigation hierarchy

```text
Reminders
├── Create reminder
│   ├── Enter link
│   ├── Set date
│   ├── Set recurrence
│   └── Save
├── Search (P1)
│   ├── Filters
│   └── Reminder detail
├── Reminder detail
│   ├── Open content
│   ├── Postpone occurrence
│   ├── Complete occurrence
│   ├── Edit reminder
│   └── Delete reminder
├── Calendar (P1)
│   ├── Month navigation
│   ├── Day list
│   ├── Overdue section
│   └── Reminder detail
└── Settings
    ├── Notifications
    ├── Data and backup
    └── About (SCR-017)
```

SCR-015 (data recovery) is a blocking startup state, not part of the navigation hierarchy.

---

## 5. Screens and functional specifications

The quoted texts are illustrative English. The exact string is the pt-PT value and key in [`ui-copy.md`](./ui-copy.md); where they diverge, `ui-copy.md` wins.

### SCR-001 — Reminders: chronological view

**Goal:** let the user quickly understand what should be revisited, what is overdue and what is scheduled soon.

**Interface elements:**

1. Header with the title "Reminders".
2. Access to search (P1; in the "All" navigation).
3. Quick filters (P1): "All", "Overdue", "Today" and "Upcoming".
4. List of reminders organised by time groups.
5. Reminder creation button: the extended FAB (`create`), above the bottom navigation.
6. Bottom navigation.

**Suggested chronological grouping:**
- Overdue.
- Today.
- Tomorrow.
- Next 7 days.
- Later.
- Completed, at the end of the list, with open and delete actions.

Groups without content may be omitted. Each card has at most 3 lines of text and no fixed height; it grows with the font scale, so the list remains easy to scan.

**Content of each card:**
- Album cover (P3, when available).
- Title, when it exists; otherwise, the URL.
- Content type, when given, on the line under the title, which then keeps to one line.
- Artist (P3, when known).
- Date or time indication of the reminder.
- Discreet recurrence indicator, when applicable.
- Access to the detail.

The date must be visually clear. The title, or the URL when there is no title, is the most prominent textual element.

**What comes back next:** the only filled card is the next reminder to come back, the first one that is not overdue, and it adds the relative time to its date line (for example «Hoje, às 14:00 · daqui a 3 h 30»). The overdue group is one quiet row with its count and the title of the first overdue reminder; touching it expands the cards, and it opens by itself only when nothing else is pending. An overdue card is never filled.

**Interactions:**
- Tapping a card: opens the reminder detail.
- Tapping the FAB: starts creation. It collapses to its icon while the list scrolls and lifts above the snackbar.
- Swiping a card right: completes the occurrence; swiping left: postpones it to tomorrow. Both show Undo. This is an optional shortcut (see below).
- Tapping a filter: changes the items presented.
- Opening search: lets the user find a reminder by title, artist, link or tag, if the tag exists.

The postpone, complete and delete actions must not depend on gestures: they are always available in the detail. Swiping a card is an optional shortcut for complete (right) and postpone to tomorrow (left), and TalkBack exposes the same two actions as custom actions on the card. Delete has no gesture. A completed item cannot be swiped; only open and delete are available.

**Empty state:**

Title: "You don't have any reminders yet"

Text: "Save a song or an album so you can listen to it again later."

With no data this is also the first launch (SCR-014): the screen adds `welcome_title`, and its primary action is `save_first`.

**State with no filter results:**

Text: "There are no reminders in this category."

Secondary action: "View all"

**Acceptance criteria:**
- Reminders are ordered according to the effective date of the occurrence.
- Overdue items are easily identifiable.
- A postponed occurrence appears on its new effective date.
- The list updates after creating, editing, postponing or completing a reminder.
- The interface clearly distinguishes a one-off reminder from a recurring one.
- An empty completed section shows `completed_empty`.

### SCR-002 — Create reminder

**Goal:** save a content and define when it should appear again.

The flow must work both when the user starts inside the application and when the user shares a link from another application.

**Fields and controls:**

**A. Content**
- "Link" field.
- "Paste" action, when there is text in the clipboard and it is appropriate.
- Optional "Name" field; without it the list shows the URL.
- Optional "Artist" field: P3, metadata.
- Cover preview: P3, metadata.

**B. Scheduling**
- "First reminder" field.
- Date picker.
- Time picker, if the time is configurable.
- "Repeat" option.
- Optional "Type": song, album, playlist or other. One at most; tapping the selected one again leaves it unknown.

Date and time may use separate labels (`field_date`, `field_time`) or the combined `field_first_reminder`. "Name" follows the link; "Type" and "Notes" come after "Repeat", so the optional fields do not push the schedule off the screen. The labels are `field_name`, `field_type` and `field_notes`.

**C. Final action**
- Primary button "Save reminder", in the fixed action bar at the bottom of the form (CMP-014), so it is visible without scrolling.
- Secondary action to cancel or go back.

**Expected behaviour:**
- The link is mandatory. Name, type and notes are optional and never block saving; name and notes are saved without surrounding spaces. Name takes up to 200 characters and notes up to 10 000; what is typed or pasted beyond that is left out, and the text already there is kept.
- The application validates the link format and informs the user when it is not valid.
- The absence of metadata does not prevent creation, as long as there is a valid link.
- Recurrence is optional.
- The values entered must be preserved if a validation error occurs.
- The save button shows a processing state while the write is in progress.
- When validation fails, the form scrolls to the first invalid field and the action bar shows a one-line summary of that error.

**Initial date:**

The default time comes from `defaultReminderTime`. The date is today if that time has not yet passed; otherwise, it is tomorrow. No recurrence is imposed.

The application prevents choosing a past date and shows the `past_date` message. Today's date is only accepted if the time has not yet passed.

**Link validation:**

If the user enters an invalid link, present:

"This link doesn't look valid. Check the address and try again."

Do not delete the text entered. The Link field accepts at most 64 KiB; above that it shows `invalid_url` and does not save. If the link is empty, show `link_required`; if the date is missing, show `date_required`; an invalid time shows `time_invalid`. The date and time pickers confirm with `ok`.

**Domain outside the supported services:**

If the host is not in the supported-service list, show a confirmation that presents the link, including the host. Save only after an explicit confirmation; cancelling keeps the form and saves nothing. The confirmation is requested for every link and is not remembered.

**Navigation path:**

If the path is a home, feed, search or results page, show a non-blocking warning and still allow saving.

**Duplicate link:**

If the link already exists, present a non-blocking warning:

"This content is already saved."

The interface must allow opening the existing reminder (outlined button) or continuing (text button), in case the user wants to save a different configuration for the same content. The fixed Save remains the only filled button.

The comparison is conservative: it ignores surrounding spaces and the case of the scheme and the domain; it preserves the path, the parameters and the fragment.

**Acceptance criteria:**
- It is possible to create a reminder with only a valid link and a date.
- It is possible to save without automatic metadata.
- Errors do not cause the filled-in data to be lost.
- Saving opens the detail of the new reminder.
- Cancelling does not create an incomplete reminder.
- An unknown host is saved only after explicit confirmation, and the confirmation is requested again on the next link.
- A navigation path warns and can still be saved.

### SCR-003 — Receiving a link through Android share

**Goal:** let the user save content from applications such as Spotify, YouTube or a browser, without copying and pasting manually.

**Flow:**
1. The user opens the share menu of the source application.
2. Selects Riffs.
3. The application opens the creation form.
4. The "Link" field is filled in with the received URL.
5. The user confirms or adjusts the data and the scheduling.
6. Saves the reminder.
7. The application opens the detail of the new reminder.

**Behaviour:**
- The shared link must be preserved. When the source application is available, show `shared_from`; otherwise show `shared_from_unknown`.
- The shared text follows the precedence in FR-CAP-003: `EXTRA_TEXT`, then decoded `EXTRA_HTML_TEXT`; the first `http(s)` URL is extracted and trailing punctuation is trimmed.
- The host is checked against the supported services. A host outside the list shows a confirmation that names the host; only an explicit confirmation saves, and cancelling keeps the form with the data already entered.
- Shared text above 64 KiB is rejected with `share_too_large`; the form is not filled. A dialog (`share_too_large_title`, `share_too_large`) is all that opens, and `ok` returns to the source application.
- A navigation path shows a non-blocking warning and still allows saving.
- The user must be able to cancel without creating a record.
- If the shared text contains a URL, it is extracted; if it does not, the received text fills the Link field and `invalid_url` is shown, so the user can correct it without losing the text.
- The share flow must not require Spotify authentication in the MVP.
- The application must accept shared content even if the metadata cannot be obtained.

**Acceptance criteria:**
- Riffs appears as a share target for the supported content types.
- The form receives the link correctly.
- The application does not create duplicates silently.
- The user can finish the flow without losing the received link.
- A link outside the supported services is saved only after confirmation.
- A navigation path warns and can still be saved.

### SCR-004 — Configure recurrence

**Goal:** let the user define when the content should appear again.

Recurrence must be inside both the creation form and the editing form.

**MVP options:**
- Do not repeat.
- Every day.
- Every week.

Monthly recurrence and custom interval are P1 and do not appear in the MVP. The "Custom" option only enters when that phase is opened.

**Presentation:**

When there is no recurrence, show `recurrence_none_summary`. The rule summary must be written in natural language, for example:

"Repeat every week."

**Fundamental rule:**

The next occurrence is calculated automatically from the rule, without the user having to create a new reminder. There is at most one effective occurrence per item.

In **Fixed calendar**, completing an occurrence does not create a second one: the next is already determined by the rule. In a one-off reminder, completing ends the item's cycle.

**Handling dates:**
- Recurrence is local wall-clock time: "at 9am" remains at 9am after changing time zone.
- In spring, a non-existent hour moves to the first valid hour after it; in autumn, an ambiguous hour uses the first occurrence.
- Monthly recurrence (P1) preserves the anchor day: 31 → last day of the short month → 31.
- A completed occurrence does not reappear as pending.
- The recurrence rule remains separate from any temporary postponement.

**Acceptance criteria:**
- The rule summary matches the selected values.
- The user can distinguish "Do not repeat" from a recurring rule.
- The next occurrence is calculated automatically.
- Postponement does not change the regular pattern.
- Changing time zone does not shift the local time.
- Calendar edge cases are tested.

### SCR-005 — Reminder detail

**Goal:** present all the relevant information about a reminder and make its main actions available.

**Elements:**
- Content cover, if available (P3).
- Title; otherwise the URL.
- Content type and notes, when given, labelled `field_type` and `field_notes`.
- Artist or additional information, when known (P3).
- Original link.
- Date the item was saved.
- Next effective date of the reminder.
- Recurrence rule, if it exists.
- State of the current occurrence.
- Main actions.

Section labels use `label_next_occurrence`, `label_recurrence`, `label_state` and `label_original_link`; a completed item shows `item_completed`.

**Main actions:**
1. "Complete" (filled) and "Postpone" (outlined), in the fixed action bar at the bottom of the detail (CMP-014); a completed item has no bar.
2. "Open content", as the link row of the facts list, with an open icon.
3. "Edit".
4. "Delete", inside a secondary menu or a less prominent area.
5. "Retry scheduling", when the last attempt failed.

For a completed item, only "Open content" and "Delete" remain. To revisit the content, create a new item; a dedicated "Revisit" action is P1.

**Open content:**
- Tries to open the URL in the corresponding application or through Android.
- If there is no compatible application, the system may open the link in a browser.
- If the content cannot be opened, present a useful message and keep the reminder intact.
- If there is no Internet connection, present `open_content_offline`.

**Scheduling failure:**
- When the last scheduling attempt failed, the detail shows `schedule_error` and a "Retry" action.
- A successful retry shows `reschedule_success` and clears the failure.

**Complete:**
- Marks the current occurrence as lived and stores the date of the last completion.
- In a recurring reminder on fixed calendar, the next regular occurrence is already determined; completing does not create a second one.
- In a one-off reminder, the item becomes completed and does not generate future occurrences.
- The interface confirms the action discreetly.

**Acceptance criteria:**
- Title, effective date, state and main actions are on the detail screen.
- "Complete" and "Postpone" stay visible without scrolling.
- Destructive actions are not confused with the primary action.
- Completing an occurrence does not store history (out of the MVP).
- Completing twice does not create two future occurrences.
- The detail is updated after any change.

### SCR-006 — Postpone occurrence

**Goal:** let the user choose another date for an occurrence without changing the reminder's permanent rule. Screen title: `postpone_title`.

**Flow:**
1. Tap "Postpone".
2. Tap a quick option: it applies at once. Undo after a quick option is deferred until the application has a snackbar. For a custom date, tap "Choose date", pick the date and time, and confirm; Confirm only appears after a date is chosen.
3. The occurrence moves to the new effective date.

**Proposed quick options:**
- Later today: three hours ahead, rounded up to the next full hour; offered only while it stays on the same day.
- Tomorrow, at the default reminder time.
- In 7 days, at the default reminder time.
- Choose date.

The quick options are adapted to the current date and time; a date chosen in the past is rejected with the `past_date` message.

**Business rule:**

Postponement affects only the effective occurrence. It does not change the interval, the base date or the future pattern of the recurrence. Show `postpone_keeps` to explain that only this occurrence moves.

The application keeps:
- The effective date after the postponement.
- The flag that the occurrence was postponed.
- The recurrence rule, unchanged.

The regular date is derived from the rule; a second date is not stored. There is no history nor moment of postponement in the MVP.

**Example:**

A reminder repeats every week, with an occurrence planned for 15 November. The user postpones it to 20 November.

The result is:
- Effective occurrence: 20 November.
- Recurrence rule: still weekly.
- Next regular occurrence: 22 November, calculated from the original calendar, not from the postponement.

If the next regular occurrence arrives before the postponed one is completed, the regular one replaces the postponed one. The user sees a single occurrence, not two.

**Acceptance criteria:**
- The user can postpone to a custom date.
- The occurrence appears in the chronological list on the new date.
- The recurrence rule remains intact.
- The original occurrence does not appear simultaneously as pending on the previous date.
- If the next regular one arrives first, only it is pending.
- The postponement is persisted after closing or restarting the application.

### SCR-007 — Edit reminder

**Goal:** allow changing the content and the configuration without losing control of the existing occurrences. Screen title: `edit_title`.

**Editable fields:**
- Link.
- Name.
- Type.
- Notes.
- Artist, when applicable.
- Effective date.
- Time.
- Recurrence.

**Handling changes:**

When editing a recurring reminder, the application must make it clear that changing the rule affects the next occurrences. The MVP does not store past occurrences; it stores only the date of the last completion.

If there is a currently postponed occurrence, the interface must avoid changing its date without the user understanding the effect. When the recurrence changes, show `edit_rule_notice`; when editing a postponed occurrence, show `edit_postponed_notice`.

If the edited link is equivalent to another saved link, show the same non-blocking duplicate warning as on creation and allow saving. The Link field keeps the 64 KiB cap and shows `invalid_url` above it.

**Confirmation:**

Primary button: "Save changes".

After saving, return to the updated detail.

**Acceptance criteria:**
- It is possible to change the link, the date, the time and the recurrence; also the name, the type and the notes.
- The changes persist after leaving the screen.
- Recurrence changes are reflected in future occurrences consistently.
- Editing to an equivalent URL shows the duplicate warning and still allows saving.
- A link above 64 KiB shows `invalid_url` and is not saved.

### SCR-008 — Delete reminder

**Goal:** prevent accidental data deletion.

When selecting "Delete", present a confirmation.

**Suggested text:**

Title: "Delete reminder?"

Description: "This reminder and the effective occurrence will be removed. This action cannot be undone."

The confirmation also shows the name of the reminder.

Actions:
- "Keep reminder" (`delete_keep`): the filled button, with first focus.
- "Delete": an outlined button, never the filled one.

The MVP does not store occurrence history. Deleting a reminder removes the item and the effective occurrence.

The application must not delete exported files nor data saved outside the application.

### SCR-009 — Search and filters

**Goal:** quickly locate any active reminder, even if it is scheduled for a distant date.

**Elements:**
- Search field.
- List of reminders.
- Filters by state.
- Sorting by date.
- Access to the detail.

**Search:**
- Title.
- Artist.
- Link.
- Tags, if they are implemented.

**Proposed filters:**
- All.
- Active.
- Overdue.
- Completed (P1).

Search must work locally and without an Internet connection.

**State with no results:**

"We couldn't find any reminders matching your search."

Action: "Clear search".

### SCR-010 — Notifications

**Goal:** alert the user when an occurrence is scheduled.

The notification must contain:
- Title or, if there is none, the truncated URL.
- Relevant time information.
- Action to open the content or the reminder.
- Access to quick actions, if they are supported reliably.

**Possible actions:**
- "Open".
- "Postpone", P1, if the implementation supports a safe direct action.
- "Complete", P1, if the tests confirm that it does not create ambiguities.

**Behaviour:**
- Delivery is approximate; the notification may arrive after the effective time and does not promise the minute. If the device is off or delivery is delayed, the MVP does not send a catch-up notification; the occurrence appears as overdue the next time the application opens. A single summary catch-up is P1.
- A failed schedule does not produce a notification; the detail shows `schedule_error` and the retry action (SCR-005).
- When the user creates the first reminder, the application shows the rationale and then requests `POST_NOTIFICATIONS`. The channel is `reminders`, at default importance and private on the lock screen. The rationale screen uses `notification_rationale_title`, `notification_rationale`, `continue` and `not_now`; Settings shows `notification_status_on`, `notification_status_off` or `notification_status_unset`, plus `notification_lock_note` next to `notification_public`.
- On the lock screen, the public version shows `notification_public` without the title.
- Tapping the notification opens the reminder detail.
- A notification referring to an occurrence that has already been completed or deleted must not execute an obsolete action.
- Notifications must respect the user's preferences and Android permissions.
- If the permission is disabled, the application must explain how to enable it in the system settings.
- Scheduling must be rebuilt when necessary, including after a device restart and time or time zone changes, within the limits and rules of the Android platform.

**State without permission:**

"Notifications are turned off. You can turn them on in your device settings to receive your reminders."

Action: "Open settings".

The interface must not claim that a reminder was delivered just because it was scheduled.

### SCR-011 — Settings

**Goal:** gather preferences and administrative operations in a single place.

Theme values use `theme_system`, `theme_light` and `theme_dark`; date format values use `date_format_system` and `date_format_dmy`.

**Proposed sections:**

**Notifications**
- Check the status of Android permissions and open the system settings when needed. Show `notification_status_on`, `notification_status_off` or `notification_status_unset`.
- Set the default reminder time, if applicable.

**Data and backup**
- Export data.
- Import data.
- Information about data location and privacy. The last export shows `last_backup`; with no backup, show `backup_empty`. The local data text uses `data_local`.

**Integrations**
- Status of the Spotify integration, when it exists.
- Status of the Google Drive integration, when it exists.
- An optional integration that is not connected shows `integration_off`.

**Application**
- Version.
- Information about the product and about local data.

The Spotify and Google Drive integrations must be presented as optional features, not as requirements for basic operation.

**In the current build:** the notification status with `open_settings`, then `data_local`, `last_backup`/`backup_empty`, export, import, the version and About. The status is `notification_status_unset` while notifications are off and the system prompt was never shown; before Android 13 there is no prompt, so off is `notification_status_off`. The default reminder time, the theme and the date format are not there yet; there is no integration to show.

### SCR-012 — Export data

**Goal:** let the user create a backup that can be stored in a service of their choice.

**Flow:**
1. Select "Export data".
2. The application prepares the file.
3. Android presents the appropriate save or share interface.
4. The user chooses the destination.
5. The application confirms `export_success` only when the file has been written; if the result is not known, it does not claim success.
6. If a failed direct write cannot delete the partial destination file, it shows `export_partial_warning`.

The empty state uses `export_no_data`; while preparing, show `export_preparing`; the local-only note uses `export_local_only`; success uses `export_success`.

**Proposed format for the MVP:** versioned JSON, with UTF-8 encoding. The suggested file name is `riffs-YYYY-MM-DD-HHmm.json`, using the device's local time, and the export declares `application/json`.

The file must include the items, the recurrence rules, the next effective date, the postponed flag, the date of the last completion and the relevant settings that can be exported safely.

**Informational text:**

"The exported file contains your data and is not encrypted. Store it in a safe place."

The interface must distinguish local export from cloud synchronisation. Exporting a file does not mean the data is automatically synchronised.

### SCR-013 — Import data

**Goal:** recover data from a previous backup.

**Flow:**
1. Select "Import data".
2. Choose a file through the Android picker, which accepts `application/json` and `text/plain`; the content is validated regardless of the declared MIME type.
3. The application validates the format and the version.
4. It presents a summary of the content that will be replaced.
5. The user confirms.
6. The application imports the data and presents the result.

**The import does not replace existing data without confirmation.**

The first import (P1) has a single policy: **replace**. The user sees a summary of what will be replaced, including the preferences, confirms, and the operation is atomic. There is no merge option in this version.

If the file is invalid or incompatible, the application preserves the current database and explains the problem.

### SCR-014 — First launch

**Goal:** explain the usefulness of the application without creating an initial barrier.

**Proposed screens:**

1. **Welcome:** explain that the application lets you save music and receive reminders to revisit it.
2. **Primary action:** "Save the first song".
3. **Notifications:** explain their purpose before asking for the permission, when the first reminder is created.

Do not require an account, a Spotify connection or a backup configuration to start.

The user must be able to create the first reminder without completing a mandatory tutorial.

The welcome is what the reminders list shows while there is no data: after installing, after the local data is deleted (SCR-015) and after the last reminder is deleted. Nothing is stored to tell these apart. It shows `welcome_title`, `empty_title`, `empty_body` (the same text as `welcome_body`) and `save_first`, with the bottom navigation, so Settings and import are within reach.

### SCR-015 — Data recovery

**Goal:** let the user recover when the local database cannot be opened, without silently losing data.

**Flow:**
1. Startup fails to open or migrate the database, or a query reports `SQLITE_CORRUPT`/`SQLITE_NOTADB`.
2. While opening, show `opening_data`. If the failure is temporary (FR-BKP-007), the screen shows `db_recover_title` and `db_unavailable_body` with only "Retry", and the flow ends there; returning to the application also tries again. Otherwise the recovery screen explains that the local data file is damaged.
3. "Retry" reopens the same file.
4. "Delete local data" asks for a second, explicit confirmation; it removes the database and the preferences.
5. After deletion, the application returns to first launch and the user can import an exported backup (P1).
6. A pending destructive migration is detected before the file is opened: show `db_migrate_title` and `db_migrate_body`. "Export backup" (`db_migrate_export`) opens the system picker and exports the JSON backup from the old schema; when it succeeds, "Update data" (`db_migrate_confirm`) asks for a second confirmation before the migration runs. "Keep data" (`db_delete_keep`) closes the confirmation and keeps the old schema.

**Behaviour:**
- The corrupt file is kept until the user confirms deletion.
- A destructive migration runs only after a successful backup export and an explicit confirmation. A failed or cancelled export keeps the old schema and shows `export_error` or `export_cancelled`; the backup is restored with the JSON import.
- A temporary failure never says the file is damaged and never offers deletion. If the failure turns temporary while the confirmation is open, confirming removes nothing.
- Cancelling the confirmation returns to the recovery screen.
- The application never shows an empty list or claims success while the database is unreadable. An ordinary query error is shown as an operation error, not as corruption.
- Restoring a backup is the P1 recovery path; in-place repair is out of scope.

**Acceptance criteria:**
- Retry does not delete anything.
- A temporary open failure shows retry only.
- Delete requires explicit confirmation and says the action cannot be undone.
- Cancelling leaves the file and the screen.
- No success message appears after a failed open or delete.
- The update runs only after the backup export succeeds and the user confirms.
- Keeping the old schema cancels the confirmation and runs no migration.

### SCR-016 — Calendar: month and day (P1)

**Goal:** show how many reminders land on each day of a month and what returns in the next months, without turning the application into a calendar application.

**Interface elements:**

1. Header with the month and the year.
2. Previous and next month controls, and "Today" when the month on screen is not the current one.
3. Overdue section above the grid, with the same occurrences as the Reminders screen.
4. Month grid, weeks starting on Monday, one cell per day.
5. Each cell shows the day number and the number of active reminders; the cell background follows the density level.
6. A hollow mark on the days with a projected occurrence.
7. A line under the month title summarising daily recurrences, when they exist.
8. A conditional line under the grid explaining the hollow mark, when the month has projections.
9. The selected day's list below the grid.
10. The add action in the header.

**Behaviour:**

- Only active reminders are counted, by effective date. Completed items do not appear.
- The effective occurrence is the only actionable date. A weekly recurrence also shows its future regular dates as projected occurrences: derived from the rule, never stored, scheduled or notified.
- A projected occurrence is not counted and is never actionable; opening a day lists only its effective occurrences.
- A daily recurrence is summarised as "Every day · N" under the month title and is not projected on every day.
- The previous control stops at the current month; past months are not navigable. The horizon is the current month and the next eleven.
- The month with no active reminders shows the grid with empty cells and the day panel's empty state.
- Selecting a day lists that day's active reminders; opening one opens the detail.
- An empty future day offers "Save a reminder for this day", which opens the creation form with the date filled in and the same validation as creation. A past day offers no creation.
- The grid never presents a projected date as scheduled or notified.

**Empty state:**

Day with no reminders: "No reminders on this day." and, on a future day, the creation action.

**Accessibility:**

- Each day is a button whose accessible name is the weekday, the date, "today" when it is today, the number of reminders and, when they exist, the number of projected occurrences.
- The month title is announced once; the grid is a group labelled by the month.
- The number is written in the cell, so the density never depends on colour alone.

**Acceptance criteria:**

- The count matches the active reminders by effective date.
- A postponed occurrence appears on its new date and not on the regular one.
- Weekly projections follow the rule, are visually distinct and are not counted.
- "Today" returns to the current month and selects today.
- The previous control stops at the current month.
- TalkBack reads the full sentence for each day.
- Creating from a day opens the form with that date and the same validation as creation.
- No projected date is presented as scheduled or notified.

### SCR-017 — About

**Goal:** state what the application does, what it does not do and where the data stays, without adding a configuration step.

**Elements:**

1. Title "About Riffs".
2. The application version, read from the installed application.
3. Three short paragraphs: what Riffs stores, that it works offline and without an account, and that it does not play music or act as a social network.

**Behaviour:**

- The screen is reached from Settings, in the Application section.
- It has no action besides the back navigation; it asks for no permission and opens no external link.

**Acceptance criteria:**

- The version matches the installed application.
- The text matches `ui-copy.md` and does not promise playback, synchronisation or an account.
- The screen works without an Internet connection.

---

## 6. Priority user flows

### Flow A — Save from Spotify

1. The user opens an album in Spotify.
2. Selects "Share".
3. Chooses Riffs.
4. Confirms the link and the name.
5. Sets the date and the recurrence, if desired.
6. Saves.
7. The reminder appears in the chronological list.

**Expected result:** save an album without having to enter the URL manually.

### Flow B — Receive and postpone a reminder

1. Android presents the notification.
2. The user opens the reminder.
3. Selects "Postpone".
4. Chooses "Tomorrow".
5. Confirms.
6. The occurrence moves to tomorrow.
7. The recurrence rule remains unchanged.

**Expected result:** the user controls the current occurrence without having to reconfigure the reminder.

### Flow C — Complete a recurring reminder

1. The user opens the occurrence.
2. Selects "Complete".
3. The application records the completion.
4. The next regular occurrence is calculated automatically; completing does not create a second occurrence.
5. The list presents the next scheduled date.

**Expected result:** there is no need to recreate the reminder nor to activate the next repetition manually.

### Flow D — Make a backup

1. The user opens the settings.
2. Selects "Export data".
3. Chooses where to save the file.
4. Confirms the operation.
5. The file becomes available at the selected destination.

**Expected result:** the data can be stored outside the application without depending on a specific cloud integration.

---

## 7. Visual system and UI components

The visual identity is defined in the design file. The purpose of this section is to guarantee a consistent base across screens.

### 7.1. Visual direction

The application must convey:
- Stage colour and quiet motion: the purple is loud, the layout and the transitions are quiet, without textures, gradients or decorative animations.
- Clarity and focus on the content.
- A direct visual relationship with music, through the riff mark and the primary colour.
- Confidence in the handling of dates and personal data.

A clean interface is recommended, with few competing elements and album covers used as secondary visual elements.

### 7.2. Components

The list of components, the `CMP-*` identifiers and the variants live in [`design-brief.md`](./design-brief.md), section 4. UX does not keep an inventory of its own.

### 7.3. Design tokens

The colour, typography, spacing, radius, elevation and motion tokens live in [`design-brief.md`](./design-brief.md), section 3. The application uses the light, dark or system theme, according to `theme` in [`configuration.md`](./configuration.md).

### 7.4. Screen adaptation

The interface must work on small and large Android screens, without depending on fixed dimensions.

Forms must be usable with the keyboard open: the action bar rises above the keyboard. The list must allow vertical scrolling. Important elements must not be hidden behind the system navigation or areas reserved for the device.

---

## 8. Accessibility and usability

The application must follow Android's accessibility recommendations.

Requirements:
- Contrast of at least 4.5:1 between text and background.
- Resizable text.
- Comfortable touch areas.
- Accessible labels for icons without text.
- TalkBack compatibility.
- States that do not depend exclusively on colour.
- Errors described in clear language.
- Logical focus order.
- Support for long album and artist names.
- Decorative covers without redundant descriptions, when the title already provides the necessary information.

Avoid mandatory gestures. Swiping a card is allowed only as a shortcut for complete and postpone; every main action must be available through identifiable controls, and TalkBack exposes the card shortcuts as custom actions.

---

## 9. Global application states

The experience must cover the following states:

**Loading:** any operation lasting more than 100 ms shows a loading state.

**No data:** first use, with no reminders saved.

**No results:** search or filters with no matches.

**Validation error:** invalid link, date or file.

**Operation error:** failure to save, import or export. Specific errors use `list_error`, `save_error`, `edit_error` and `delete_error`, with `retry`.

**Missing permission:** notifications turned off or not authorised.

**No Internet connection:** the list, the reminders and the local data remain available. Features that depend on external services must indicate the limitation without blocking the remaining operations. There is no global offline banner; the limitation appears in the action that fails.

**External data unavailable:** if Spotify or another service does not return metadata, the user can continue with the link and a manual name.

**Obsolete notification:** if an occurrence has been completed, changed or deleted, the action received through the notification must be validated before being executed.

All errors must preserve the data already entered whenever technically possible.

### 9.1. State matrix

`—` means that the screen does not have that state: for example, a form does not have an empty list, and a successful delete returns to the list. Screens marked P1 are listed for review and are not part of the MVP. Background recovery uses the `schedule_error` state from SCR-010 and the recovery tests in [`testing.md`](./testing.md).

| Screen | Empty | Loading | Error | Partial | Success |
|---|---|---|---|---|---|
| SCR-001 Reminders | Empty list | Opening with many items | Storage failure | Completed at the end | Updated list |
| SCR-002 Create | Empty form | Save > 100 ms | `invalid_url`, `past_date`, storage | Duplicate warning, domain confirmation, navigation warning | `save_success` |
| SCR-003 Share | No URL | Receiving the intent | Invalid link, `share_too_large` | Text without URL | Filled-in form |
| SCR-004 Recurrence | Do not repeat | — | — | — | Updated summary |
| SCR-005 Detail | — | Opening | `open_content_error`, `open_content_offline`, `complete_error` | — | Updated detail |
| SCR-006 Postpone | — | — | `past_date` | — | `postpone_success` |
| SCR-007 Edit | — | Save > 100 ms | `invalid_url`, storage | Duplicate warning | `updated_success` |
| SCR-008 Delete | — | — | Storage failure | — | Item removed |
| SCR-010 Notifications | — | — | `schedule_error`; permission denied | Obsolete notification | Notification issued |
| SCR-011 Settings | — | — | Invalid settings | — | Preference saved |
| SCR-012 Export | No data | Preparing | `export_too_large`, `export_error` | `export_partial_warning` | `export_success` |
| SCR-014 First launch | No data | — | Permission denied | — | First reminder created |
| SCR-015 Recovery | — | Opening | Database corrupt; temporary open failure | — | Opened after retry or first launch after delete |
| SCR-016 Calendar | No active reminders | Opening | Storage failure | Projections | Updated day list |

---

## 10. Cross-cutting interaction rules

### 10.1. Feedback after actions

Successful actions must produce a discreet confirmation. It is not necessary to open a dialogue for every operation.

Examples:
- "Reminder saved."
- "Reminder postponed."
- "Reminder updated."
- "Data exported."

### 10.2. Confirmations

Ask for confirmation for potentially destructive operations, such as deleting a reminder or replacing data during an import.

Do not ask for confirmation repeatedly for reversible, low-risk actions.

### 10.3. Persistence

Any confirmed change must be stored locally before the interface reports success.

The application must recover the reminders and the occurrences after being closed or the device being restarted.

### 10.4. Dates and times

Dates must be presented in a natural format localised for Portuguese (Portugal).

Examples:
- "Today, at 18:00".
- "Tomorrow, at 09:00".
- "15 nov. 2026".

The application must distinguish:
- Effective date of the next occurrence.
- Date of the last completion, when it exists, labelled `last_completed`.
- Indication that the effective date was postponed.

Do not present ambiguous dates nor assume that an occurrence is completed just because its date has passed.

The time shown is the local time. Notification delivery is approximate: the interface says "around 9am" and does not promise the minute.

Only the effective occurrence is presented as scheduled. A projected occurrence in the calendar is a forecast derived from the rule and is never presented as scheduled or notified.

### 10.5. Back button behaviour

The Android back button must:
- First close an open dialogue or menu.
- Return to the previous screen.
- Warn about unsaved changes when there is a real risk of data loss. The warning uses `discard_title`, `discard_body`, `discard_keep` and `discard_confirm`.

---

## 11. Cross-occurrence consistency rules

This is one of the most important points of the experience. The table describes the presentation; the behaviour is in the PRD, section 7.

| Action | Effective occurrence | Recurrence rule |
|---|---|---|
| Create recurring reminder | Pending, on the first calculated date | Created |
| Complete occurrence | Disappears; in a recurring one, the next regular is already determined. In a one-off one, the item becomes completed. | Kept |
| Postpone occurrence | Effective date moved; it remains the only one | Kept |
| The next regular one arrives before the postponed one | Replaces the postponed one; a single occurrence remains | Kept |
| Edit recurrence | Recalculated for the future | Changed explicitly |
| Show a projected occurrence | Not stored; the effective occurrence remains the only one | Kept |
| Delete reminder | Removed | Removed |
| Open an old notification | State validated before the action | Kept |

The system avoids duplicate occurrences when the device restarts, when a notification is rescheduled or when the user completes a reminder at two different points in the interface.

The scheduling visible in the interface corresponds to the persisted state. There are never two effective occurrences at the same time.

A projected occurrence is never an effective occurrence: it exists only while the calendar renders the month.

---

## 12. Content model for the interface

The interface must separate the essential data from the optional data.

**Mandatory in the MVP**
- Reminder identifier.
- URL.
- Effective date.
- State.
- Information needed to calculate the recurrence, when applicable.

**Optional**
- Title.
- Artist.
- Cover.
- Source service.
- Date the item was saved.
- Tags.
- Personal notes.

If there is no title, the interface shows the truncated URL, accompanied by the link. The user can give the reminder a name of their own, which is optional.

The title, the cover and the artist must never be requirements for scheduling to work.

---

## 13. Figma prototyping plan

Prototyping must start with the most frequent flows, before investing in animations or decorative details.

### Phase 1 — Structure

Create wireframes of:
- Reminders.
- Create reminder.
- Configure recurrence.
- Detail.
- Postpone.
- Calendar.
- Settings.

### Phase 2 — Components

Create the reusable components and their states:
- Cards.
- Buttons.
- Fields.
- Pickers.
- Dialogues.
- Feedback messages.

### Phase 3 — Interactive prototype

Connect the screens to simulate:
1. Creating a reminder manually.
2. Sharing a link.
3. Postponing an occurrence.
4. Completing a recurring occurrence.
5. Editing the recurrence.
6. Exporting data.
7. Opening the calendar and checking a day.

### Phase 4 — User testing

Ask a few people to perform the tasks without step-by-step instructions.

Observe:
- Whether they understand the difference between postponing and changing the recurrence.
- Whether they find today's reminders in ≤ 2 s.
- Whether they can save a link without help.
- Whether they understand what happens when completing an occurrence.
- Whether they identify the backup option.
- Whether they understand that a projected date is a forecast, not a scheduled notification.
- Whether they find the day with the most reminders.

Record observed difficulties before changing the design.

---

## 14. UX acceptance criteria

These are recorded review checks, not automated acceptance lines; the testable lines live in the PRD and [`testing.md`](./testing.md).

The experience may move to implementation when the following criteria are met:

- [ ] The user can understand the purpose of the application on first launch.
- [ ] Can create a reminder without needing to fill in music metadata.
- [ ] Can save a link received through Android share.
- [ ] The main list is chronological and distinguishes overdue reminders.
- [ ] Can find and edit an existing reminder.
- [ ] Can postpone an occurrence without changing the recurrence and sees a single effective date.
- [ ] Can complete an occurrence and understand when it will return, or that the item has ended.
- [ ] The next occurrence of a recurring reminder is calculated automatically.
- [ ] The interface communicates that the notification is approximate and does not promise the minute.
- [ ] Destructive actions are confirmed.
- [ ] Empty states, errors and missing permissions have useful messages.
- [ ] The application remains usable without Internet for local operations.
- [ ] Export is accessible from the settings; import enters P1.
- [ ] The interface is usable with enlarged text and a screen reader.
- [ ] Can see the month's density and open the reminders of a day.
- [ ] Understands that projected dates are forecasts, not scheduled notifications.
- [ ] Can create a reminder from an empty future day with the date filled in.
- [ ] The next reminder to come back is the only filled card, and overdue reminders do not compete with it.
- [ ] Can complete or postpone a reminder from the detail without scrolling.
- [ ] The prototypes contain no visual interactions without defined behaviour.

---

## 15. Out of scope for the first UX version

To keep the MVP simple, the following are out of the initial scope, unless decided otherwise later:
- Monthly recurrence and custom interval (P1).
- Recurrence after completion (P2).
- Occurrence history (P2).
- Import with merge (P2).
- Search, filters and archive (P1).
- Music playback inside the application.
- Music recommendation system.
- Social features.
- Sharing reminders between users.
- Advanced listening statistics.
- Mandatory Spotify integration.
- Mandatory Google Drive synchronisation.
- Extensive visual customisation of each reminder.

These features may be introduced after validating the core experience.

---

## 16. Closed product decisions

The product decisions live in section 18 of the [PRD](./prd.md) and in `CONTEXT.md`. The ones that most affect the experience:

1. The next occurrence is calculated automatically and there is at most one effective occurrence.
2. Postponing moves only the effective occurrence; the rule does not change and two pending dates are not left behind.
3. The main experience is a chronological list of reminders.
4. The reminder date is mandatory in the MVP; no item is created without a date.
5. An occurrence that passes without action remains **Overdue** until it is completed, postponed or replaced by the next regular one.
6. A completed one-off reminder becomes **Completed**; it does not automatically move to the archive in the MVP.
7. There is no end date for recurring rules in the MVP.
8. The P1 import only replaces; merging is left for P2/P3.
9. Notification delivery is approximate and the interface does not promise the minute.
10. The calendar is P1; it counts only effective occurrences and shows weekly regular dates as projections.
11. A projected occurrence is derived, never stored, scheduled or notified.
12. The calendar covers the current month and the next eleven months; past months are not navigable.

These decisions do not become open questions again. A change requires a new ADR or an explicit revision of the PRD.

---

## 17. Expected outcome

Riffs must feel like a simple and reliable tool for finding music again over time. The user saves a content, chooses when to return to it and lets the application handle the following occurrences.

The main experience must remain centred on the chronological list. Recurrence must be automatic and predictable; postponement, temporary; and data management, transparent.

The wireframes for **Reminders, Create reminder, Detail and Postpone** follow the screens and flows of this specification; the visual design uses [`design-brief.md`](./design-brief.md).
