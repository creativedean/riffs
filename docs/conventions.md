# Repository conventions

> [Português](pt/conventions.md)


Rules for writing code, data, interfaces, commits and documentation, so the project stays uniform no matter who — or what — writes the next change. The vocabulary is in [`CONTEXT.md`](../CONTEXT.md), the structure in [`ARCHITECTURE.md`](./ARCHITECTURE.md).

## 0. How to read this document

Each rule states **what** to do, **why** it matters, a short **example**, and **who checks** it. A rule with no automated check is a review rule; the enforcement table in section 7 lists it.

- **Precedence:** an ADR wins over a convention; a convention wins over a tool's default.
- **One source per subject:** this document says *how to write*; [`ARCHITECTURE.md`](./ARCHITECTURE.md) says *what the modules are*, [`data-model.md`](./data-model.md) says *what the data is*, [`testing.md`](./testing.md) says *how to test*, [`process.md`](./process.md) says *how to release*, and [`design-brief.md`](./design-brief.md)/[`ui-copy.md`](./ui-copy.md) say *how it looks and speaks*.
- **Language:** English is canonical; [`pt/conventions.md`](./pt/conventions.md) is the Portuguese mirror. Both change in the same pull request.
- **Changing a rule:** by pull request. A hard-to-reverse rule also earns an ADR.

## 1. Code

### 1.1 Names and visibility

**Rule.** Code and identifiers are English and use the `CONTEXT.md` identifier (`Item`, `Reminder`, `Occurrence`) or a technical module name listed in `ARCHITECTURE.md` (`capture`, `share`, `schedule`). Packages are lowercase (`items`, `reminders`, `recurrence`); a file is named after its primary type. No `Manager`, `Service`, `Helper`, `Util`, `Common`.

**Why.** The glossary is the shared language; a searchable name is cheaper than a comment.

**Example.** `reminders/PostponeOccurrence.kt`, not `ReminderManager.kt` or `Utils.kt`.

**Check.** detekt naming rules and review.

**Rule.** Visibility is `internal` by default. A type or function is `public` only when it is the module boundary described in `ARCHITECTURE.md`; everything else stays inside the module.

**Why.** A deep module hides its internals; accidental public surface becomes a contract.

**Example.** `internal data class ReminderRow`; `public fun postpone(itemId: ItemId, until: LocalDateTime): Result<Unit>`.

**Check.** review.

**Rule.** Every Kotlin file starts with `// SPDX-License-Identifier: AGPL-3.0-or-later`.

**Why.** The licence is explicit at file level and survives being copied out of the repository.

**Example.** The first line of `reminders/PostponeOccurrence.kt` is the SPDX header, before the package declaration.

**Check.** Spotless license header.

**Rule.** Comments explain why, not what; a public interface says what a caller must know. Do not restate the code in prose.

**Why.** A comment that repeats the code ages badly; a comment that explains a decision survives a refactor.

**Check.** review.

**Rule.** Dependencies are passed explicitly, through the `AppContainer` or a constructor; no mutable global state and no service locator. Domain state lives in the owning module.

**Why.** Explicit dependencies are testable and make the graph visible; a global hides the seam and the lifetime.

**Example.** A ViewModel receives `Reminders` in its constructor; it does not call a global `Reminders.instance`.

**Check.** review.

**Rule.** No wildcard imports. Public APIs declare explicit types and never expose platform types across a module interface; local values may use inference. No `!!`; use `requireNotNull` or `checkNotNull` with a message.

**Why.** Explicit boundaries are readable and stable; `!!` turns a bug into a crash without context.

**Example.** `val id = requireNotNull(itemId) { "itemId" }`.

**Check.** ktlint, detekt and review.

**Rule.** Formatting is not a matter of taste: indentation, line length, trailing commas and import order come from `.editorconfig` and are enforced by ktlint through Spotless. A literal whose meaning is not obvious — a timeout, a limit, a delay — is a named constant, not a magic number inside an expression.

**Why.** One formatter ends the style debate; a named constant states the decision that a bare number hides.

