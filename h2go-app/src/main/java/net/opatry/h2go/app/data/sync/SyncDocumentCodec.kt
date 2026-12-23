/*
 * Copyright (c) 2025 Olivier Patry
 *
 * Permission is hereby granted, free of charge, to any person obtaining
 * a copy of this software and associated documentation files (the "Software"),
 * to deal in the Software without restriction, including without limitation
 * the rights to use, copy, modify, merge, publish, distribute, sublicense,
 * and/or sell copies of the Software, and to permit persons to whom the Software
 * is furnished to do so, subject to the following conditions:
 *
 * The above copyright notice and this permission notice shall be included in
 * all copies or substantial portions of the Software.
 *
 * THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND,
 * EXPRESS OR IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES
 * OF MERCHANTABILITY, FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT.
 * IN NO EVENT SHALL THE AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY
 * CLAIM, DAMAGES OR OTHER LIABILITY, WHETHER IN AN ACTION OF CONTRACT,
 * TORT OR OTHERWISE, ARISING FROM, OUT OF OR IN CONNECTION WITH THE SOFTWARE
 * OR THE USE OR OTHER DEALINGS IN THE SOFTWARE.
 */

package net.opatry.h2go.app.data.sync

import kotlinx.datetime.LocalDate
import net.opatry.h2go.preference.domain.ReminderWindow
import net.opatry.h2go.preference.domain.ThemeMode
import net.opatry.h2go.preference.domain.UserPreferences
import net.opatry.h2go.preference.domain.VolumeUnit
import net.opatry.h2go.sync.domain.SyncException
import net.opatry.h2go.sync.domain.SyncedDay
import net.opatry.h2go.sync.domain.SyncedGlass
import net.opatry.h2go.sync.domain.SyncedSettings
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant

/**
 * Turns the synced day and settings into the documents of the remote, as plain maps, and back. Times are stored as
 * epoch milliseconds, and every document carries [SCHEMA_VERSION] so that an older app refuses a newer format.
 *
 * Decoding throws [IllegalArgumentException] for a malformed document, and [SyncException.FormatTooRecent] for a
 * document written by a newer format.
 *
 * Released versions read and write these documents: read `firebase/FORMAT.md` before changing anything here.
 */
internal object SyncDocumentCodec {
    const val SCHEMA_VERSION = 1
    const val SCHEMA_FIELD = "schemaVersion"

    /** Server time of the last write of a document, set by the server on each commit. Its cursor is in microseconds. */
    const val SERVER_UPDATED_AT_FIELD = "serverUpdatedAt"

    private const val MICROS_PER_SECOND = 1_000_000L
    private const val NANOS_PER_MICRO = 1_000

    fun encodeDay(day: SyncedDay): Map<String, Any> = mapOf(
        SCHEMA_FIELD to SCHEMA_VERSION.toLong(),
        "target" to day.target.toLong(),
        "unit" to day.unit.name,
        "targetUpdatedAt" to day.targetUpdatedAt.toEpochMilliseconds(),
        "glasses" to day.glasses.associate { it.id to encodeGlass(it) },
    )

    fun decodeDay(date: LocalDate, data: Map<String, Any?>): SyncedDay {
        checkVersion(data)
        val glasses = (data.required("glasses") as? Map<*, *> ?: throw malformed("glasses"))
            .map { (id, glass) -> decodeGlass(id.toString(), glass) }
        return SyncedDay(
            date = date,
            target = data.long("target").toInt(),
            unit = VolumeUnit.valueOf(data.string("unit")),
            targetUpdatedAt = Instant.fromEpochMilliseconds(data.long("targetUpdatedAt")),
            glasses = glasses,
        )
    }

