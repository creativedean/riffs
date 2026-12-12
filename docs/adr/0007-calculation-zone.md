# The calculation zone is the device's current zone

> [Português](../pt/adr/0007-calculation-zone.md)


**Status:** Accepted

## Context

[ADR 0003](./0003-wall-clock-recurrence.md) fixes local wall-clock time and associates an IANA zone with it. It remained ambiguous whether the stored zone fixes the occurrence or whether the calculation uses the device's current zone. The ambiguity appeared in three places: the architecture said the zone was updated on rescheduling, the configuration said it was read from the system at calculation time, and ADR 0003 rejected "using only the device time zone".

## Decision

Local time is the source. The calculation always uses `TimeZoneSource.current()`, the device's current zone.

The `zoneId` stored in the reminder is the zone of the last interpretation, not an anchor. When the device zone changes, the application:
1. preserves the local time;
2. updates `zoneId` to the current zone;
3. recalculates the absolute instant;
4. reschedules the alarm.

The absolute instant is never stored as the source of truth.

## Alternatives considered

- **Fixing the creation zone:** violates the promise "9am stays 9am" when the user travels.
- **Not storing any zone:** loses context in the backup and in auditing, and makes restore depend on guesswork.
- **Storing the UTC instant:** shifts the local time on a time-zone change, against ADR 0003.

## Consequences

Tests use a fixed `TimeZoneSource` and cover time-zone change, spring and autumn. A time-zone change updates the stored `zoneId` and the derived instant, without creating or losing occurrences.

The backup carries the local time and the `zoneId` of the last interpretation; restore preserves them as metadata, and the first calculation uses the device's current zone and updates the `zoneId`.
