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
import org.assertj.core.api.Assertions.assertThat
import org.assertj.core.api.Assertions.assertThatThrownBy
import org.junit.jupiter.api.Test
import kotlin.time.Duration.Companion.hours
import kotlin.time.Instant

class SyncDocumentCodecTest {
    private val date = LocalDate(2026, 12, 21)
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
                isRemoved = false,
                updatedAt = Instant.fromEpochMilliseconds(21),
            ),
            SyncedGlass(
                id = "glass-2",
                volume = 250,
                unit = VolumeUnit.Milliliter,
                loggedAt = Instant.fromEpochMilliseconds(30),
                isRemoved = true,
                updatedAt = Instant.fromEpochMilliseconds(31),
            ),
        ),
    )
    private val settings = SyncedSettings(
        preferences = UserPreferences(
            dailyTarget = 2500,
            glassVolume = 330,
            volumeUnit = VolumeUnit.Milliliter,
            areNotificationsEnabled = true,
            notificationsFrequency = 2.hours,
            reminderWindow = ReminderWindow(startHour = 9, endHour = 21),
            themeMode = ThemeMode.Dark,
        ),
        updatedAt = Instant.fromEpochMilliseconds(40),
    )

    @Test
    fun `given a day, when encoded and decoded, then it is unchanged`() {
        // When
        val decoded = SyncDocumentCodec.decodeDay(date, SyncDocumentCodec.encodeDay(day))

        // Then
        assertThat(decoded).isEqualTo(day)
    }

    @Test
    fun `given settings, when encoded and decoded, then they are unchanged`() {
        // When
        val decoded = SyncDocumentCodec.decodeSettings(SyncDocumentCodec.encodeSettings(settings))

        // Then
        assertThat(decoded).isEqualTo(settings)
    }

    @Test
    fun `given a document of a newer format, when decoding, then it is refused`() {
        // Given
        val document = SyncDocumentCodec.encodeDay(day) + (SyncDocumentCodec.SCHEMA_FIELD to 2L)

        // When / Then
        assertThatThrownBy { SyncDocumentCodec.decodeDay(date, document) }
            .isInstanceOf(SyncException.FormatTooRecent::class.java)
    }

    @Test
    fun `given a settings document of a newer format, when decoding, then it is refused`() {
        // Given
        val document = SyncDocumentCodec.encodeSettings(settings) + (SyncDocumentCodec.SCHEMA_FIELD to 2L)

        // When / Then
        assertThatThrownBy { SyncDocumentCodec.decodeSettings(document) }
            .isInstanceOf(SyncException.FormatTooRecent::class.java)
    }

    @Test
    fun `given a document without its target, when decoding, then it is malformed`() {
        // Given
        val document = SyncDocumentCodec.encodeDay(day) - "target"

        // When / Then
        assertThatThrownBy { SyncDocumentCodec.decodeDay(date, document) }
            .isInstanceOf(IllegalArgumentException::class.java)
    }

    @Test
    fun `given a glass without its volume, when decoding, then it is malformed`() {
        // Given
        val glasses = mapOf("glass-1" to (SyncDocumentCodec.encodeDay(day)["glasses"] as Map<*, *>)["glass-1"])
        val broken = mapOf("glass-1" to glasses["glass-1"] as Map<*, *> - "volume")
        val document = SyncDocumentCodec.encodeDay(day) + ("glasses" to broken)

        // When / Then
        assertThatThrownBy { SyncDocumentCodec.decodeDay(date, document) }
            .isInstanceOf(IllegalArgumentException::class.java)
    }

    @Test
    fun `given a server time, when converted to a cursor, then it keeps the microseconds`() {
        // When
        val cursor = SyncDocumentCodec.cursorOf(seconds = 12, nanoseconds = 345_678_999)

        // Then
        assertThat(cursor).isEqualTo(12_345_678L)
    }

    @Test
    fun `given a day without glasses, when decoding, then it is malformed`() {
        // Given
        val document = SyncDocumentCodec.encodeDay(day) - "glasses"

        // When / Then
        assertThatThrownBy { SyncDocumentCodec.decodeDay(date, document) }
            .isInstanceOf(IllegalArgumentException::class.java)
    }

    @Test
    fun `given a day whose glasses are not a map, when decoding, then it is malformed`() {
        // Given
        val document = SyncDocumentCodec.encodeDay(day) + ("glasses" to "none")

        // When / Then
        assertThatThrownBy { SyncDocumentCodec.decodeDay(date, document) }
            .isInstanceOf(IllegalArgumentException::class.java)
    }

    @Test
    fun `given a glass that is not a map, when decoding, then it is malformed`() {
        // Given
        val document = SyncDocumentCodec.encodeDay(day) + ("glasses" to mapOf("glass-1" to "250"))

        // When / Then
        assertThatThrownBy { SyncDocumentCodec.decodeDay(date, document) }
            .isInstanceOf(IllegalArgumentException::class.java)
    }

    @Test
    fun `given a day whose target is text, when decoding, then it is malformed`() {
        // Given
        val document = SyncDocumentCodec.encodeDay(day) + ("target" to "2000")

        // When / Then
        assertThatThrownBy { SyncDocumentCodec.decodeDay(date, document) }
            .isInstanceOf(IllegalArgumentException::class.java)
    }

    @Test
    fun `given settings whose flag is a number, when decoding, then it is malformed`() {
        // Given
        val document = SyncDocumentCodec.encodeSettings(settings) + ("areNotificationsEnabled" to 1L)

        // When / Then
        assertThatThrownBy { SyncDocumentCodec.decodeSettings(document) }
            .isInstanceOf(IllegalArgumentException::class.java)
    }

    @Test
    fun `given settings without their theme, when decoding, then it is malformed`() {
        // Given
        val document = SyncDocumentCodec.encodeSettings(settings) - "themeMode"

        // When / Then
        assertThatThrownBy { SyncDocumentCodec.decodeSettings(document) }
            .isInstanceOf(IllegalArgumentException::class.java)
    }

    @Test
    fun `given a cursor, when split into a server time, then it rebuilds the same cursor`() {
        // Given
        val cursor = 12_345_678L

        // When
        val rebuilt = SyncDocumentCodec.cursorOf(
            seconds = SyncDocumentCodec.cursorSeconds(cursor),
            nanoseconds = SyncDocumentCodec.cursorNanoseconds(cursor),
        )

        // Then
        assertThat(rebuilt).isEqualTo(cursor)
    }

    @Test
    fun `given a day whose unit is a number, when decoding, then it is malformed`() {
        // Given
        val document = SyncDocumentCodec.encodeDay(day) + ("unit" to 1L)

        // When / Then
        assertThatThrownBy { SyncDocumentCodec.decodeDay(date, document) }
            .isInstanceOf(IllegalArgumentException::class.java)
    }
}
