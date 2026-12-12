# OCD — Concept of Operations Description

> [Português](pt/ocd.md)

## Android Application for Musical Revisiting

**Project name:** Riffs
**Document type:** Concept of Operations Description (OCD)
**Source of requirements:** [PRD](./prd.md) — requirements and closed decisions
**Terms:** [`CONTEXT.md`](../CONTEXT.md)
**Platform:** Android
**Target audience:** individual user

---

# 1. Introduction

## 1.1. Purpose of the document

This document describes the concept of operations of an Android application intended to store references to songs, albums and other musical content, allowing the user to define when and how often that content should return to their attention.

The document establishes the product vision, its goals, the operating environment, the expected capabilities, the main operational flows, the constraints and the planned evolution.

It is intended as a basis for:

- Defining and validating the project scope.
- Designing the user flows and interfaces in Figma.
- Identifying the functional and non-functional requirements.
- Selecting the architecture and the implementation technologies.
- Planning development in phases.
- Defining acceptance and test criteria.
- Avoiding premature decisions that would hinder the evolution of the application.

This document describes **how the system is used in operation**: modes, scenarios, external interfaces, risks and support environment. It does not repeat requirements, business rules, states, screens or architecture: those subjects live in the [PRD](./prd.md), [`CONTEXT.md`](../CONTEXT.md), [UX Specification](./ux-specification.md) and [`ARCHITECTURE.md`](./ARCHITECTURE.md).

## 1.2. Project context

Music consumption frequently happens through digital platforms, such as Spotify, where the user finds songs and albums they would like to listen to again in the future.

However, saving content does not guarantee that it will be rediscovered. Links can end up scattered across conversations, notes, lists or separate applications, with no consistent way of determining when they should be revisited.

The application aims to solve this problem through a personal musical memory system based on links and time-based reminders.

The user can save content at the moment they discover it and rely on the application to remind them of it on a later date, according to their preferences.

## 1.3. Core concept

The system is based on three fundamental operations:

1. **Capture:** save a link quickly, including through the Android share sheet.
2. **Schedule:** define a return date and, optionally, a recurrence rule.
3. **Revisit:** receive a notification that allows returning to the original content.

These three operations constitute the main operational cycle of the application.

## 1.4. Terminology

The domain terms live in [`CONTEXT.md`](../CONTEXT.md). The OCD uses those terms exactly and does not keep definitions of its own.

---

# 2. System scope

## 2.1. Included capabilities

The first version (MVP) allows:

- Saving links manually.
- Receiving links through the Android share mechanism.
- Validating links and warning when the URL already exists.
- Setting a date and time for the reminder.
- Configuring daily or weekly recurrence in **Fixed calendar**.
- Viewing all items and their schedules.
- Editing and deleting records.
- Completing and postponing occurrences.
- Receiving approximate local notifications.
- Exporting data to a backup file.
- Recovering schedules after a restart or system change.

The following are outside the MVP and enter later phases:

- Title, content type and notes (P1).
- Search, filters and archive (P1).
- Backup import, replace only (P1).
- Monthly recurrence and custom interval (P1).
- Recurrence after completion (P2).
- Occurrence history and tags (P2).
- Import with merge (P2).

## 2.2. Future capabilities

The following capabilities are planned for later phases:

- Integration with the Spotify Web API.
- Automatic retrieval of musical metadata.
- Visual presentation of covers and content information.
- Searchable music gallery.
- Integration with the Google Drive API.
- Automatic backup in the cloud.
- Synchronisation between devices.
- Revisiting statistics and advanced history.
- Import of several references at once.
- Advanced recurrence rules.

## 2.3. Outside the initial scope

In the first version, the application does not intend to:

- Replace Spotify or any other streaming service.
- Host or distribute audio files.
- Play music directly.
- Build a musical social network.
- Provide public accounts or social profiles.
- Require a remote account for basic operations.
- Depend on its own server to schedule reminders.
- Guarantee that an external service keeps the stored links permanently accessible.

Playback of content must happen in the originating application or service, through the stored link.

---

# 3. Current situation and problem to solve

## 3.1. Current situation

The user discovers musical content through different applications and wants to preserve it for future use.

Generic notes, favourites and task solutions can store links, but they are not necessarily organised around the periodic revisiting of musical content.