    fun encodeSettings(settings: SyncedSettings): Map<String, Any> {
        val preferences = settings.preferences
        return mapOf(
            SCHEMA_FIELD to SCHEMA_VERSION.toLong(),
            "dailyTarget" to preferences.dailyTarget.toLong(),
            "glassVolume" to preferences.glassVolume.toLong(),
            "volumeUnit" to preferences.volumeUnit.name,
            "areNotificationsEnabled" to preferences.areNotificationsEnabled,
            "notificationsFrequencyMinutes" to preferences.notificationsFrequency.inWholeMinutes,
            "reminderStartHour" to preferences.reminderWindow.startHour.toLong(),
            "reminderEndHour" to preferences.reminderWindow.endHour.toLong(),
            "themeMode" to preferences.themeMode.name,
            "updatedAt" to settings.updatedAt.toEpochMilliseconds(),
        )
    }

    fun decodeSettings(data: Map<String, Any?>): SyncedSettings {
        checkVersion(data)
        return SyncedSettings(
            preferences = UserPreferences(
                dailyTarget = data.long("dailyTarget").toInt(),
                glassVolume = data.long("glassVolume").toInt(),
                volumeUnit = VolumeUnit.valueOf(data.string("volumeUnit")),
                areNotificationsEnabled = data.bool("areNotificationsEnabled"),
                notificationsFrequency = data.long("notificationsFrequencyMinutes").minutes,
                reminderWindow = ReminderWindow(
                    startHour = data.long("reminderStartHour").toInt(),
                    endHour = data.long("reminderEndHour").toInt(),
                ),
                themeMode = ThemeMode.valueOf(data.string("themeMode")),
            ),
            updatedAt = Instant.fromEpochMilliseconds(data.long("updatedAt")),
        )
    }

    /** The cursor of a server time, in microseconds: the order of writes is kept, the precision of Firestore too. */
    fun cursorOf(seconds: Long, nanoseconds: Int): Long = seconds * MICROS_PER_SECOND + nanoseconds / NANOS_PER_MICRO

    /** The server time of a cursor, as seconds and nanoseconds, the form Firestore timestamps use. */
    fun cursorSeconds(cursor: Long): Long = cursor / MICROS_PER_SECOND

    fun cursorNanoseconds(cursor: Long): Int = (cursor % MICROS_PER_SECOND * NANOS_PER_MICRO).toInt()

    private fun encodeGlass(glass: SyncedGlass): Map<String, Any> = mapOf(
        "volume" to glass.volume.toLong(),
        "unit" to glass.unit.name,
        "loggedAt" to glass.loggedAt.toEpochMilliseconds(),
        "isRemoved" to glass.isRemoved,
        "updatedAt" to glass.updatedAt.toEpochMilliseconds(),
    )

    private fun decodeGlass(id: String, glass: Any?): SyncedGlass {
        val data = glass as? Map<*, *> ?: throw malformed("glasses")
        val fields = data.entries.associate { (key, value) -> key.toString() to value }
        return SyncedGlass(
            id = id,
            volume = fields.long("volume").toInt(),
            unit = VolumeUnit.valueOf(fields.string("unit")),
            loggedAt = Instant.fromEpochMilliseconds(fields.long("loggedAt")),
            isRemoved = fields.bool("isRemoved"),
            updatedAt = Instant.fromEpochMilliseconds(fields.long("updatedAt")),
        )
    }

    private fun checkVersion(data: Map<String, Any?>) {
        val version = data.long(SCHEMA_FIELD)
        if (version > SCHEMA_VERSION) throw SyncException.FormatTooRecent(version.toInt())
    }
}

private fun Map<String, Any?>.required(key: String): Any? = this[key] ?: throw malformed(key)

private fun Map<String, Any?>.long(key: String): Long = (required(key) as? Number ?: throw malformed(key)).toLong()

private fun Map<String, Any?>.string(key: String): String = required(key) as? String ?: throw malformed(key)

private fun Map<String, Any?>.bool(key: String): Boolean = required(key) as? Boolean ?: throw malformed(key)

private fun malformed(key: String) = IllegalArgumentException("Malformed sync document: $key")
