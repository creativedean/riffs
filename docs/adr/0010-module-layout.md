# One Gradle module with package boundaries until 0.3.0

> [Português](../pt/adr/0010-module-layout.md)


**Status:** Accepted

## Context

The architecture defines ten logical modules with deep interfaces, but the first build has no code and no Gradle project. Splitting every module into a Gradle module now would add build configuration, dependency wiring and a version-catalog surface before the seams are stable. Keeping one module forever would let the documented boundaries decay into imports that cross the domain and the Android adapters.

The project also needs a testable rule that the domain does not depend on Android. That rule can be enforced by review in a single module and by the Gradle graph once there is more than one.

## Decision

- The application is one Gradle module, `:app`, at 0.1.0.
- The modules in [`ARCHITECTURE.md`](../ARCHITECTURE.md) are packages with the interfaces and owners described there. A package that owns domain rules does not import `android.*`.
- The build splits into more Gradle modules at 0.3.0, or earlier if one of these triggers occurs first:
  - the domain packages need to run as pure JVM tests without the Android toolchain;
  - a second delivery surface or a reusable library boundary appears;
  - a clean `assembleDebug` takes longer than two minutes on the reference machine;
  - a dependency graph check cannot express a documented boundary inside one module.
- A split moves one package at a time, keeps the tests at the module interface and enables `explicitApi()` in each extracted library module.

## Alternatives considered

- **Full multi-module from 0.1.0:** strong enforcement, but ten modules and their build files before any behaviour exists; most boundaries would still change.
- **Single module forever:** the cheapest build, but package boundaries depend only on review and erode quietly.
- **Feature modules by screen:** optimises build parallelism, not the domain boundaries the architecture protects.

## Consequences

- The first build stays small and the CI graph stays short.
- Boundary violations are caught by review until 0.3.0; the first extracted module adds the Gradle graph as an automatic check.
- The 0.3.0 milestone carries a planned refactor, budgeted in its own issue rather than hidden in a feature pull request.
- `explicitApi()` is deferred with the split; the `internal`-by-default rule and detekt apply until then.