**Example.** `private const val SUBSCRIBE_TIMEOUT_MS = 5_000L`, not `5_000` inline.

**Check.** ktlint/Spotless and detekt (`MagicNumber`).

### 1.2 Errors and results

**Rule.** A module returns `Result<T>` with a sealed `DomainError`; it does not throw across its boundary. An adapter catches platform exceptions, translates them and rethrows `CancellationException`.

**Why.** The caller handles a closed set of errors; platform exceptions never leak into the domain.

**Example.**

```kotlin
sealed interface DomainError {
    data object NotFound : DomainError
    data object Storage : DomainError
}

fun get(id: ItemId): Result<Item>
```

**Check.** review and module tests.

**Rule.** Logs are structured, with item IDs and stable codes; never URLs, titles, notes, credentials or tokens.

**Why.** A log is copied, shared and retained; personal data in it cannot be taken back.

**Example.** `postpone item=8f3c code=storage`; never `postpone https://… "Discovery"`.

**Check.** review and the security checklist.

**Rule.** Error codes are stable, never renamed or reused. The UI maps them to keys in [`ui-copy.md`](./ui-copy.md). Errors never contain URLs, titles, notes, tokens or file contents.

**Why.** A code is a contract; personal data in an error is a leak.

**Check.** review and the security checklist.

### 1.3 Coroutines and Flow

**Rule.** `suspend` for one-shot work; `Flow` for a stream. Expose `StateFlow<UiState>` to the UI and `SharedFlow` for one-off events. No `GlobalScope`; use structured concurrency and let cancellation propagate.

**Why.** Work follows the caller's lifetime; cancellation is not an error to swallow.

**Example.** A ViewModel collects a repository `Flow` into `StateFlow` with `stateIn(viewModelScope, ...)`.

**Check.** detekt and review.

**Rule.** Time, time zone and identifiers come from injected `Clock`, `TimeZoneSource` and `IdGenerator`. Domain code never calls `Instant.now()`, `System.currentTimeMillis()` or `UUID.randomUUID()` directly.

**Why.** A controlled clock, zone and ID make the recurrence and backup tests deterministic.

**Example.** `class Postpone(private val clock: Clock, private val ids: IdGenerator)`.

**Check.** review and module tests.

**Rule.** Dispatchers are explicit: `Dispatchers.IO` for disk and database, `Dispatchers.Default` for CPU, `Dispatchers.Main` only for UI. No blocking calls inside a coroutine.

**Why.** The wrong dispatcher blocks the UI or wastes threads.

**Check.** review and Android lint.

### 1.4 Compose

**Rule.** One `*Screen` per screen and one `*ViewModel` with an immutable `UiState`. Composables are stateless where possible; state is hoisted. No business logic, data access or navigation decisions inside a composable. Every visible string comes from a string resource; every main state has a preview.

**Why.** A screen becomes a pure function of state; it is testable and recomposes predictably.

**Example.** `ReminderScreen(uiState, onPostpone, onComplete)`; the ViewModel owns the use cases.

**Check.** Android lint, Compose previews and review.

### 1.5 Tests

**Rule.** A test crosses the module's interface. Use real Room storage; fake only at the seams named in `ARCHITECTURE.md`. Control `Clock`, `TimeZoneSource` and `IdGenerator`; never sleep. A bug fix starts with a failing regression test. A test name states the behaviour.

**Why.** The interface is the contract; a deterministic test proves the rule, not the machine.

**Example.** `postponing_before_the_next_regular_keeps_one_effective_occurrence()`.

**Check.** review and `make test`/`make connected-test`.

### 1.6 Dependencies

**Rule.** Every dependency is declared in the Gradle version catalog (`gradle/libs.versions.toml`); no dependency is added inline in a module build file. A new dependency needs a real use, active maintenance, a licence compatible with `AGPL-3.0-or-later`, and a size and impact that justify it.

**Why.** One catalog keeps versions consistent and auditable; an undeclared or unmaintained dependency is a supply-chain risk that outlives its author.

**Example.** Declare `androidx.room` in the catalog and reference it as `implementation(libs.androidx.room)`.