The main problem is not storing information, but creating a consistent, low-friction return mechanism.

## 3.2. Identified problems

- Stored links can be forgotten.
- Content ends up scattered across several services.
- Revisiting depends on the user's memory.
- Generic solutions require unnecessary steps for a simple record.
- Custom recurrence does not always match the intended behaviour.
- The user can lose their records when changing device or reinstalling an application.

## 3.3. Operational need

The system must allow saving content at the moment of discovery, without forcing the user to organise all its details immediately.

It must then manage the data and the reminders autonomously, notifying the user when appropriate.

The application must keep this capability even when there is no Internet connection, except for any functions that depend on external services.

---

# 4. Goals and expected outcomes

## 4.1. Main goal

Create a personal tool that allows musical content to be recovered over time through configurable reminders and a simple usage flow.

## 4.2. Specific goals

**O1 — Fast capture**

Reduce the effort required to save a link found in another application.

**O2 — Temporal control**

Allow defining when a piece of content should be presented again, including repetition rules.

**O3 — Operational reliability**

Keep the stored records and manage the schedules correctly, including after restarting the device or changing a reminder.

**O4 — Organisation**

Allow viewing, searching, editing, completing, archiving and deleting records.

**O5 — Portability**

Allow exporting and recovering data through a format independent of the application's internal storage.

**O6 — Privacy**

Keep personal data local by default, without requiring the creation of an account.

**O7 — Evolution**

Prepare the system for future integrations without making those integrations mandatory for its essential operation.

## 4.3. Success indicators

The project will be considered successful when:

- A link can be saved through sharing in at most three taps from the share sheet.
- An item can be created, edited and deleted without loss of consistency.
- Active reminders are presented with a title or URL, effective date and state.
- Schedules are updated when their rules change.
- The application recovers the reminders after system events that may affect scheduling.
- The user can export their data; import enters in P1.
- The application works without Internet for the essential features.
- The main tasks can be carried out without consulting external instructions.

The quantitative targets for time, success rate and delivery delay live in the [PRD](./prd.md), sections 2.2, 5.5 and 10.

---

# 5. Users and stakeholders

## 5.1. Main user

The application is initially intended for a single user, responsible for creating, organising, viewing and managing their own records.

The user is familiar with mobile applications and wants to minimise the effort involved in capturing content.

No technical knowledge should be required to operate the application.

## 5.2. User responsibilities

The user is responsible for:

- Selecting the links to save.
- Defining the dates and the recurrence rules.
- Managing the reminders.
- Granting the permissions required by the chosen features.
- Creating and keeping backups.
- Checking whether the links remain available in their respective originating services.

## 5.3. External systems involved

The main external systems are:

- The Android operating system.
- Applications that share links.
- The Android notification service.
- A file storage provider.
- Spotify, in a future phase.
- Google Drive, in a future phase.

---

# 6. Operating environment

## 6.1. Main environment

The application will run on an Android device, with local storage and access to the operating system features.

Normal use should be possible:

- With an Internet connection.
- Without an Internet connection.
- With the application in the foreground.
- With the application in the background.
- After the application has been closed.
- After the device restarts, once the applicable schedules have been recovered.

Notification delivery is subject to the permissions granted, the device settings and the restrictions imposed by Android.

## 6.2. Environment requirements

The environment must provide:

- Android 8.0 (API 26) or later.
- Local storage for 10,000 items.
- Support for share intents.
- Support for local notifications.
- A mechanism to select files for backup and recovery.

The minimum version is API 26 (Android 8.0); the `targetSdk` follows the latest stable. Decision: [ADR 0005](./adr/0005-native-kotlin-stack.md).

## 6.3. Environmental constraints

The application must take into account:

- Background execution restrictions.
- Notification permissions.
- Battery restrictions.
- Time zone changes.
- System clock changes.
- Device restarts.
- Application updates.
- Permission revocation.
- Unavailability of external applications or services.

---

# 7. Description of the system

## 7.1. Overview

The application will be a personal tool for the temporal management of musical content.

The system receives references, stores the data locally, calculates the next occurrences and asks Android to schedule the notifications.

When an occurrence reaches its expected date, Android presents the notification. The user can open the content, postpone the reminder or perform another action made available by the application.

