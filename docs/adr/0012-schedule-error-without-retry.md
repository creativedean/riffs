# A failed schedule rebuild after import is not retried automatically

> [Português](../pt/adr/0012-schedule-error-without-retry.md)


**Status:** Accepted

## Context

Import commits the restored data before rebuilding the notification schedule. The product documents said that a failed rebuild keeps the restored data, reports `schedule_error` and retries. The code returns `ImportResult.RestoredWithoutSchedule` with `ImportError.SCHEDULE_ERROR`, and the scheduling module that owns background recovery arrives with 0.3.0.

## Decision

A schedule rebuild failure after the import commits keeps the restored data and returns `schedule_error` without rolling back. The MVP does not retry the rebuild automatically. The `schedule_error` code maps to `import_reschedule_error`, and the UI tells the user that the data was imported but the notifications were not rescheduled.

## Alternatives considered

- **Immediate retry loop in import:** hides a transient failure, but adds attempts and timing that no document defines and blocks the import result on an adapter that may stay broken.
- **Background retry through `WorkManager`:** the right recovery path once the scheduling module owns it, but `WorkManager` is not wired in 0.2.x and this work precedes the scheduling milestone.
- **Roll back the import:** contradicts the product decision to keep the restored data when only the derived schedule fails.

## Consequences

- The docs, PRD FR-BKP-005 and D-018, tests and UI copy no longer promise an automatic retry.
- The user keeps the restored data and can import the backup again; the scheduling milestone can add a background rebuild without changing the committed data.
