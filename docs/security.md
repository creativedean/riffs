# Security and privacy

> [Português](pt/security.md)


Read before writing code that touches the network, files, credentials, logs, cookies or personal data.

## 1. Assets and actors

**Assets**

- The stored links, titles and notes; they are personal data written by the user.
- The item, reminder and preference data; losing it breaks the product.
- The backup file; it contains the same personal data in a portable format.
- The notification permission and the ability to deliver reminders.

**Actors**

- The user, owner of the device and the data.
- The Android system, which delivers intents, notifications, alarms and file access.
- Other applications that may send a share intent.
- A file provider chosen by the user for the backup.
- Optional future integrations: Spotify and Google Drive.
- An attacker with physical access to an unlocked device, or a malicious application on the device.

## 2. Trust boundaries

| Boundary | Data that enters | Validation |
|---|---|---|
| Share intent | Text, URL, MIME | Size limit, URL extraction, scheme allow-list, no execution |
| Backup import | JSON file | Size limit, JSON Schema, referential integrity, transaction |
| Notification action | Item ID, local occurrence key and action | The occurrence is still current before acting |
| Export | JSON document | Written only to the URI chosen via SAF |
| Future network | Metadata requests | TLS, allow-list, timeout, no secrets in logs |

## 3. Threats

| Threat | Where | Mitigation |
|---|---|---|
| Malicious or huge share text or manual link | Share intent or Link field | Limit the input; treat as text; never execute or render HTML |
| Unknown host presented as a music service | Share intent or typed link | Fixed allow-list (PRD FR-CAP-007); an unknown host requires explicit confirmation that shows the host; a navigation path warns without blocking |
| Intent forgery or stale notification action | Exported activity, `PendingIntent` | Export only the share activity; explicit intents; immutable `PendingIntent`; one `PendingIntent` per item and per notification, told apart by the item id in the intent data rather than by request code; revalidate the state |
| Malicious backup file | Import | JSON Schema, size limit, types, referential integrity, single transaction |
| SQL injection | Room queries | Parameterised queries only; no string concatenation |
| Personal data in logs | Logs | Log item IDs and error codes; never URLs, titles, notes or file content |
| Backup leak | Export | Destination chosen by the user; clear warning; no automatic upload |
| Leak on the lock screen | Notification | Private visibility by default; public version without the title |
| Dependency compromise | Build | Fixed versions in the version catalog; audit and licence check before a release |
| Device loss | Local storage | Android sandbox and device encryption; no additional application encryption in the MVP |
| Future token leak | Spotify/Drive | Platform secure storage; never in the repository, logs or errors |

## 4. Rules

- **Secrets:** none in the MVP. A future secret lives in the platform's secure storage, never in the repository, logs or error messages.
- **Input:** validated at the boundary. Shared text is capped at 64 KiB: the extractor prefers `EXTRA_TEXT`, falls back to the decoded `EXTRA_HTML_TEXT`, searches for the first `http` or `https` URL, trims trailing `.,;:!?)]}` and never renders HTML; above 64 KiB the share is rejected with `share_too_large` without filling the form; at or below 64 KiB, text without a URL shows `invalid_url`. Only `http` and `https` are accepted. The same 64 KiB cap applies to the manual Link field; above it the link is rejected with `invalid_url`. The host is checked against the allow-list in PRD FR-CAP-007; a host outside it is not rejected silently: the user sees the host and must confirm before saving, and cancelling saves nothing. The confirmation is requested every time and is not remembered between links or sessions. A navigation path warns but does not block. Backups have the 5 MiB limit.
- **External calls:** none in the MVP. A future call goes through a single gateway with TLS, timeout, retry limit and allow-list.
- **Logs:** no personal data, credentials or content. Only IDs and stable error codes.
- **Cookies and sessions:** none.
- **Notifications:** the rationale is shown when the user creates the first reminder, before the system prompt; `POST_NOTIFICATIONS` is requested at that moment; `RECEIVE_BOOT_COMPLETED` is a normal permission used only to rebuild alarms; no exact-alarm permission is requested. The channel is `reminders` at default importance. Notifications are private on the lock screen; the public version says a reminder exists without revealing the title.
- **Exported components:** only the launcher activity and the share activity are exported (`android:exported="true"`); every other component declares `android:exported="false"`. A `PendingIntent` uses `FLAG_IMMUTABLE` unless a platform API requires mutability, which the call site documents. Permissions stay minimal (`POST_NOTIFICATIONS`, `RECEIVE_BOOT_COMPLETED`); there is no `usesCleartextTraffic`, because there is no network. Intent extras are validated like shared text.
- **Dependencies:** fixed in the version catalog and reviewed; audit and licence check before a release. The project licence is `AGPL-3.0-or-later`; dependency licences must remain compatible.
- **Supply chain:** Dependabot proposes Gradle and Actions updates; Gradle dependency verification checks the downloaded artefacts. `dependency-review` and CodeQL are deferred while the repository is private without GitHub Code Security and return when the repository becomes public or the feature is available. A major-version update is never merged automatically. The release SBOM is generated with CycloneDX and attached to the release, not committed.
- **Android auto-backup:** disabled. `android:allowBackup` is `false`, `fullBackupContent` is `false` and `dataExtractionRules` disable cloud backup and device transfer. The explicit JSON export and replace-only import (from 0.2.0) are the only recovery path; personal data never leaves through an implicit system path.
- **Secret scanning:** `make secrets` runs gitleaks on the working tree; CI runs the same scan on every pull request and push to `main`. A detected secret blocks the merge.
- **Retention and deletion:** data stays local until the user deletes it or uninstalls. Deleting an item cascades to the reminder and the rule. Recovery deletion removes the database and the preferences, returning the application to first launch.
- **Backup:** explicit action, explicit destination, clear warning that the JSON is not encrypted. Import accepts `application/json` and `text/plain` and validates the parsed content, not the declared MIME type. P2 may add an optional password-protected export; the password is never stored and cannot be recovered.
- **No WebView, no analytics, no advertising SDK.**

## 5. Privacy and legal

The MVP handles only data the user writes: links, titles and notes. It has no account, server or third-party recipient. Nothing leaves the device except a backup the user explicitly exports.

There is no analytics, tracking or profiling. The backup is the only export path; from 0.2.0 the JSON import restores it. Uninstalling removes the local data; the user is responsible for keeping an exported backup. A public privacy policy ([`PRIVACY.md`](../PRIVACY.md)) is published before the first public distribution.

If Spotify or Google Drive are added, this section is reviewed before the first network call, with the data sent, the legal basis and the named third parties.

## 6. Security checklist for pull requests

- [ ] No secret or personal data was added to code, fixtures, logs or errors.
- [ ] All new external input is validated and has a size limit.
- [ ] All new external calls are in the list in section 2 and have a timeout.
- [ ] New dependencies are justified and their licences are compatible.
- [ ] The dependency review and CodeQL checks pass when they are enabled (deferred while the repository is private without GitHub Code Security).
- [ ] The Android auto-backup and extraction rules remain disabled.
- [ ] The secret scan (`make secrets`) passes.
- [ ] Error messages reveal nothing internal.
- [ ] Exported Android components are intentional and documented.