The application will keep a distinction between the permanent data of an item and its operational scheduling state.

## 7.2. Functional elements

### A. User interface

Responsible for presenting lists, forms, details, settings and in-app notifications.

### B. Capture module

Receives links entered manually or shared by other applications.

### C. Item management module

Creates, updates, views, archives and deletes records.

### D. Recurrence module

Interprets the repetition rules and calculates the next occurrences.

### E. Notification module

Schedules, updates and cancels the reminders in the operating system.

### F. Storage module

Keeps the persistent information of the items, the rules and the application state.

### G. Backup module

Exports and imports the data using a portable format.

### H. Integrations module

Reserved for consulting Spotify metadata and using cloud storage services.

## 7.3. General information flow

```text
Link origin
    |
    v
Manual capture or Android share
    |
    v
Validation and pre-fill
    |
    v
Item creation or editing
    |
    v
Validation of the data and the recurrence
    |
    v
Local storage
    |
    v
Next occurrence calculation
    |
    v
Scheduling in Android
    |
    v
Notification on the expected date
    |
    v
User action
    |
    +----> Open content
    |
    +----> Postpone
    |
    +----> Complete or archive
    |
    +----> Continue with the next occurrence
```

The diagram represents the conceptual flow, not a definitive decision on the technical implementation.

---

# 8. Operating modes

## 8.1. Capture mode

The application receives a link or allows it to be entered manually.

The system prepares the data and asks the user to confirm the content and the reminder settings.

## 8.2. Management mode

The user views the stored items and performs creation, editing, search, deletion or archive operations.

## 8.3. Waiting mode

The application does not need to stay open.

The data remains stored locally and the reminders are managed through the Android scheduling mechanisms.

## 8.4. Notification mode

The operating system presents a reminder on the scheduled date, if the necessary conditions and permissions allow it.

The notification must allow identifying the item and accessing its record.

## 8.5. Offline mode

The application allows viewing and managing existing data without an Internet connection.

Link capture can also work offline, provided the necessary data is already available. Retrieval of external metadata and synchronisation operations remain unavailable until there is connectivity.

## 8.6. Backup and recovery mode

In the MVP, the user can export the data to a file. Importing an existing backup is P1 and is not part of the MVP.

The application validates the file before making changes to the current data.

## 8.7. Degraded operation mode

When a permission is disabled, an external service is unavailable or an operation fails, the application must preserve the data that has already been stored and clearly communicate the limitation.

The unavailability of notifications or external services must not cause the loss of local records.

---

# 9. Operational capabilities

The capabilities, business rules, states and acceptance criteria live in the [PRD](./prd.md), sections 5 to 7. This section describes the operational behaviour that connects those capabilities.

## 9.1. Operational cycle

1. **Capture:** the user enters a link or receives it through Android share.
2. **Validation:** the link is validated; a URL already stored produces a warning, not a block.
3. **Persistence:** the item and the rule are stored before the application reports success.
4. **Calculation:** the effective occurrence is calculated in local wall-clock time.
5. **Scheduling:** Android is instructed to deliver an approximate notification.
6. **Action:** open, postpone, complete, edit or delete.
7. **Recovery:** restart, clock or time zone change, update, import or permission change rebuild the schedule.

## 9.2. Operational rules

- There is at most one effective occurrence per item; the postponed one and the regular one never coexist.
- In the MVP, the policy is **Fixed calendar**; completing does not create a second occurrence.
- Recurrence is local wall-clock time; changing time zone does not shift the time. In spring, the non-existent hour moves to the following one; in autumn, the ambiguous one uses the first.
- Delivery is approximate and does not promise the minute.
- The MVP does not keep history; the occurrence states are derived.
- Export is JSON; P1 import only replaces, in a transaction.
- The essential operations work offline.

## 9.3. Failures and degradation

- **No notification permission:** storing and viewing keep working; the interface explains the limitation.
- **Scheduling failure:** the item and the occurrence are preserved; recovery tries again.
- **Stale notification:** the action is validated against the current state before being executed.
- **Invalid backup file:** the existing data remains intact.
- **No network:** local operations work; future integrations fail without blocking the rest.
- **Clock or time zone changed:** schedules are recalculated without duplicating or losing occurrences.

# 10. Operational scenarios

