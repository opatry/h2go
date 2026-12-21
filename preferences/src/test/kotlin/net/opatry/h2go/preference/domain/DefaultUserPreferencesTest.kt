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
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.CsvSource
import kotlin.time.Duration.Companion.hours

class DefaultUserPreferencesTest {

    @ParameterizedTest(name = "given {0}, then should suggest {1} {3} a day by glasses of {2}")
    @CsvSource("FR,2000,250,Milliliter", "US,64,8,Oz")
    fun `given a country, then should suggest a target and a glass in its unit`(
        countryCode: String,
        dailyTarget: Int,
        glassVolume: Int,
        unit: VolumeUnit,
    ) {
        // When
        val preferences = defaultUserPreferences(countryCode)

        // Then
        assertThat(preferences).isEqualTo(
            UserPreferences(
                dailyTarget = dailyTarget,
                glassVolume = glassVolume,
                volumeUnit = unit,
                areNotificationsEnabled = false,
                notificationsFrequency = 2.hours,
            )
        )
    }
}
