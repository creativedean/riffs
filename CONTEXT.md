# Riffs

> [Português](CONTEXT.pt.md)


Android local-first application that stores music links and brings each one back to the user on the chosen date.

The glossary is the only source of the domain's words. Code terms are in English and appear next to the domain term; code always uses the English identifier. Code, documents, interface texts and commits use these terms exactly. A new term enters here before any other file. This file is not a specification: scope and requirements live in the PRD.

## Language

### Stored content

**Item** (`Item`):
Record stored in the application: a song, album, playlist or other content, with a link, title and notes. An item has at most one reminder.
_Avoid_: favourite, entry, song (when talking about the record)

**Content** (`Content`):
The external resource an item points to: song, album, playlist or other. The item stores the link and the user's data; the content lives in the source service.
_Avoid_: file, song (when talking about the item)

**Active item** (`ActiveItem`):
Item with a reminder that still takes part in the normal reminder cycle.
_Avoid_: pending (for the item)

**Completed item** (`CompletedItem`):
Item whose one-off reminder was completed and which has no future occurrences.

**Item without reminder** (`ItemWithoutReminder`):
Item stored without an associated reminder. A future version may allow it; the MVP does not offer a creation path in that state.
_Avoid_: inbox

**Suspended item** (`SuspendedItem`):
Item that exists but does not generate notifications temporarily. P1, outside the MVP.
_Avoid_: paused

**Archived item** (`ArchivedItem`):
Item kept but outside active reminders. P1, outside the MVP.
_Avoid_: deleted

**Metadata** (`Metadata`):
Descriptive information about a content: title, artist, album, year, cover. Future integration.

### Time

**Reminder** (`Reminder`):
Scheduling that determines when an item returns to the user's attention. Each item has at most one reminder. The main screen is called "Reminders".
_Avoid_: alarm, task

**Recurrence** (`RecurrenceRule`):
Rule that determines when a reminder repeats: daily, weekly, monthly or custom interval. The rule's time is the local time of whoever defined it: "at 9" remains at 9 after a time-zone or daylight-saving change. In the MVP there are only daily and weekly; monthly and custom interval are P1.
_Avoid_: repetition. Code: `RecurrenceRule`; module: `recurrence`.

**Advance policy** (`AdvancePolicy`):
Per-item choice of how the recurrence decides the date of the next occurrence: **Fixed calendar** or **After completion**. In the MVP only **Fixed calendar** exists; **After completion** is P2.

**Fixed calendar** (`fixed`):
Default advance policy. The series follows the rule and the next occurrence exists whether the current one is completed or not. If an occurrence comes due without action and the next regular occurrence arrives, the previous one is replaced and stops being pending.

**After completion** (`afterCompletion`):
Advance policy in which the next occurrence counts from the moment the current one is completed. While the current occurrence is not completed, the series does not advance. P2, outside the MVP.

**Occurrence** (`Occurrence`):
Each concrete time a reminder fires. In the MVP it is not stored as a record: only the effective next occurrence exists. The state presented is derived from the effective date and the user's action.
_Avoid_: event, firing

**Projected occurrence** (`projectedOccurrence`):
A future date derived from the recurrence rule and shown in the calendar. It is not stored, not scheduled and not notified: the scheduler only knows the next occurrence. A postponed occurrence takes the place of the projected regular date for that cycle.
_Avoid_: scheduled occurrence, future occurrence

**Pending** (`pending`):
State derived from an occurrence whose effective date has not yet passed.

**Overdue** (`overdue`):
State derived from an occurrence whose effective date has already passed without having been completed or replaced by the next regular occurrence. A one-off reminder remains overdue until it is completed, postponed or deleted.

**Postponed** (`postponed`):
State derived from a pending occurrence whose effective date was moved later. The recurrence rule does not change.
_Avoid_: snooze, reschedule

**Completed** (`occurrenceCompleted`):
State of an occurrence that the user marked as lived, or of a one-off item that no longer has future occurrences. In a recurring one, the next regular occurrence remains active.

