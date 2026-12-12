# Native Kotlin, Compose and Room stack

> [Português](../pt/adr/0005-native-kotlin-stack.md)


**Status:** Accepted

## Context

Riffs is an Android-only, personal, local-first application. It depends on share intents, notifications, permissions, file pickers and the Android lifecycle. There is no second target (iOS, web or desktop) that would justify a cross-platform layer.

The stack had to be chosen before the architecture, the data model and the test plan, and after the product decisions were closed.

## Decision

- **Language and runtime:** Kotlin on the JVM/ART.
- **Interface:** Jetpack Compose with Material 3.
- **Storage:** Room on SQLite.
- **Presentation:** UDF with `ViewModel` and an immutable `UiState` per screen.
- **Dependency injection:** manual, by constructor, with an explicit `AppContainer`.
- **Build:** Gradle with Kotlin DSL and a version catalog.
- **Time:** `java.time`, native from minSdk 26.
- **Minimum version:** API 26 (Android 8.0). `targetSdk` follows the latest stable at implementation time.
- **Backup contract:** versioned JSON with `kotlinx.serialization`, validated by JSON Schema.

The concrete library versions live in the project's version catalog, not in this ADR.

## Alternatives considered

- **Flutter:** a consistent UI across platforms, but adds a bridge for intents, notifications and pickers, and there is no second target.
- **React Native:** the same bridge cost, with a JavaScript runtime and a plugin ecosystem that solves nothing native Android does not.
- **Kotlin Multiplatform:** only pays off with an iOS target; here it would be complexity without product.
- **DataStore or a JSON file instead of Room:** they do not provide date queries, transactions and migrations for a list of items.
- **SQLDelight:** good with multiplatform, but Room integrates better with the rest of Android and with the tests.
- **Hilt instead of manual injection:** adds annotation processing and build complexity for a small graph.

## Consequences

The application stays close to the platform and without a bridge. The cost is being limited to Android, which is acceptable for the product.

Manual injection requires keeping a small, explicit `AppContainer`; if the graph grows, Hilt can come in with a new ADR.

minSdk 26 avoids `desugaring` for `java.time` and provides notification channels. If a target device is older, this decision is reopened.
