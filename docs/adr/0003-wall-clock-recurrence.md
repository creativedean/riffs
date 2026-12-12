# Recurrence in local wall-clock time

> [Português](../pt/adr/0003-wall-clock-recurrence.md)


**Status:** Accepted; clarified by [0007](./0007-calculation-zone.md)

## Context

The product promises that "9am" stays 9am after a time-zone or daylight-saving change. Android schedules absolute instants. We must choose what is source data and what is derived, and what happens in the hours that occur twice or do not exist.

## Decision

The source date and time are **local wall-clock time** with the associated zone (IANA zone). The absolute instant is derived at scheduling time.

- Changing time zone does not shift the recurrence's local time.
- In spring, a non-existent hour (for example 02:30) moves to the first valid hour after it.
- In autumn, an ambiguous hour (for example 02:30) uses the first occurrence.
- Monthly recurrence preserves the anchor day: 31 → last day of the short month → 31.

## Alternatives considered

- **Storing the UTC instant:** it is simple to schedule, but turns "9am" into "10am" when the user changes time zone, against the product.
- **Storing a fixed offset:** works until the daylight-saving change and then shifts the occurrence.
- **Using only the device time zone without storing a zone:** does not distinguish a trip from a configuration change, loses context in the backup and makes tests dependent on the machine. ADR 0007 stores the zone and uses the current zone in the calculation.

## Consequences

The calculation needs a time-zone library and dedicated tests for spring, autumn, time-zone change and short months. Schedules are recalculated when the system time zone or time changes, without creating or losing occurrences.

The interface always shows local time; the absolute instant is never presented to the user.
