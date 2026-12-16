// SPDX-License-Identifier: AGPL-3.0-or-later

// Plugins are declared here and applied where they are used; the versions stay in the catalog.
plugins {
    alias(libs.plugins.android.application) apply false
    alias(libs.plugins.kotlin.compose) apply false
    alias(libs.plugins.kotlin.serialization) apply false
    alias(libs.plugins.ksp) apply false
    alias(libs.plugins.androidx.room) apply false
    alias(libs.plugins.detekt) apply false
    alias(libs.plugins.kover) apply false
    alias(libs.plugins.spotless)
}

// Build scripts are formatted with ktlint; Kotlin sources also need the SPDX header
// (conventions.md §1.8). ktlint reads its rules from .editorconfig.
val spdxHeader = "// SPDX-License-Identifier: AGPL-3.0-or-later\n\n"

spotless {
    kotlinGradle {
        target("*.gradle.kts", "*/*.gradle.kts")
        ktlint()
    }
    kotlin {
        target("*/src/**/*.kt")
        // Composables are PascalCase nouns (conventions.md §1.18); everything else keeps the default rule.
        ktlint().editorConfigOverride(
            mapOf(
                "ktlint_code_style" to "ktlint_official",
                "ktlint_function_naming_ignore_when_annotated_with" to "Composable",
            ),
        )
        licenseHeader(spdxHeader, "package ")
    }
}
