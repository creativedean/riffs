// SPDX-License-Identifier: AGPL-3.0-or-later

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.ksp)
    alias(libs.plugins.androidx.room)
    alias(libs.plugins.detekt)
    alias(libs.plugins.kover)
}

// SemVer; versionCode = major * 10000 + minor * 100 + patch (0.1.0 -> 100).
val appVersion = "0.1.0"
val appVersionCode =
    appVersion.split(".").map { it.toInt() }.let { (major, minor, patch) ->
        major * 10_000 + minor * 100 + patch
    }

kotlin {
    jvmToolchain(17)
    compilerOptions {
        allWarningsAsErrors.set(true)
    }
}

android {
    namespace = "io.github.creativedean.riffs"
    compileSdk {
        version = release(37) { minorApiLevel = 1 }
    }

    defaultConfig {
        applicationId = "io.github.creativedean.riffs"
        minSdk = 26
        targetSdk = 37
        versionCode = appVersionCode
        versionName = appVersion
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
        }
    }

    // Robolectric reads the merged debug assets, so MigrationTestHelper finds the exported schemas on the JVM.
    // They ship in the debug build only; the release build never contains them.
    sourceSets
        .getByName("debug")
        .assets.directories
        .add(file("schemas").path)

    testOptions {
        unitTests.isIncludeAndroidResources = true
    }

    buildFeatures {
        compose = true
    }

    // Gates fail the build; there is no baseline and none may be added (conventions.md §1.8).
    lint {
        warningsAsErrors = true
        abortOnError = true
        checkReleaseBuilds = true
    }
}

// The exported Room schema is versioned and reviewed like code (data-model.md §5).
room {
    schemaDirectory("$projectDir/schemas")
}

detekt {
    buildUponDefaultConfig = true
    config.setFrom(rootProject.file("config/detekt/detekt.yml"))
}

// Line coverage of the domain packages only; Compose UI, generated code and adapters stay out (testing.md §7).
kover {
    reports {
        filters {
            includes {
                packages(
                    "io.github.creativedean.riffs.capture",
                    "io.github.creativedean.riffs.items",
                    "io.github.creativedean.riffs.reminders",
                    "io.github.creativedean.riffs.recurrence",
                    "io.github.creativedean.riffs.backup",
                    "io.github.creativedean.riffs.preferences",
                )
            }
            excludes {
                classes(
                    "io.github.creativedean.riffs.backup.AndroidFileGateway",
                    "*_Impl",
                )
                androidGeneratedClasses()
            }
        }
        verify {
            rule("domain line coverage") {
                minBound(80)
            }
        }
    }
}

dependencies {
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.kotlinx.coroutines.android)
    implementation(libs.kotlinx.serialization.json)
    implementation(libs.androidx.room.runtime)
    implementation(libs.androidx.room.ktx)
    ksp(libs.androidx.room.compiler)

    testImplementation(libs.junit)
    testImplementation(libs.truth)
    testImplementation(libs.konsist)
    testImplementation(libs.kotlinx.coroutines.test)
    testImplementation(libs.androidx.test.core)
    testImplementation(libs.androidx.test.ext.junit)
    testImplementation(libs.robolectric)
    testImplementation(platform(libs.androidx.compose.bom))
    testImplementation(libs.androidx.compose.ui.test.junit4)
    debugImplementation(libs.androidx.compose.ui.tooling)
    debugImplementation(libs.androidx.compose.ui.test.manifest)
    testImplementation(libs.androidx.room.testing)
}