## 10.1. Scenario A — Saving an album through Spotify

**Goal:** Allow the user to save a link without having to leave the originating application to copy and paste manually.

**Initial conditions:**

- The application is installed.
- Spotify provides a compatible share action.
- The device allows using the Android share sheet.

**Nominal flow:**

1. The user opens an album in Spotify.
2. Selects the share action.
3. Chooses the musical revisiting application.
4. The application receives the link.
5. The capture screen presents the URL.
6. The user sets the date and the recurrence.
7. Saves the item.
8. The application confirms the operation and schedules the reminder.

**Expected outcome:** The item is stored locally and has a valid schedule.

**Exceptions:**

- Spotify or another application sends text without a recognised URL.
- The URL is incomplete or invalid.
- The user abandons the form.
- Local storage fails.

The application must present appropriate messages and avoid confirming an operation that has not actually been completed.

## 10.2. Scenario B — Saving a link manually

**Goal:** Allow creating a record without depending on another application.

**Nominal flow:**

1. The user opens the application.
2. Selects the option to add an item.
3. Enters the URL.
4. Enters the optional details.
5. Sets the date and the recurrence.
6. Saves.
7. The application validates and persists the data.
8. The schedule is updated.

**Expected outcome:** The item becomes available in the viewing list.

**Exceptions:** an invalid URL shows `invalid_url` and keeps the input; a past date shows `past_date`; a storage failure keeps the form data and shows `generic_error`; cancelling creates nothing.

## 10.3. Scenario C — Receiving a notification

**Goal:** Bring musical content back to the user's attention.

**Nominal flow:**

1. The effective time arrives; delivery is approximate and may arrive after it.
2. Android presents the notification, if the necessary conditions are met.
3. The user taps the notification.
4. The application opens the corresponding item.
5. The user selects the action to open the link.

**Expected outcome:** The user is able to return to the original content.

**Alternatives:**

- The user postpones the occurrence.
- The user completes the occurrence.
- The user does not act: the occurrence remains overdue until it is completed, postponed or replaced by the next regular one.
- The notification cannot be presented due to permissions or system restrictions; the application explains the limitation and keeps the item.

## 10.4. Scenario D — Postponing a reminder

**Goal:** Allow the user to change the effective occurrence without changing the recurrence rule.

**Nominal flow:**

1. The user selects the postpone action.
2. Chooses a new date or a predefined interval.
3. The application validates the change.
4. The previous schedule is cancelled or replaced.
5. The new occurrence is persisted.
6. The system confirms the result.

**Expected outcome:** There is a single valid next occurrence for the item.

**Exceptions:** a past date shows `past_date`; a storage or scheduling failure keeps the previous effective occurrence; if the regular occurrence arrives first, it replaces the postponed one.

## 10.5. Scenario E — Changing the recurrence

**Goal:** Modify the temporal behaviour of an item.

**Nominal flow:**

1. The user opens the item details.
2. Selects the edit option.
3. Changes the recurrence.
4. Saves the changes.
5. The application validates the rule.
6. Calculates the next occurrence.
7. Updates the schedule in Android.

**Expected outcome:** The application reflects the new rule both in the interface and in the notification system.

## 10.6. Scenario F — Recovering the reminders after restarting the device

**Goal:** Maintain operational continuity after a restart.

**Nominal flow:**

1. The device is restarted.
2. Android provides the mechanisms applicable to recovery.
3. The application recovers the persisted records.
4. Checks the schedules and the relevant permissions.
5. Reschedules the necessary reminders.
6. Avoids creating duplicate schedules.

**Expected outcome:** The reminders remain consistent with the stored data.

The concrete recovery depends on the scheduling mechanisms used and on the platform restrictions.

## 10.7. Scenario G — Exporting (MVP) and importing (P1) a backup

**Goal:** Preserve the data and allow its recovery.

Export is part of the MVP. Import is P1: the flow below is the behaviour planned for that phase.

**Nominal flow:**

1. The user exports the data to a file.
2. Saves the file on the device or in a storage provider.
3. Later, selects the file for import (P1).
4. The application validates the data and the schema version.
5. The user confirms the replacement after seeing the summary.
6. The application performs the replacement in a transaction.
7. The schedules are rebuilt from the recovered data.