**Check.** review, the security checklist and the release licence audit.

**Rule.** Dependencies are updated by Dependabot for Gradle and GitHub Actions, and a dependency change is reviewed like code. A pull request runs `dependency-review` against a licence allow-list compatible with `AGPL-3.0-or-later`. Gradle dependency verification is enabled with committed checksums, and CodeQL scans Kotlin. Major-version updates are never auto-merged.

**Why.** An update is a code change with a supply-chain risk; automating the proposal while keeping the review is safer than either freezing versions or accepting them unreviewed.

**Example.** Dependabot opens a `build(deps): bump androidx.room` pull request; CI blocks it if the new version is vulnerable or its licence leaves the allow-list.

**Check.** CI (`dependency-review`, CodeQL and the verification metadata) and review.

### 1.7 Build and toolchain

**Rule.** The Gradle wrapper is versioned and pins Gradle. AGP, Kotlin, KSP and library versions are declared in the version catalog (`gradle/libs.versions.toml`); build files reference the catalog, never a literal version. The JDK toolchain is 17 or newer and matches CI. `compileSdk` is explicit, `targetSdk` follows the latest stable and `minSdk` is 26. `gradle.properties` enables the build cache, the configuration cache and parallel execution once the build supports them.

**Why.** A pinned wrapper and one catalog make the build reproducible and upgradeable; a floating version is an unreviewed change.

**Example.** The catalog declares `androidx-room = "..."`; the module uses `implementation(libs.androidx.room)`.

**Check.** `./gradlew --version`, `make build` on a clean clone and review.

**Rule.** `versionName` is SemVer (`MAJOR.MINOR.PATCH`, still `0.x` until the MVP) and `versionCode` is `major × 10000 + minor × 100 + patch`, monotonically increasing and never edited after a release.

**Why.** Android requires a monotonic integer; a formula keeps it derivable from the human version.

**Example.** `0.1.0` → `100`; `1.2.3` → `10203`.

**Check.** release checklist and review.

**Rule.** The application is one Gradle module (`:app`) until the split trigger in [ADR 0010](./adr/0010-module-layout.md) is met; logical modules are packages with the boundaries in [`ARCHITECTURE.md`](./ARCHITECTURE.md). A package that owns domain rules does not import `android.*`.

**Why.** One module is the cheapest build that still enforces the documented boundaries by review; splitting before the seams are stable adds cost without a boundary to protect.

**Check.** review and, once there is more than one module, the Gradle dependency graph.

### 1.8 Quality gates

**Rule.** Kotlin compiles with `allWarningsAsErrors`. Android Lint runs with `warningsAsErrors`, `abortOnError` and `checkReleaseBuilds`. Detekt uses a versioned configuration and runs without a baseline; Spotless enforces ktlint and the SPDX header. A violation fails `make lint`; it is fixed, not baselined.

**Why.** A gate that only warns is a suggestion; a baseline hides the debt it was meant to expose.

**Example.** A new `!!` or a hard-coded string fails `make lint` before review.

**Check.** `make lint` and CI.

**Rule.** `explicitApi()` is required only for a module that is a public library boundary. In the single `:app` module the `internal`-by-default rule and detekt stand in for it; the first split that creates a domain module enables `explicitApi()` in that module.

**Why.** Explicit API protects a published surface; an application's surface is its UI, not every Kotlin declaration.

**Check.** review and build configuration.

**Rule.** Detekt also fails on `LongMethod`, `ComplexMethod` and `MagicNumber` outside tests; a function that needs a suppression is split rather than annotated. Named constants replace the limits, delays and sizes that would otherwise be bare literals.

**Why.** Complexity grows one line at a time; a suppression turns a design smell into invisible debt.

**Example.** Split a long composable into smaller composables instead of `@Suppress("LongMethod")`.

**Check.** `make lint` (detekt) and review.

### 1.9 Types and immutability

