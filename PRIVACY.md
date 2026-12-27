# Privacy policy

> [Português](PRIVACY.pt.md)


Riffs is a local-first Android application for saving music links and bringing them back on a chosen date. This policy explains what the application does with the data the user writes.

## Data the application handles

- Links, titles and notes the user saves.
- Reminders, recurrence rules and preferences.
- The date and time zone used to calculate an occurrence.

All of it is stored in the application's private storage on the device, in a local database. There is no account, server or third-party recipient.

## What the application does not do

- It does not collect analytics, telemetry or crash reports.
- It does not track the user or build a profile.
- It does not show advertising.
- It does not upload data automatically.
- It does not use a WebView.
- It has no network calls in the MVP. If Spotify or Google Drive integration is added later, this policy is reviewed before the first call.

## Backup

The user can export a JSON backup to a destination chosen through Android's file picker. The file contains the same personal data as the application and is **not encrypted**. The user is responsible for storing it safely. Import reads a file the user chooses and, after confirmation, replaces the current data with the backup content; nothing is read without that action.

Android's automatic backup is disabled. The explicit JSON export and import (available from 0.2.0) are the only recovery path, and uninstalling the application removes the local data.

## Permissions

- Notifications: requested when the user creates the first reminder, to deliver it.
- Boot completed: used only to rebuild alarms after the device restarts.

The application does not request the exact-alarm permission.

## Retention and deletion

Data stays on the device until the user deletes an item, deletes the application data or uninstalls the application. Deleting an item removes its reminder and recurrence rule. There is no server copy to delete.

## Children

The application is a personal utility and is not directed at children.

## Changes

This policy changes by pull request in the project repository. A material change is published before the release that introduces it.

## Contact

Questions and requests go to the project's GitHub issues.