**Expected outcome:** The imported records become available and the relevant reminders are rescheduled.

## 10.8. Scenario H — Using the application without Internet

**Goal:** Guarantee the continuity of the essential operations.

**Nominal flow:**

1. The Internet connection is unavailable.
2. The user opens the application.
3. Views the stored items.
4. Creates or changes an item.
5. The data is stored locally.
6. The schedules are updated.

**Expected outcome:** The local features remain operational.

API query and cloud transfer operations remain unavailable until the connection is restored.

## 10.9. Scenario I — Notification permission disabled

**Goal:** Inform the user of a limitation without losing data.

**Nominal flow:**

1. The application detects that it cannot present notifications.
2. The user creates or views a reminder.
3. The application keeps the local record.
4. The interface reports that notifications are disabled.
5. The application provides guidance to fix the configuration, when appropriate.

**Expected outcome:** The data remains stored and the limitation is clearly communicated.

---

# 11. External interfaces

## 11.1. Interface with the user

The interface will be provided through an Android application with consistent navigation and visual components.

The flows must favour fast capture and viewing of the reminders.

## 11.2. Share interface

Communication with external applications will use the Android share mechanisms.

The application must accept the content types foreseen in the scope, always validating the information received.

## 11.3. Interface with the notification system

The application uses inexact `AlarmManager` (`setAndAllowWhileIdle`) for scheduling and the Android notification APIs for presentation, as in [ADR 0006](./adr/0006-inexact-alarm-scheduling.md).

Delivery is approximate and does not promise the minute. The technical strategy balances temporal reliability, battery consumption and the required permissions; the concrete choice lives in [`ARCHITECTURE.md`](./ARCHITECTURE.md) and in [ADR 0004](./adr/0004-approximate-notification-delivery.md).

## 11.4. Interface with the file system

The application will allow selecting destinations and files through the interfaces provided by Android.

Backup files must follow a documented format independent of the internal database schema.

## 11.5. Interface with Spotify — future

The integration will be carried out through the available official interfaces, subject to authentication, permissions, terms of use and API availability.

The application must not depend on the integration to store or remind links.

## 11.6. Interface with Google Drive — future

The integration must allow transferring and recovering backups with the user's authorisation.

Loss of access to the Google account or unavailability of the service must not compromise the data that remains stored locally.

---

# 12. Support and maintenance environment

## 12.1. Storage and persistence

The system must keep the data persistently and independently of the interface lifecycle.

Removing the application may entail the loss of local data, so exporting backups must be accessible and documented.

## 12.2. Data integrity

The application must validate the data before storing it and maintain consistency between the records and their schedules.

The database will be the main source of truth. The Android schedules must be rebuildable from the persisted data.

## 12.3. Failure recovery

The system must handle storage failures, import errors, invalid data and unavailability of external services.

A failed operation must not silently erase existing data.

## 12.4. Evolution and compatibility

The evolution of the application must take into account changes to the data model, the supported Android versions and the external interfaces.

The backup format must include a schema version, allowing migration mechanisms to be implemented.

---

# 13. Operational quality requirements

The non-functional requirements, with budgets and testable criteria, live in the [PRD](./prd.md), section 10. The security and privacy rules live in [`security.md`](./security.md); the testing strategy in [`testing.md`](./testing.md).

The OCD records only the operational expectation: the application remains usable when a notification fails, when there is no network or when a permission is missing.

---

# 14. Technical concept

The architecture, the stack and the scheduling mechanisms live in [`ARCHITECTURE.md`](./ARCHITECTURE.md) and in the [`ADRs`](./adr/). The PRD fixes the behaviour; the architecture chooses the how.

The local database is the source of truth. The Android schedules are a rebuildable representation. This separation is the operational decision that the OCD maintains.

---

# 15. Expected impacts

## 15.1. Impact on the user

The application must reduce the need to manually remember the stored content and make it easier to revisit music over time.

The main benefit will be the reduction of the effort associated with organising and recovering links.

## 15.2. Technical impact

The application introduces responsibilities related to:

- Data persistence.
- Temporal management.
- Notification scheduling.
- Reception of external information.
- Recovery after changes to the device state.
- Export and import of information.

## 15.3. Maintenance impact

Future integrations will increase complexity, particularly with regard to authentication, API compatibility and error handling.

