# The PRD is the specification

> [Português](../pt/adr/0001-prd-is-the-specification.md)


**Status:** Accepted

## Context

The project template provides for a separate `docs/spec.md`. The Riffs PRD already contains the functional requirements, the priorities, the MVP completion criteria and the product decisions. Two sources for the same requirements would end up diverging.

## Decision

The PRD is the single source of requirements. `docs/spec.md` points to it. The UX Specification is the single source of screens and flows, and `docs/screens-and-lifecycle.md` points to it.

## Alternatives considered

- Separating an SRS from the PRD: duplicates the work for a personal, single-user project.
- Copying the requirements into `docs/spec.md`: two sources.

## Consequences

The acceptance criteria per requirement (testable "Done when" lines) continue to be written in the PRD. `make docs-check` does not validate the PRD's content, only that `docs/spec.md` exists and that the links resolve.
