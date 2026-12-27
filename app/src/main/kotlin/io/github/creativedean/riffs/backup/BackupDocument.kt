// SPDX-License-Identifier: AGPL-3.0-or-later

package io.github.creativedean.riffs.backup

import kotlinx.serialization.Serializable

/**
 * The version 1 backup document (api/backup.schema.json). The wire model is deliberately separate
 * from the Room entities: it is the public contract and outlives any storage change.
 */
@Serializable
internal data class BackupDocument(
    val schemaVersion: Int,
    val exportedAt: String,
    val items: List<BackupItem>,
    val reminders: List<BackupReminder>,
    val recurrenceRules: List<BackupRecurrenceRule>,
    val preferences: BackupPreferences,
)

@Serializable
internal data class BackupItem(
    val id: String,
    val url: String,
    val title: String? = null,
    val contentType: String? = null,
    val notes: String? = null,
    val status: String,
    val createdAt: String,
    val updatedAt: String,
)

@Serializable
internal data class BackupReminder(
    val itemId: String,
    val ruleId: String? = null,
    val effectiveLocal: String? = null,
    val zoneId: String,
    val isPostponed: Boolean,
    val lastCompletedAt: String? = null,
    val createdAt: String,
    val updatedAt: String,
)

@Serializable
internal data class BackupRecurrenceRule(
    val id: String,
    val frequency: String,
    val interval: Int,
    val anchorLocalDate: String,
    val anchorLocalTime: String,
    val anchorDayOfMonth: Int? = null,
    val advancePolicy: String,
    val createdAt: String,
    val updatedAt: String,
)

@Serializable
internal data class BackupPreferences(
    val theme: String,
    val dateFormat: String,
    val defaultReminderTime: String,
    val updatedAt: String,
)
