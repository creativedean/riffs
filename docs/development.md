# Development

> [Português](pt/development.md)


How to run, build, test and debug Riffs on a clean machine.

## Requirements

- JDK 17 or newer, compatible with the Gradle toolchain.
- Android Studio, latest stable version.
- Android SDK with the current `targetSdk` platform and the build tools.
- A device or emulator with API 26 or newer.
- `adb` on the path.
- Python 3 with `jsonschema` to validate the backup contract: `python3 -m pip install -r scripts/requirements.txt`.
- `gitleaks` on the path for `make secrets`.
- No environment variables and no secrets.

The Gradle wrapper is versioned and pins Gradle with its checksum; AGP, Kotlin, KSP and library versions live in `gradle/libs.versions.toml`. The project is one `:app` module with the packages in [`ARCHITECTURE.md`](./ARCHITECTURE.md); the manifest disables Android auto-backup and `data_extraction_rules.xml` excludes every domain. The quality gates are real failing checks, with no baseline: Kotlin compiles with `allWarningsAsErrors`; Android Lint runs with `warningsAsErrors`, `abortOnError` and `checkReleaseBuilds`; detekt reads `config/detekt/detekt.yml` and runs with type resolution (`detektMain`, `detektTest`), so `!!`, `println` and `System.out` fail; Spotless runs ktlint from `.editorconfig` and requires the SPDX header in every Kotlin source file. ktlint and detekt accept PascalCase names for `@Composable` functions, and detekt does not report `@Preview` functions as unused. `make fmt` applies the formatting; `make lint` verifies it and runs the static analysis; `make check` runs docs, backup schema, secret scan, format, lint and unit tests. `make test` also runs the Konsist architecture test and verifies at least 80% line coverage in the domain packages with Kover; Compose UI, generated code and adapters are excluded. `explicitApi()` stays deferred while the project is the single `:app` module.

## First run

```sh
git clone <repository>
cd riffs
./gradlew assembleDebug
./gradlew installDebug
```

Open the project in Android Studio and run the `app` configuration on a device or emulator. The app opens on the first-run welcome when there is no data; otherwise it opens on the reminder list.

If the SDK is not found, create `local.properties` with `sdk.dir=/path/to/Android/sdk`. That file is ignored and never committed.

## Day-to-day commands

| Command | Does |
|---|---|
| `make check` | Docs, backup schema, format check, lint and tests; run before every commit |
| `make test` | Unit and integration tests, architecture test and coverage threshold |
| `make lint` | Format check, detekt and Android lint |
| `make secrets` | Scan the working tree with gitleaks |
| `make fmt` | Apply formatting |
| `make run` | Build and install the debug app on the connected device |
| `make build` | Build the debug APK |
| `./gradlew connectedDebugAndroidTest` | Instrumented tests on a device |

## Release and supply chain

Release hardening — R8, mapping, signing, SBOM and dependency verification — moves to 0.4.0 with the first release. The 0.1.0 milestone delivers the build, the quality gates and Room only.

- `./gradlew assembleRelease` builds the minified release with resource shrinking. Keep rules for Room and `kotlinx.serialization` live in `proguard-rules.pro`.
- The signing key never enters the repository. The maintainer keeps `keystore.properties` locally (ignored) and guards the mapping file outside the tree; a release archives the `mapping.txt` privately so stack traces stay readable.
- `versionName` is SemVer and `versionCode` is `major × 10000 + minor × 100 + patch`; the release checklist verifies both.
- Dependency verification uses the committed `gradle/verification-metadata.xml`. After a reviewed dependency change, refresh it with `./gradlew --write-verification-metadata sha256 help`.
- `./gradlew cyclonedxBom` produces the release SBOM once the CycloneDX plugin is added with the release work in 0.4.0. The SBOM is attached to the release, not committed.

## Debugging

- **Logs:** filter Logcat by the `Riffs` tag. Logs carry IDs and error codes, never URLs, titles or notes.
- **Database:** use Android Studio's App Inspection / Database Inspector on a debug build.
- **Alarms:** `adb shell dumpsys alarm | grep io.github.creativedean.riffs` shows the scheduled alarms and their windows.
- **Doze:** `adb shell dumpsys deviceidle force-idle` and `adb shell dumpsys deviceidle unforce` reproduce delayed delivery.
- **Permissions:** `adb shell pm revoke io.github.creativedean.riffs android.permission.POST_NOTIFICATIONS` reproduces the denied state.
- **Time zone and clock:** change them in the emulator settings; do not depend on the machine clock.
- **Backup:** export to a local file, edit a copy and import it into a disposable install.

## HTML prototype

The interface prototype is a single file, `riffs-app.html`, kept outside the repository in the Open Design project folder: `~/Library/Application Support/Open Design/namespaces/release-stable/data/projects/75ea496d-8e8d-4c35-a036-cf134b4e2be9/`. It is the visual reference for `docs/design-brief.md`; the documents win where they differ.

- **Before a large change**, copy it into `versoes/` in that folder as `riffs-app.antes-<change>.html` and add one line to `LEIA-ME.md` there.
- **Before changing a behaviour**, find its `D-` row in `docs/prd.md` section 18; a closed decision is the maintainer's to change.
- **Verify** the script with `node --check` on the extracted `<script>`. Visual checks so far ran in desktop headless Chrome, not on an emulator or device.

## Local data

Real data lives in an ignored folder (`temp/`) or in the app sandbox. It is never committed. The repository fixtures are anonymised; the URLs point to `example.com`.
