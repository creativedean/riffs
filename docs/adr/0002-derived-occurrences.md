# Occurrences are derived, not stored

> [Português](../pt/adr/0002-derived-occurrences.md)


**Status:** Accepted

## Context

The MVP stores no history, has a single effective occurrence per item and uses only **Fixed calendar**. The first version needs to show whether the occurrence is Pending, Overdue or Postponed, but does not need to answer "what happened three months ago?".

Storing one row per occurrence would force creating, replacing and deleting records that are never queried, and would open the door to two active occurrences by mistake.

## Decision

The MVP stores the item, the recurrence rule, the next effective date, the postponed flag and the last completion date. It does not store occurrences as records.

The `Pending`, `Overdue` and `Postponed` states are derived from the effective date and the last action. `Complete` is an action that updates the last completion date. `Notified`, `Cancelled`, `Ignored` and `Missed` do not exist as MVP states; `Missed` only starts being recorded when history exists (P2).

## Alternatives considered

- **Storing an occurrence with a state:** brings the model closer to an earlier design, but duplicates the next date and creates records that are immediately replaced.
- **Storing the full history:** is the right solution for "how many times have I listened to this?", but is outside the MVP and must not constrain the model now.
- **Storing only the next date, without the postponed flag:** loses the distinction between the regular date and the postponed date that the interface needs to show.

## Consequences

The model stays small and testable: the time rules calculate dates, they do not manage rows. The interface derives the state from the effective date. "Missed" and "Ignored" remain absent until history arrives.

Adding history later requires a new table and a migration, but does not break the current model: the effective occurrence remains derived from the rule.

The scheduler always uses the earliest event between the effective occurrence and the next regular one. If the postponed one is ignored, the regular alarm fires and replaces it; the regular one is never left unscheduled.
