# Inexact alarms with recovery

> [Português](../pt/adr/0006-inexact-alarm-scheduling.md)


**Status:** Accepted

## Context

Delivery is approximate by product decision ([ADR 0004](./0004-approximate-notification-delivery.md)). Android offers exact alarms, inexact alarms with a window and deferrable work. Exact alarms require a special permission and are discouraged for applications that are not clocks or calendars. In Doze, `setWindow()` is deferred to the maintenance window; `setAndAllowWhileIdle()` is the recommended API for approximate delivery while the device is idle.

## Decision

The primary schedule uses `AlarmManager.setAndAllowWhileIdle()` with `RTC_WAKEUP`, a `PendingIntent` with a stable request code per item, carrying the occurrence's local key in its extra, and no exact-alarm permission. The notification carries the item and the local key, so that an old action can be validated before executing; the local key survives a time-zone change.

The application rebuilds schedules when:
- The device reboots (`BOOT_COMPLETED`).
- The system time changes (`TIME_SET`).
- The time zone changes (`TIMEZONE_CHANGED`).
- The application is updated (`MY_PACKAGE_REPLACED`).
- The application resumes and detects that the notification permission changed.
- The user creates, edits, postpones, completes or deletes an item.

`WorkManager` is reserved for maintenance and recovery attempts; it is not the primary timer.

## Alternatives considered

- **`setWindow()` with 15 minutes:** honours the window better under normal conditions, but is deferred in Doze and the minimum window is 10 minutes. It loses reliability exactly when the device is idle.
- **`setExactAndAllowWhileIdle()`:** more precise, but requires `SCHEDULE_EXACT_ALARM` and contradicts ADR 0004.
- **WorkManager as the primary timer:** uses `JobScheduler`, which is deferred in Doze; it is not suitable for a target time.
- **Foreground service:** guarantees execution, but shows a permanent notification and drains battery for a personal reminder.

## References

Verified in the Android documentation: `setAndAllowWhileIdle()` delivers within an hour on Android 12+ when there are no battery restrictions; `setWindow()` is deferred in Doze. <https://developer.android.com/training/scheduling/alarms>.

## Consequences

Under normal conditions, the notification arrives close to the effective time. In Doze, Android may delay delivery; on Android 12+, an inexact alarm may arrive up to about an hour later. The interface does not promise the minute.

The cost is a boot and time-change receiver, stable `PendingIntent` request codes and rebuild tests. The absence of an exact-alarm permission reduces friction and distribution restrictions.
