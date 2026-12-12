# Project process

> [Português](pt/process.md)


How Riffs is contributed to, versioned, built, released and supported. See also [`ARCHITECTURE.md`](./ARCHITECTURE.md), [`security.md`](./security.md) and [`spec.md`](./spec.md).

## 1. Contributions and governance

- **Licence:** `AGPL-3.0-or-later`; see `LICENSE` and [ADR 0008](./adr/0008-agpl-licence.md). The MVP is personal and is not published.
- **Sign-off:** none. The maintainer writes and approves the changes.
- **Project files:** `README.md`, `LICENSE`, `CONTRIBUTING.md`, `SECURITY.md`, `GOVERNANCE.md`, `CHANGELOG.md`, issue and pull request templates. [`PRIVACY.md`](../PRIVACY.md) is added before the first public distribution.
- **ADRs** record decisions that are hard to reverse, surprising without context and carry a real trade-off.
- **Dependencies** are declared only in the version catalog and follow [`conventions.md`](./conventions.md) §1.6; Dependabot proposes updates and `dependency-review` checks the licence allow-list. A release runs the licence audit.

## 2. Versions, commits and changelog

- **SemVer.** Versions stay in `0.x` until the MVP criteria in the PRD are met.
- **Each milestone ends in a version:**

| Version | Milestone | Done when |
|---|---|---|
| `0.1.0` | Skeleton | The app compiles, tests and installs; CI is green |
| `0.2.0` | Capture and persistence | Saving manually, listing, detailing, editing, deleting and duplicate warnings work and persist |
| `0.3.0` | Time and notifications | Daily/weekly recurrence, postpone, complete and approximate delivery work |
| `0.4.0` | Share and export | The share intent and the JSON export work |
| `0.5.0` | MVP consolidation | All P0 criteria and the on-device tests pass |
| `0.6.0` | P1 consolidation | Import (replace), search, archive, suspension, monthly and custom recurrence, and notification actions |
| `1.0.0` | MVP and P1 met | The MVP criteria, P1 consolidation and the readiness gate are signed off; P2 and P3 follow after 1.0.0 |

- **Conventional commits**, validated in CI through the pull request title, which becomes the squash commit.
- **`CHANGELOG.md`** follows Keep a Changelog and is updated from the conventional commits at release time.
- **Compatibility promise:** `0.x` has no compatibility promise. The backup JSON keeps its `schemaVersion`; a breaking change requires a new version and an import path.
- **Migrations before import:** until import ships in 0.6.0, Room migrations are additive only. A destructive migration blocks the release; export is not a recovery path before import exists.

## 3. Branches and review

- `main` is always publishable and protected: CI must pass.
- Short branches named `<type>/<issue>-<slug>` in lowercase and hyphens (for example `feat/pao-123-naming-rules`), integrated by pull request with squash.
- One issue, one branch, one agent, one pull request.
- Keep the diff at or below roughly 400 changed lines; split a larger change or justify it in the pull request body.
- Review is blind: the reviewer sees the diff, the issue and the tests.
- Each pull request fills in the checklist.

## 4. Continuous integration and delivery

GitHub Actions runs on every pull request and on every push to `main`:

1. Checkout the repository.
2. The JDK required by the Gradle toolchain (17 or newer).
3. Gradle cache.
4. The `secrets` job scans for secrets with gitleaks in `.github/workflows/ci.yml`.
5. `dependency-review` checks new dependencies against the licence allow-list on every pull request.
6. CodeQL scans Kotlin.
7. `make check` (docs, backup schema, secret scan, format, lint and unit tests).

On a `v*` tag, the workflow runs the same `make check`. The signed APK is built locally by the maintainer, because the signing key never enters CI. The workflow fails if `make check` or the secret scan fails. Before the Gradle wrapper exists, the executable steps are `make docs-check schema-check`, plus the `secrets` and `dependency-review` jobs; CodeQL starts with the wrapper.

## 5. Releases

- A release starts at a `vX.Y.Z` tag on `main`, after the release checklist passes.
- The APK is signed with the maintainer's personal key; the key is never committed. `versionName` is SemVer and `versionCode` follows `major × 10000 + minor × 100 + patch`.
- R8 minifies and shrinks the release; the keep rules for Room and `kotlinx.serialization` are reviewed. The `mapping.txt` is archived privately so stack traces stay readable.
- The SBOM is generated with CycloneDX and attached to the release, not committed. The checklist records the licence audit, the signed APK hash and the privacy policy.
- The release manifest keeps Android auto-backup disabled; the explicit JSON export remains the recovery path.
- The release notes come from `CHANGELOG.md`.
- The artefact is installed directly; there is no store in the MVP.
- **Public distribution, when it happens:** GitHub Releases in the public repository, with the signed APK and the `vX.Y.Z` tag pointing to the corresponding source. `PRIVACY.md` is published before it; F-Droid or Google Play require a new decision.
- Rollback is reinstalling the previous APK and, if the schema changed, restoring the backup exported before the update when import is available; before import, the data is re-entered from that backup.

## 6. Support

Questions and defects go to the GitHub issues of the public repository. Support is best effort for the last release. Old `0.x` versions are not supported.

## 7. Working with agents

- One agent per issue, one short branch. At most 2 active issues.
- A reviewing agent sees only the diff, the issue and the tests.
- Approval of the "Done when" criteria and of the merge stays with the maintainer.
- Pull requests declare whether an AI tool helped.
