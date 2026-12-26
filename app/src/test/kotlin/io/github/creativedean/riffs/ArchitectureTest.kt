// SPDX-License-Identifier: AGPL-3.0-or-later

package io.github.creativedean.riffs

import com.google.common.truth.Truth.assertThat
import com.lemonappdev.konsist.api.Konsist
import com.lemonappdev.konsist.api.declaration.KoFileDeclaration
import org.junit.Test

class ArchitectureTest {
    private val production = Konsist.scopeFromProduction()
    private val appPackage = "io.github.creativedean.riffs"

    @Test
    fun domain_packages_do_not_import_android_types() {
        val violations =
            production.files
                .filter { it.moduleName() in DOMAIN_MODULES }
                .filterNot { it.name.startsWith(ANDROID_ADAPTER_PREFIX) }
                .flatMap { file ->
                    file.imports
                        .map { it.name }
                        .filter { it.startsWith("android.") }
                        .map { "${file.name} imports $it" }
                }

        assertThat(violations).isEmpty()
    }

    @Test
    fun domain_packages_depend_only_on_the_modules_they_own() {
        val violations =
            production.files
                .filter { it.moduleName() in ALLOWED_DEPENDENCIES }
                .flatMap { file ->
                    val origin = requireNotNull(file.moduleName())
                    file.imports
                        .map { it.name }
                        .filter { it.startsWith("$appPackage.") }
                        .map { it.removePrefix("$appPackage.") }
                        .filter { '.' in it }
                        .map { it.substringBefore('.') }
                        .filter { it != origin }
                        .filter { it !in ALLOWED_DEPENDENCIES.getValue(origin) }
                        .distinct()
                        .map { "$origin cannot depend on $it (${file.name})" }
                }.distinct()

        assertThat(violations).isEmpty()
    }

    private fun KoFileDeclaration.moduleName(): String? {
        val name = packagee?.name ?: return null
        return name.removePrefix(appPackage).removePrefix(".").substringBefore('.')
    }

    private companion object {
        const val ANDROID_ADAPTER_PREFIX = "Android"

        val DOMAIN_MODULES = setOf("capture", "items", "reminders", "recurrence", "backup", "preferences")

        val ALLOWED_DEPENDENCIES =
            mapOf(
                "capture" to setOf("reminders", "recurrence", "items", "database", "schedule"),
                "items" to setOf("database"),
                "reminders" to setOf("items", "recurrence", "database"),
                "recurrence" to emptySet(),
                "backup" to setOf("items", "reminders", "preferences", "schedule", "database"),
                "preferences" to setOf("database"),
                "schedule" to setOf("reminders", "notification"),
                "notification" to setOf("reminders"),
                "share" to setOf("capture", "ui", "notification"),
                "database" to setOf("items", "reminders", "preferences"),
            )
    }
}
