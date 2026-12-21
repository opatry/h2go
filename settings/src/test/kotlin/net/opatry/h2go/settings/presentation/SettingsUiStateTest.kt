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

package net.opatry.h2go.settings.presentation

import net.opatry.h2go.designsystem.component.VolumeUnitChoice
import net.opatry.h2go.preference.domain.ThemeMode
import net.opatry.h2go.preference.domain.VolumeUnit
import net.opatry.h2go.settings.fake.aUserPreferences
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test

class SettingsUiStateTest {

    @Test
    fun `given ounces, when reading ready state, then should expose ounce unit and theme choice`() {
        // Given
        val state = SettingsUiState.Ready(
            preferences = aUserPreferences(volumeUnit = VolumeUnit.Oz, themeMode = ThemeMode.Dark),
            isReminderBlocked = false,
        )

        // When
        val volumeUnit = state.volumeUnit
        val isOunce = state.isOunce
        val themeChoice = state.themeChoice

        // Then
        assertThat(volumeUnit).isEqualTo(VolumeUnitChoice.Ounce)
        assertThat(isOunce).isTrue()
        assertThat(themeChoice).isEqualTo(ThemeChoice.Dark)
    }

    @Test
    fun `given milliliters, when reading ready state, then should expose milliliter unit`() {
        // Given
        val state = SettingsUiState.Ready(
            preferences = aUserPreferences(volumeUnit = VolumeUnit.Milliliter),
            isReminderBlocked = false,
        )

        // When
        val volumeUnit = state.volumeUnit

        // Then
        assertThat(volumeUnit).isEqualTo(VolumeUnitChoice.Milliliter)
    }

    @Test
    fun `given milliliters at the lower bounds, when reading ready state, then should only allow increasing`() {
        // Given
        val unit = VolumeUnit.Milliliter
        val state = SettingsUiState.Ready(
            preferences = aUserPreferences(
                dailyTarget = unit.dailyTargetRange.first,
                glassVolume = unit.glassVolumeRange.first,
                volumeUnit = unit,
            ),
            isReminderBlocked = false,
        )

        // When
        val results = listOf(
            state.canDecreaseDailyTarget,
            state.canIncreaseDailyTarget,
            state.canDecreaseGlassVolume,
            state.canIncreaseGlassVolume,
            state.isOunce,
        )

        // Then
        assertThat(results).containsExactly(false, true, false, true, false)
    }

    @Test
    fun `given ounces at the upper bounds, when reading ready state, then should only allow decreasing`() {
        // Given
        val unit = VolumeUnit.Oz
        val state = SettingsUiState.Ready(
            preferences = aUserPreferences(
                dailyTarget = unit.dailyTargetRange.last,
                glassVolume = unit.glassVolumeRange.last,
                volumeUnit = unit,
            ),
            isReminderBlocked = false,
        )

        // When
        val results = listOf(
            state.canDecreaseDailyTarget,
            state.canIncreaseDailyTarget,
            state.canDecreaseGlassVolume,
            state.canIncreaseGlassVolume,
        )

        // Then
        assertThat(results).containsExactly(true, false, true, false)
    }

    @Test
    fun `given any theme choice, when converting to domain and back, then should keep the same choice`() {
        // Given
        val choices = ThemeChoice.entries

        // When
        val roundTrip = choices.map { it.toDomain().toChoice() }

        // Then
        assertThat(roundTrip).containsExactlyElementsOf(choices)
    }

    @Test
    fun `given any volume unit choice, when converting to domain, then should keep the same unit`() {
        // Given
        val choices = VolumeUnitChoice.entries

        // When
        val domainUnits = choices.map { it.toDomain() }

        // Then
        assertThat(domainUnits).containsExactly(VolumeUnit.Milliliter, VolumeUnit.Oz)
    }
}
