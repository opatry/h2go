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

package net.opatry.h2go.preference.domain

import org.assertj.core.api.Assertions.assertThat
import org.assertj.core.api.Assertions.within
import org.junit.jupiter.api.Test
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.CsvSource
import kotlin.time.Duration.Companion.hours

class VolumeUnitTest {

    @ParameterizedTest(name = "given {0} region, then should default to {1}")
    @CsvSource("US,Oz", "LR,Oz", "MM,Oz", "FR,Milliliter", "de,Milliliter")
    fun `given a country, then should default to the unit people there expect`(
        countryCode: String,
        expected: VolumeUnit
    ) {
        // Given / When
        val result = VolumeUnit.forCountry(countryCode)

        // Then
        assertThat(result).isEqualTo(expected)
    }

    @Test
    fun `given daily target at its upper bound, when stepping up, then should stay at the bound`() {
        // Given
        val unit = VolumeUnit.Milliliter

        // When
        val result = unit.stepDailyTarget(unit.dailyTargetRange.last, 1)

        // Then
        assertThat(result).isEqualTo(unit.dailyTargetRange.last)
    }

    @Test
    fun `given glass volume off its step, when stepping, then should land on the next step`() {
        // Given
        val unit = VolumeUnit.Milliliter

        // When
        val result = unit.stepGlassVolume(240, 1)

        // Then
        assertThat(result).isEqualTo(300)
    }

    @Test
    fun `given preferences in milliliters, when switching to ounces, then should convert and snap to ounce steps`() {
        // Given
        val preferences = UserPreferences(
            dailyTarget = 1500,
            glassVolume = 330,
            volumeUnit = VolumeUnit.Milliliter,
            areNotificationsEnabled = false,
            notificationsFrequency = 2.hours,
        )

        // When
        val result = preferences.withVolumeUnit(VolumeUnit.Oz)

        // Then
        assertThat(result.volumeUnit).isEqualTo(VolumeUnit.Oz)
        assertThat(result.dailyTarget).isEqualTo(52)
        assertThat(result.glassVolume).isEqualTo(11)
    }

    @Test
    fun `given preferences in ounces, when switching back to milliliters, then should convert to milliliter steps`() {
        // Given
        val preferences = UserPreferences(
            dailyTarget = 64,
            glassVolume = 8,
            volumeUnit = VolumeUnit.Oz,
            areNotificationsEnabled = true,
            notificationsFrequency = 3.hours,
        )

        // When
        val result = preferences.withVolumeUnit(VolumeUnit.Milliliter)

        // Then
        assertThat(result.dailyTarget).isEqualTo(2000)
        assertThat(result.glassVolume).isEqualTo(250)
        assertThat(result.notificationsFrequency).isEqualTo(3.hours)
    }

    @ParameterizedTest(name = "given {0} {1}, when converting to {2}, then should be {3}")
    @CsvSource(
        "8,Oz,Milliliter,236.588",
        "250,Milliliter,Oz,8.45351",
        "250,Milliliter,Milliliter,250",
        "8,Oz,Oz,8",
    )
    fun `given a volume, when converting it, then should not round it`(
        volume: Int,
        from: VolumeUnit,
        to: VolumeUnit,
        expected: Double,
    ) {
        // When
        val result = from.convert(volume, to)

        // Then
        assertThat(result).isCloseTo(expected, within(0.0001))
    }

    @Test
    fun `given the same unit, when switching to it, then should return the same preferences`() {
        // Given
        val preferences = UserPreferences(
            dailyTarget = 2000,
            glassVolume = 250,
            volumeUnit = VolumeUnit.Milliliter,
            areNotificationsEnabled = false,
            notificationsFrequency = 2.hours,
        )

        // When
        val result = preferences.withVolumeUnit(VolumeUnit.Milliliter)

        // Then
        assertThat(result).isEqualTo(preferences)
    }
}
