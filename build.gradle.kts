// SPDX-License-Identifier: AGPL-3.0-or-later

// Plugins are declared here and applied where they are used. Quality plugins
// (Spotless, detekt) are applied by the quality-gates task; the versions stay in the catalog.
plugins {
    alias(libs.plugins.android.application) apply false
    alias(libs.plugins.kotlin.compose) apply false
    alias(libs.plugins.kotlin.serialization) apply false
    alias(libs.plugins.ksp) apply false
    alias(libs.plugins.detekt) apply false
    alias(libs.plugins.spotless) apply false
}