**Rule.** Identifiers and value objects are `@JvmInline value class` (`ItemId`, `ReminderId`) from the first code, never a raw `String` or `UUID`; a raw identifier does not cross a module boundary. Values are `val` by default; a collection that crosses a boundary is copied defensively or exposed as an immutable type. `lateinit` is forbidden outside tests and framework callbacks that require it.

**Why.** A typed identifier turns an accidental argument swap into a compile error, and immutability removes a class of shared-state bugs.

**Example.** `@JvmInline value class ItemId(val value: String)`; `fun postpone(itemId: ItemId, until: LocalDateTime)`.

**Check.** review and, from 0.1.0, detekt.

**Rule.** `data class` is for value objects, not for an entity with identity that changes over time; an entity exposes state through its owner instead of a generated `copy` that bypasses its invariants.

**Why.** A generated copy invites updates that skip the rules the entity exists to protect.

**Check.** review.

### 1.10 Coroutines and Flow

**Rule.** The UI collects state with `collectAsStateWithLifecycle()`, never `collectAsState()`; a ViewModel exposes it with `stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), initial)`.

**Why.** Collection stops when the screen is not visible and restarts on return, without leaking the upstream.

**Example.** `val uiState by viewModel.uiState.collectAsStateWithLifecycle()`.

**Check.** review and Compose lint from 0.1.0.

**Rule.** Scopes are only `viewModelScope`, `lifecycleScope` and `repeatOnLifecycle`; there is no ad-hoc `CoroutineScope(...)`. Upstream work moves to another dispatcher with `flowOn(...)`, not with a `withContext` inside the flow builder.

**Why.** A scope tied to the owner is cancelled with it; an ad-hoc scope outlives the screen and leaks work.

**Example.** `repository.observe().flowOn(Dispatchers.IO)`.

**Check.** detekt and review.

**Rule.** A `CancellationException` is always rethrown; a `runCatching` that swallows it is forbidden, and a coroutine failure propagates to its structured parent.

**Why.** Swallowing cancellation leaves work running after its owner is gone and hides the failure.

**Check.** review.

### 1.11 Compose API, state and performance

**Rule.** `Modifier` is the first optional parameter (`modifier: Modifier = Modifier`) on every composable that emits layout; the caller's modifier is applied once, at the outermost element.

**Why.** A component the caller cannot style is unusable in a design system.

**Check.** review and Compose lint from 0.1.0.

**Rule.** `rememberSaveable` holds state that must survive process death; `remember` holds derived or transient state. List items have a stable `key`. `@Immutable`/`@Stable` mark a type whose reads Compose can trust; an unstable type in `UiState` is a recomposition cost to remove, not to ignore.

**Why.** State is restored only when it was declared restorable, and a stable key is what lets a list keep identity across updates.

**Example.** `@Immutable data class ReminderUiState(...)`; `items(reminders, key = { it.id.value })`.

**Check.** review and Compose lint from 0.1.0.

**Rule.** Effects declare the right keys: `LaunchedEffect(key)` restarts only when the key changes and `DisposableEffect(key)` releases its resource on leave. One-off events use a `Channel`/`SharedFlow`, never a `StateFlow`, so a re-collection does not replay an old event. There are no backward writes: a composable does not write state it received from above, it emits an event and the owner changes the state.

**Why.** A wrong key repeats work or misses a change; a replayed event fires twice, and a backward write makes state flow two ways.

**Check.** review and Compose lint from 0.1.0.

### 1.12 Room and DAO

**Rule.** DAOs declare `suspend` for one-shot reads and writes and `Flow` for observation. A multi-table read runs under `@Transaction`; a composed write uses `withTransaction`. `allowMainThreadQueries` is forbidden.

**Why.** A main-thread query drops frames; a multi-statement operation without a transaction can leave half the state written.

**Check.** Android lint (main thread), tests and review.

**Rule.** An enum is persisted as a stable `String` value, never as `ordinal`, and its type converter is explicit and tested. Changing a stored value is a migration.

**Why.** `ordinal` is positional and breaks when the enum is reordered; the converter is where the mapping is reviewed.

**Example.** `@TypeConverter fun toStatus(value: String): Status` with a `when` that rejects an unknown value.

**Check.** migration tests and review.

