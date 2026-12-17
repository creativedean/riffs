# Stack entry points. Keep the names: agents and CI call them.
# Quality gates: Kotlin warnings as errors, Spotless/ktlint, detekt and Android Lint.

.PHONY: help docs-check schema-check secrets check test lint fmt build run connected-test

help:
	@grep -E '^[a-z-]+:' Makefile | cut -d: -f1

docs-check:      ## markers, broken links, required documents
	@sh scripts/docs-check.sh

schema-check:    ## validate the backup schema and the example document
	@python3 scripts/validate-backup-schema.py

secrets:         ## scan the working tree for committed secrets (needs gitleaks)
	@gitleaks detect --no-git -v

fmt:             ## apply formatting
	@./gradlew spotlessApply

lint:            ## format check, static analysis (with type resolution) and Android lint
	@./gradlew spotlessCheck detekt detektMain detektTest lint

test:            ## unit and integration tests with the coverage threshold
	@./gradlew testDebugUnitTest koverHtmlReportDebug koverVerifyDebug

connected-test:  ## instrumented tests on a connected device
	@./gradlew connectedDebugAndroidTest

build:           ## build the debug APK
	@./gradlew assembleDebug

run:             ## install and run the debug app
	@./gradlew installDebug

# The one command run before every commit.
check: docs-check schema-check secrets lint test
