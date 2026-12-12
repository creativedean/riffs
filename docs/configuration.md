# Configuration

> [Português](pt/configuration.md)


Every setting, with its default value and its validation. A setting that is not here does not exist.

| Name | Where | Default | Valid values | Effect |
|---|---|---|---|---|
| `theme` | UI settings | `system` | `system`, `light`, `dark` | Colour scheme |
| `dateFormat` | UI settings | `system` | `system`, `dmy` | Date presentation; `dmy` is `15 nov. 2026` |
| `defaultReminderTime` | UI settings | `09:00` | `00:00`–`23:59` | Initial time in the creation form |
| `appPackage` | Build | `io.github.creativedean.riffs` | Valid Android package | Application identity |
| `minSdk` | Build | `26` | Integer | Minimum Android API |
| `targetSdk` | Build | Latest stable | Integer | Target Android API |
| `backupSchemaVersion` | Build | `1` | Integer | Written in every backup |
| `logLevel` | Build | `debug` in debug, `warn` in release | `debug`, `info`, `warn`, `error` | Log verbosity |

## Precedence

1. Build constants (`minSdk`, `targetSdk`, `appPackage`, `backupSchemaVersion`, `logLevel`).
2. User preferences (`theme`, `dateFormat`, `defaultReminderTime`).
3. System values for locale and time zone, read at the moment of use.

There are no environment variables and no remote configuration in the MVP.

## Secrets

None. The MVP has no credentials, tokens or server keys. If a future integration needs one, it is provided by the platform's secure storage and is never logged or committed.

## Validation at startup

- A preference outside its range falls back to the default value, logs a code and shows a discreet warning; the app does not refuse to start.
- A missing or invalid build constant fails at build time, not at runtime.
- A missing or corrupted preference store is rebuilt with the default values; the app loses no items or reminders.
- A corrupt item database is not a preference failure: the application shows the recovery screen and never deletes the database without explicit confirmation. Confirmed recovery deletion removes the database and the preferences, so the next start uses the default values.
- The time zone is read from `TimeZoneSource` at calculation time; a time zone change updates the stored `zoneId`, preserving the local time. An unknown time zone falls back to the last known zone and then to UTC, preserving the local time and logging a code.