### 1.13 Serialization

**Rule.** JSON DTOs are `@Serializable` types separate from the domain, with an explicit mapping in both directions; no domain type carries `@Serializable`. The `Json` instance is configured explicitly (`ignoreUnknownKeys`, etc.), never the default singleton.

**Why.** The wire format is a contract; a domain annotation couples the model to a library and lets a field rename silently change the file format.

**Example.** `@Serializable data class ItemDto(...)` mapped to `Item`.

**Check.** contract tests and review.

**Rule.** Validation after decode is mandatory: schema first, then semantic validation (`invalid_state`), before anything is replaced. A document that decodes but is semantically invalid is rejected, not repaired silently.

**Why.** A schema only proves shape; the domain rules are what make the state usable.

**Check.** round-trip and invalid-file tests.

### 1.14 Android component security

**Rule.** `android:exported` is declared explicitly on every component and is `true` only for the launcher activity and the share activity; everything else is `false`. The launcher activity is exported because the system launches it, declares only the `MAIN`/`LAUNCHER` intent filter and reads a single intent extra, the item id of a tapped notification, which it validates (non-blank, at most 64 characters, no control characters) and uses only to start on that reminder's detail; a missing or unknown id lands on the list. A `PendingIntent` uses `FLAG_IMMUTABLE`, or `FLAG_MUTABLE` only when a platform API requires it and the call site documents why. Permissions are the minimum (`POST_NOTIFICATIONS`, `RECEIVE_BOOT_COMPLETED`); there is no `usesCleartextTraffic`, since there is no network. Intent extras are validated like any other input.

**Why.** An exported component or a mutable `PendingIntent` is an entry point another app can drive.

**Example.** `<activity android:name=".share.ShareActivity" android:exported="true">`; `PendingIntent.getActivity(..., PendingIntent.FLAG_IMMUTABLE)`.

**Check.** Android lint manifest checks and review.

### 1.15 ViewModel and injection

**Rule.** A ViewModel is created by a `viewModelFactory` bound to the `AppContainer`; navigation arguments and restorable state come through `SavedStateHandle`. A ViewModel never holds a `Context`, `Activity`, `View` or `Fragment`.

**Why.** A factory keeps the graph in one place; a platform reference in a ViewModel outlives the screen and leaks.

**Check.** review and module tests.

**Rule.** `UiState` is a sealed type with explicit `Loading`, `Content` and `Error` states and a defined initial value; the screen renders every state.

**Why.** A sealed state forces the screen to handle the empty and error cases instead of assuming content.

**Check.** Compose previews, tests and review.

### 1.16 Logging

**Rule.** Code logs through the injected `Logger` seam. `println`, `android.util.Log` and `System.out` are forbidden, especially in the domain. Levels and the structured format are defined once in the seam, and the content rule from §1.2 (IDs and codes only) applies.

**Why.** One seam makes redaction, filtering and testing possible; a direct `Log` bypasses it and can leak personal data.

**Example.** `logger.warn("postpone", code = "storage", itemId = itemId.value)`.

**Check.** detekt `ForbiddenMethodCall` and review.

### 1.17 Verifiable architecture

**Rule.** Package boundaries are checked by an architecture test (Konsist on the JVM, `ArchitectureTest`) that fails the build when a domain package imports `android.*` or when a package depends on one it does not own. Platform adapter files named `Android*` are the only domain-package files allowed to import `android.*`. If the Konsist dependency is rejected, an equivalent detekt import rule runs in `make lint`.

**Why.** A boundary enforced only by review drifts; a failing test is a boundary that holds.

**Example.** A test asserting that classes in the `recurrence` package do not import `android.*`.

**Check.** `make test` (architecture test) or `make lint` (detekt fallback).

### 1.18 Naming

**Rule.** This table is the single reference for names. Code, data, interface copy, tests and Git use it; where `CONTEXT.md` defines a term, the term wins over a synonym.