The separation of modules must limit that impact.

---

# 16. Risks and limitations

| ID | Risk | Impact | Proposed mitigation |
|---|---|---|---|
| R-01 | Notification not presented due to Android permissions or restrictions | High | Explain permissions, check settings and provide state indication |
| R-02 | Lost or inconsistent schedules | High | Persist the data, rebuild schedules and test restarts |
| R-03 | Duplicate reminders | Medium | Use consistent identifiers and replace old schedules |
| R-04 | Invalid or incompatible backup | High | Validate files, version schemas and protect existing data |
| R-05 | Clock or time zone changes | Medium | Define temporal rules and recalculate affected schedules |
| R-06 | Changes to the Spotify APIs | Medium | Isolate the integration and allow operation without metadata |
| R-07 | Google Drive unavailability | Medium | Keep local storage and manual backup |
| R-08 | Excessive complexity in the first version | High | Limit the MVP and introduce advanced functions in phases |
| R-09 | Link no longer available at the origin | Medium | Preserve the URL and communicate that availability depends on the external service |
| R-10 | Data loss due to uninstallation or device failure | High | Make exports easy and document the recovery strategy |
| R-11 | Ambiguous recurrences on boundary dates | Medium | Define explicit rules and create tests for the boundary cases |

The risk classification is reviewed when the risk changes.

---

# 17. Implementation priorities

The priority matrix and the MVP scope live in the [PRD](./prd.md), section 4.2; the completion criteria in section 17. The OCD does not keep a second list.

---

# 18. Acceptance criteria

The MVP completion criteria live in the [PRD](./prd.md), section 17. The experience criteria live in the [UX Specification](./ux-specification.md), section 14. The OCD does not repeat criteria.

---

# 19. Decisions

The product decisions are closed in the [PRD](./prd.md), section 18 (D-001 to D-041). The architectural decisions live in the [`ADRs`](./adr/).

Operational summary: Fixed calendar in the MVP; postponing moves the effective occurrence; completing does not duplicate; derived occurrences; approximate delivery; local wall-clock time; import only replaces; personal distribution first.

---

# 20. Glossary

The domain terms live in [`CONTEXT.md`](../CONTEXT.md). The OCD uses those terms and does not keep definitions of its own.

---

# 21. References

**[R1] — NASA, Concept of Operations Annotated Outline**  
Reference structure for concept of operations documents, including goals, interfaces, operating modes, scenarios and risks.  
https://www.nasa.gov/reference/appendix-s-concept-of-operations-annotated-outline/

**[R2] — IEEE, Standard 1362-1998**  
Historical reference concerning the structure of Concept of Operations documents. This edition has been superseded, so this document does not claim formal conformity with that standard.  
https://standards.ieee.org/ieee/1362/2047/

**[R3] — Android Developers, Receiving Simple Data from Other Apps**  
Reference for receiving content through share intents.  
https://developer.android.com/training/sharing/receive

**[R4] — Android Developers, Create a Notification**  
Reference for presenting notifications on the Android platform.  
https://developer.android.com/develop/ui/compose/notifications/create-notification

**[R5] — Android Developers, Schedule Alarms**  
Reference for time-based scheduling and the restrictions associated with Android alarms.  
https://developer.android.com/develop/background-work/services/alarms

**[R6] — Android Developers, Access Documents and Other Files**  
Reference for reading and creating files through the Storage Access Framework.  
https://developer.android.com/training/data-storage/shared/documents-files

---

# 22. Conclusion

The application consists of a personal system for capturing, organising and temporally revisiting musical content.

The first version must favour three properties:

1. **Speed:** saving a link takes at most three taps from the Android share sheet.
2. **Reliability:** the records and the schedules must remain consistent even after changes, closures and restarts of the device.
3. **Portability:** the data must be exportable and recoverable without depending on an account or external service.

The architecture must keep local storage as the basis of operation and allow external integrations to be added later.

Development proceeds in vertical slices: a foundation that compiles, tests and installs; capture and persistence; time and notifications; sharing and export; MVP consolidation. Monthly recurrence, custom recurrence, recurrence after completion, import with merge, search, archive and history do not block the MVP.

The expected outcome is an application that is simple in daily use, yet well enough structured to evolve without compromising its essential functions.
