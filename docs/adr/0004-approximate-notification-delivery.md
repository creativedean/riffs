# Approximate notification delivery

> [Português](../pt/adr/0004-approximate-notification-delivery.md)


**Status:** Accepted

## Context

The product is a personal, local-first application with low-friction capture. Minute-level delivery on Android requires exact alarms, a special permission, negotiation with manufacturer restrictions and, even then, is not guaranteed. Promising the minute creates an expectation the application does not control.

The minimum version is API 26 ([ADR 0005](./0005-native-kotlin-stack.md)) and the concrete mechanism is in [ADR 0006](./0006-inexact-alarm-scheduling.md); this decision fixes the behaviour.

## Decision

The MVP uses approximate delivery. The application asks Android to show the notification around the effective time. The target is 15 minutes under normal conditions; it is not a window guaranteed by the API. No exact-alarm permissions are requested in the MVP.

The interface says "around 9am", not "at 9am sharp".

## Alternatives considered

- **Exact alarms:** honour the time better, but add a special permission, fragility across manufacturers and a promise that is still not absolute.
- **No notifications, list only:** removes the technical problem, but fails the product cycle, which depends on the occurrence reaching the user.
- **Immediate notification on every open:** does not honour the schedule and turns the reminder into a passive notice.

## Consequences

Delivery may arrive after the effective time; tests verify the schedule and the communication, not the minute. In Doze, Android may delay delivery until the next maintenance window, so the 15-minute target is not a guarantee. The interface does not promise the minute.

If user research shows the window is a problem, the decision is reopened with a new ADR, not with a silent change.

Recovering schedules remains mandatory; approximate delivery is not an excuse to lose occurrences.