| Element | Convention | Example |
|---|---|---|
| Package | Lowercase, no underscores; plural for a collection of entities, singular for a role or technical module from `ARCHITECTURE.md` | `items`, `reminders`, `recurrence`, `capture` |
| File | The primary type's name; one public type per file | `PostponeOccurrence.kt` |
| Class, interface, object | `PascalCase` noun; no `Manager`, `Service`, `Helper`, `Util`, `Common` | `Reminder`, `Scheduler` |
| Function, property | `camelCase`; a verb for a function, a noun for a property | `postpone(...)`, `effectiveLocal` |
| Boolean | `is`, `has` or `can` prefix | `isPostponed`, `hasDueDate` |
| Constant | `SCREAMING_SNAKE_CASE` for `const val` and immutable top-level values | `SUBSCRIBE_TIMEOUT_MS` |
| Generic type parameter | One uppercase letter; add a word only when several are in play | `T`, `K`, `V` |
| Composable | `PascalCase` noun; one `*Screen` and one `*ViewModel` per screen | `ReminderCard`, `CaptureScreen`, `CaptureViewModel` |
| DAO, entity, DTO | `*Dao`, `*Entity`, `*Dto` | `ItemDao`, `ReminderEntity`, `ItemDto` |
| Migration | `Schema<from>To<to>Migration`; Room schema files are `<version>.json` | `Schema1To2Migration`; `app/schemas/<database>/2.json` |
| Preview | `*Preview` | `CaptureScreenPreview` |
| Test | `snake_case`, describing the behaviour; no backticks with spaces, because instrumented tests cannot run them | `postpone_moves_the_effective_date_forward` |
| Resource key | `snake_case` with an area prefix from [`ui-copy.md`](./ui-copy.md) | `action_paste`, `field_name`, `settings_theme`, `recurrence_chip_daily` |
| Table, column | Table plural `snake_case`; column `camelCase`, matching the property and the JSON field | `items`, `recurrence_rules`; `itemId`, `effectiveLocal` |
| JSON field | `camelCase` | `schemaVersion`, `exportedAt` |
| Branch | `<type>/<issue>-<slug>`, lowercase and hyphenated | `feat/pao-123-naming-rules` |
| Commit | Conventional commit with a module scope | `docs(conventions): add naming rules` |

**Rule.** Abbreviations keep normal word case: `Id`, `Url`, `Ui`, never `ID`, `URL`, `UI`. Enum entries are `SCREAMING_SNAKE_CASE` and each persisted `String` value is declared explicitly, so renaming an entry never changes the stored value. The suffix list is closed — `*Screen`, `*ViewModel`, `*Dao`, `*Entity`, `*Dto`, `*Migration`, `*Preview`; a new suffix needs a rule here first.

**Why.** One table ends the naming debate, keeps search predictable, and stops a stored value from changing when a symbol is renamed.

**Example.** `@JvmInline value class ItemId(val value: UUID)`; `enum class Status { ACTIVE("active"), COMPLETED("completed") }`.

**Check.** detekt/ktlint naming rules in `make lint` from 0.1.0, with no baselines; resource keys, schema names and branches by review.

## 2. Data and migrations

**Rule.** Room on SQLite; one table per entity; each table has one owning module. UUID v4 strings are the keys and never change. Instants are UTC; wall-clock values are `LocalDateTime` plus an IANA `zoneId`. Never store a wall-clock time without its zone.

**Why.** A stable key survives backup and restore; a local time without a zone is ambiguous.

**Check.** schema review and tests.

**Rule.** Source data is mutable; derived data is rebuildable. `Item`, `Reminder`, `RecurrenceRule` and `Preferences` are source. Occurrence state, the next regular date, the notification schedule and the backup document are derived. Multi-table writes run in one Room transaction. Only the owning module writes its table.

**Why.** One writer and one transaction prevent half-written state.

**Check.** integration tests and review.

**Rule.** Migrations are numbered from `1`; a published migration is never edited. Each migration is registered as additive (`MIGRATIONS`) or destructive (`DESTRUCTIVE_MIGRATIONS`) in `RiffsDatabase`. A destructive migration exports a backup and asks for confirmation first; if the export fails or is cancelled, the migration does not run. Every migration is tested against an anonymised database.

