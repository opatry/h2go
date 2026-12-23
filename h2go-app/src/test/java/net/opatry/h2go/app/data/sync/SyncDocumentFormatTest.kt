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
import net.opatry.h2go.sync.domain.SyncedDay
import net.opatry.h2go.sync.domain.SyncedGlass
import net.opatry.h2go.sync.domain.SyncedSettings
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.CsvSource
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant

/**
 * The documents as released versions wrote them. Never edit those of an earlier version to make a test pass: accounts
 * still hold them. The rules are in `firebase/FORMAT.md`.
 */
class SyncDocumentFormatTest {
    private val date = LocalDate(2026, 12, 21)

    private val dayV1 = mapOf(
        "schemaVersion" to 1L,
        "target" to 2000L,
        "unit" to "Milliliter",
        "targetUpdatedAt" to 10L,
        "glasses" to mapOf(
            "glass-1" to mapOf(
                "volume" to 250L,
                "unit" to "Milliliter",
                "loggedAt" to 20L,
                "isRemoved" to true,
                "updatedAt" to 21L,
            ),
        ),
    )
    private val day = SyncedDay(
        date = date,
        target = 2000,
        unit = VolumeUnit.Milliliter,
        targetUpdatedAt = Instant.fromEpochMilliseconds(10),
        glasses = listOf(
            SyncedGlass(
                id = "glass-1",
                volume = 250,
                unit = VolumeUnit.Milliliter,
                loggedAt = Instant.fromEpochMilliseconds(20),
                isRemoved = true,
                updatedAt = Instant.fromEpochMilliseconds(21),
            ),
        ),
    )

    private val settingsV1 = mapOf(
        "schemaVersion" to 1L,
        "dailyTarget" to 2500L,
        "glassVolume" to 330L,
        "volumeUnit" to "Milliliter",
        "areNotificationsEnabled" to true,
        "notificationsFrequencyMinutes" to 90L,
        "reminderStartHour" to 9L,
        "reminderEndHour" to 21L,
        "themeMode" to "Dark",
        "updatedAt" to 40L,
    )
    private val settings = SyncedSettings(
        preferences = UserPreferences(
            dailyTarget = 2500,
            glassVolume = 330,
            volumeUnit = VolumeUnit.Milliliter,
            areNotificationsEnabled = true,
            notificationsFrequency = 90.minutes,
            reminderWindow = ReminderWindow(startHour = 9, endHour = 21),
            themeMode = ThemeMode.Dark,
        ),
        updatedAt = Instant.fromEpochMilliseconds(40),
    )

    @Test
    fun `given a day of version 1, when decoding, then it is read`() {
        // When
        val decoded = SyncDocumentCodec.decodeDay(date, dayV1)

        // Then
        assertThat(decoded).isEqualTo(day)
    }

    @Test
    fun `given settings of version 1, when decoding, then they are read`() {
        // When
        val decoded = SyncDocumentCodec.decodeSettings(settingsV1)

        // Then
        assertThat(decoded).isEqualTo(settings)
    }

    @Test
    fun `given the current version, when encoding, then the documents are the released ones`() {
        // When
        val encodedDay = SyncDocumentCodec.encodeDay(day)
        val encodedSettings = SyncDocumentCodec.encodeSettings(settings)

        // Then
        assertThat(encodedDay).isEqualTo(dayV1)
        assertThat(encodedSettings).isEqualTo(settingsV1)
    }

    @ParameterizedTest
    @CsvSource("Milliliter, Milliliter", "Oz, Oz")
    fun `given a unit of version 1, when decoding, then it is known`(name: String, expected: VolumeUnit) {
        // When
        val decoded = SyncDocumentCodec.decodeDay(date, dayV1 + ("unit" to name))

        // Then
        assertThat(decoded.unit).isEqualTo(expected)
    }

    @ParameterizedTest
    @CsvSource("System, System", "Light, Light", "Dark, Dark")
    fun `given a theme of version 1, when decoding, then it is known`(name: String, expected: ThemeMode) {
        // When
        val decoded = SyncDocumentCodec.decodeSettings(settingsV1 + ("themeMode" to name))

        // Then
        assertThat(decoded.preferences.themeMode).isEqualTo(expected)
    }
}