**Complete** (`complete`):
Mark the current occurrence as lived. In **Fixed calendar**, the series follows the rule and the next regular occurrence is already determined. In a one-off reminder, the item becomes completed. The MVP does not store history.
_Avoid_: finish, close

**Postpone** (`postpone`):
Move the effective occurrence later. It affects only that occurrence, not the recurrence rule. There is at most one effective occurrence: the postponed occurrence and the next regular occurrence never coexist; whichever comes first replaces the other.
_Avoid_: snooze, reschedule

**Ignore** (`ignore`):
Skip an occurrence without completing it and without deleting the item. P2, outside the MVP: without history, ignoring does not produce a persistent state distinct from letting the occurrence become overdue.

**Missed** (`missed`):
Occurrence replaced by a more recent one without user action. It is only recorded when history exists (P2); in the MVP the replacement leaves no trace.
_Avoid_: ignored

**Next occurrence** (`nextOccurrence`):
The single effective date and time of the following occurrence. It is created automatically and replaced when the rule advances.

### Data and input

**Android share** (`AndroidShare`):
System mechanism by which another application (for example Spotify) sends a link to Riffs.

**Backup** (`Backup`):
Export of the data to a JSON file that allows recovering it.
_Avoid_: synchronisation (Riffs does not synchronise in the MVP)

**Import** (`import`):
Restore data from a **Backup**. In the first import (P1) only **replace** everything exists, after validating the file; **merge** is left for P2/P3, when there is a second device that justifies it.
_Avoid_: synchronisation

### Delivery

**Notification** (`Notification`):
The way an occurrence reaches the user. Delivery is approximate: the application asks Android to present it around the effective time and does not guarantee the minute.
_Avoid_: alarm

**MVP**:
First version: the PRD's P0 features, with **Complete** and **Postpone** included. Outside the MVP: monthly and custom recurrence, **After completion**, import, search and filters, archive, suspension, history, tags, Spotify, Google Drive and synchronisation.
_Avoid_: first phase, initial version

## Relationships

An **Item** has at most one **Reminder**. A **Reminder** has an optional **Recurrence** and a single **Next occurrence**. Each **Recurrence** has an **Advance policy**; in the MVP, **Fixed calendar**. **Completing** an occurrence does not create a second occurrence: the next one is already determined by the rule. **Postponing** shifts the effective occurrence, not the rule. A **Projected occurrence** exists only for display; it never becomes the effective occurrence. A **Backup** contains all **Items**, **Reminders** and **Recurrences**.

## Flagged ambiguities

- **Recurrence** is the concept; `RecurrenceRule` is its stored representation; `recurrence` is the module.
- **`nextOccurrence`** is the domain concept; `effectiveLocal` is its persisted local value; `nextEvent` is the scheduler query that returns the earliest future event.
- In the interface, «lembrete» labels the card; the domain term remains the schedule.
- **`title`** is the stored field; the interface labels it «Nome».
- "Reminder" designates the scheduling, not the notification. The notification is the way an **Occurrence** reaches the user.
- "Item" is the stored content and "Reminder" its scheduling. The "Reminders" screen lists items by the date of the next occurrence.
- "Complete" is not "Ignore": completing assumes the content was revisited; ignoring does not. In the MVP only completing exists.
- "Overdue" is not "Missed": overdue is an occurrence still pending; missed is a replaced occurrence, and is only recorded when history exists.
- "Postponed" is not a change to the recurrence: it is a change to the effective occurrence.
- "Postponed" (`postponed`) is the state; `isPostponed` is the boolean column that represents it. The state's identifier is not the column's name.
- "Notified" is not a domain state: it is a delivery event, not observable with guarantee.
- A **Projected occurrence** is not an **Occurrence** for the scheduler: it is derived for display, never stored, and never receives a notification.
- "Completed" describes an occurrence; "Completed item" describes the one-off item that no longer has occurrences. The adjective is not used on its own. `occurrenceCompleted` is the occurrence state; `completed` is the value of `Item.status`.