**Why.** A released migration is history; editing it corrupts every installed copy.

**Check.** migration tests and review.

**Rule.** Room exports its schema (`exportSchema = true`) to a versioned `schemas/` directory. Every migration is tested with `room-testing` against an anonymised database. `fallbackToDestructiveMigration` is forbidden; a destructive migration follows the export-and-confirm flow in [`data-model.md`](./data-model.md) §5.

**Why.** A schema reviewed as code is a contract; a silent destructive fallback destroys the data the product exists to keep.

**Check.** `make test` (migration tests), `make lint` (detekt forbids `fallbackToDestructiveMigration`) and review.

## 3. Public interfaces

**Rule.** The only public contract is the backup file. Write [`api/backup.schema.json`](../api/backup.schema.json) first, then [`api.md`](./api.md). JSON is UTF-8; instants are RFC 3339 UTC; wall-clock values are local ISO plus `zoneId`; IDs are UUID strings.

**Why.** A contract written before the implementation is the only one that can be reviewed.

**Check.** `make schema-check` and review.

**Rule.** Error codes are stable and documented in [`api.md`](./api.md); the UI maps each code to a `ui-copy.md` key. Additive optional fields stay in the same `schemaVersion`; the reader ignores unknown fields at every object level ([ADR 0011](./adr/0011-additive-backup-fields.md)). Removing, renaming, retyping or changing meaning raises it. An unknown version is rejected.

**Why.** A reader never guesses compatibility.

**Check.** schema check and review.

**Rule.** Export and import are idempotent. Export fails without a partial file above 5 MiB; import validates the schema and the semantic state before replacing anything, in one transaction.

**Why.** The user's own backup must always be restorable.

**Check.** round-trip and invalid-file tests.

## 4. Interface

**Rule.** Tokens and components live in [`design-brief.md`](./design-brief.md); no hard-coded colour, spacing or type on a screen. Strings live in [`ui-copy.md`](./ui-copy.md) and in string resources; the UX uses illustrative text only. `SCR-*` identifiers live only in [`ux-specification.md`](./ux-specification.md).

**Why.** One owner per subject; a screen cannot drift from the design system or the copy.

**Check.** Android lint, `docs-check` and review.

**Rule.** Accessibility is part of the component: 48 dp targets, 4.5:1 contrast, TalkBack labels, text at 200%, and no meaning conveyed by colour alone.

**Why.** Accessibility added later is a rewrite.

**Check.** Android lint, accessibility scan and review.

## 5. Git and review

**Rule.** Conventional commits, scoped to the module: `feat(items): ...`, `fix(reminders): ...`. One short branch per issue; `main` is always publishable; squash merge. The pull request title becomes the squash commit and is validated in CI; the body follows the template and carries the evidence for each "Done when" line.

**Why.** History stays searchable and the merge message stays true.

**Check.** CI title check, PR template and review.

**Rule.** One issue is one short branch and one pull request, limited to the module or issue in scope. Keep the diff at or below roughly **400 changed lines**; a larger pull request is split or justified in the body and needs the full checklist.

**Why.** A blind review of a small diff catches defects that a large one hides.

**Check.** review and the pull request template.

**Rule.** Line endings and binary diffs are declared in `.gitattributes` at the repository root (`* text=auto eol=lf`, explicit text types and binary types). Do not rely on a developer's local `core.autocrlf`.

**Why.** One normalisation rule keeps diffs honest across machines and tools.

**Check.** `git check-attr` and review.

**Rule.** Review is blind: the reviewer sees the diff, the issue and the tests, not the reasoning of the author. At most two issues are active at once. No secrets, personal data, real exports or generated files enter the repository.

**Why.** Blind review catches what the author rationalised away.

**Check.** review and the security checklist.

## 6. Documentation

**Rule.** Present tense, timeless: no status lines, decision dates or revision history, except the ADR status field (`Status`/`Estado`) and `CHANGELOG.md`. One source per subject; link to the owner. The owner map is in [`traceability.md`](./traceability.md).

