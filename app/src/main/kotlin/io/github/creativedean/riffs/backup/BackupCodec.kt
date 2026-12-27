// SPDX-License-Identifier: AGPL-3.0-or-later

package io.github.creativedean.riffs.backup

import kotlinx.serialization.json.Json
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.format.DateTimeFormatter

/**
 * Serialises the backup document and fixes the textual forms of the contract: instants in RFC 3339
 * UTC, wall-clock values in local ISO without offset (docs/api.md §1).
 */
internal object BackupCodec {
    const val SCHEMA_VERSION = 1

    private val LOCAL_DATE_TIME: DateTimeFormatter = DateTimeFormatter.ofPattern("uuuu-MM-dd'T'HH:mm:ss")
    private val LOCAL_TIME: DateTimeFormatter = DateTimeFormatter.ofPattern("HH:mm:ss")
    private val json =
        Json {
            prettyPrint = true
            encodeDefaults = true
            explicitNulls = true
            ignoreUnknownKeys = true
        }

    fun encode(document: BackupDocument): String = json.encodeToString(BackupDocument.serializer(), document)

    fun decode(text: String): BackupDocument = json.decodeFromString(BackupDocument.serializer(), text)

    fun instant(value: Instant): String = DateTimeFormatter.ISO_INSTANT.format(value)

    fun localDateTime(value: LocalDateTime): String = LOCAL_DATE_TIME.format(value)

    fun localDate(value: LocalDate): String = DateTimeFormatter.ISO_LOCAL_DATE.format(value)

    fun localTime(value: LocalTime): String = LOCAL_TIME.format(value)
}