**Why.** A document that records its own history becomes false the next day.

**Check.** `docs-check` and review.

**Rule.** Identifiers are stable, unique and never reused. A new term enters [`CONTEXT.md`](../CONTEXT.md) before any other file. A decision that is hard to reverse, surprising without context and a real trade-off earns an ADR.

**Why.** Traceability depends on identifiers that never change meaning.

**Check.** `docs-check` and review.

**Rule.** Unconfirmed facts are marked "unverified" with how to verify them; examples use synthetic data. English is canonical; the Portuguese mirror changes in the same pull request. Public documents never link to local-only documents, and every public document has a working language switch.

**Why.** A translation that lags becomes a second, conflicting source; a broken language switch is a dead end.

**Check.** `docs-check` and review.

## 7. Enforcement

| Area | Rule | Check | Automated |
|---|---|---|---|
| Formatting | Kotlin/editorconfig style | `make lint` (Spotless/ktlint) | Yes |
| Static analysis | Detekt rules, `GlobalScope`, `!!` | `make lint` | Yes |
| Android | Hard-coded strings, accessibility, manifest | `make lint` (Android Lint) | Yes |
| Docs | FILL, links, public/local, pairs, language switch | `make docs-check` | Yes |
| Contract | Backup schema and example | `make schema-check` | Yes |
| Tests | Unit and integration | `make test` | Yes |
| Device | Instrumented and migration tests | `make connected-test` | Device |
| One writer per table | Ownership and transactions | Integration test + review | Partial |
| No personal data in logs | IDs and codes only | Review + security checklist | No |
| Naming and visibility | Naming table (§1.18), glossary names, internal by default | detekt/ktlint + review | Partial |
| Licence header | SPDX AGPL in every Kotlin file | `make lint` (Spotless) | Yes |
| ADR required | Hard-to-reverse decision | Review | No |
| Dependency audit | Version catalog, licences | Release checklist | No |
| Dependency updates | Dependabot, `dependency-review`, checksums, CodeQL | CI | Yes |
| Build | Wrapper, toolchain, version catalog, `versionCode` | `make build` + review | Partial |
| Quality gates | Kotlin warnings, Android Lint, detekt, Spotless | `make lint` | Yes |
| Room schema | `exportSchema`, `schemas/` and migration tests | `make test` + review | Yes |
| Auto-backup | `allowBackup` and extraction rules | Manifest test + review | Partial |
| Release build | R8, mapping, signing, SBOM | Release checklist | No |
| Secrets | No secret in the tree or history | `make secrets` (gitleaks) and CI | Yes |
| Logging seam | `Logger` only; no `println`/`Log` | detekt `ForbiddenMethodCall` | Yes |
| Architecture boundaries | No `android.*` in the domain; no undeclared package dependency | Architecture test (Konsist) or detekt import rule | Yes |
| Translation meaning | PT mirror says the same | Review | No |

## 8. Definition of Done and coverage

### 8.1 Definition of Done

A change is done when:

- every "Done when" line of the PRD is verified by a test or a recorded check;
- `make check` passes;
- the document that owns the change is updated, including the Portuguese mirror;
- a hard-to-reverse decision has an ADR; otherwise the pull request says why not;
- no secret, personal data or real export is included;
- the pull request lists the evidence for each criterion and fills in the template.

**Why.** "Done" is a claim with proof, not an opinion; the checklist makes the claim checkable.

**Check.** review and `make check`.

### 8.2 Coverage

**Rule.** Line coverage is measured with **Kover** and is at least **80% in the domain modules**. Compose UI, generated code and adapters are excluded. `make test` generates the report and runs `koverVerifyDebug`; a result below 80% fails the build.

**Why.** The domain holds the recurrence and backup rules where a quiet regression costs the most.

**Check.** the Kover report from `make test`; a result below the threshold fails the build.

## 9. Changing these rules

A convention changes by pull request. If the change is hard to reverse, surprising without context and a real trade-off, it also gets an ADR. Update this file and [`pt/conventions.md`](./pt/conventions.md) in the same pull request; `make docs-check` must pass.
