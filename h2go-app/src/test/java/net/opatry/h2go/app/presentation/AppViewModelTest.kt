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

package net.opatry.h2go.app.presentation

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import net.opatry.h2go.preference.domain.ObserveUserPreferencesUseCase
import net.opatry.h2go.preference.domain.ThemeMode
import net.opatry.h2go.preference.domain.UserPreferences
import net.opatry.h2go.preference.domain.UserPreferencesRepository
import net.opatry.h2go.preference.domain.VolumeUnit
import net.opatry.test.util.MainDispatcherExtension
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.ExtendWith
import kotlin.time.Duration.Companion.hours

@OptIn(ExperimentalCoroutinesApi::class)
@ExtendWith(MainDispatcherExtension::class)
class AppViewModelTest {

    private class StubUserPreferencesRepository(
        initial: UserPreferences?,
    ) : UserPreferencesRepository {
        val preferences = MutableStateFlow(initial)
        override fun getUserPreferences() = preferences
        override suspend fun updateUserPreferences(preferences: UserPreferences) {
            this.preferences.value = preferences
        }
        override suspend fun resetUserPreferences(defaultValue: UserPreferences) {
            preferences.value = defaultValue
        }
    }

    @Test
    fun `given no preferences yet, when loading theme, then should keep the system theme`() = runTest {
        // Given
        val viewModel = AppViewModel(ObserveUserPreferencesUseCase(StubUserPreferencesRepository(null)))

        // When
        viewModel.loadTheme()
        advanceUntilIdle()

        // Then
        assertThat(viewModel.themeMode.first()).isEqualTo(ThemeMode.System)
    }

    @Test
    fun `given stored dark theme, when loading theme, then should expose the dark theme`() = runTest {
        // Given
        val repository = StubUserPreferencesRepository(
            UserPreferences(
                dailyTarget = 2000,
                glassVolume = 250,
                volumeUnit = VolumeUnit.Milliliter,
                areNotificationsEnabled = false,
                notificationsFrequency = 2.hours,
                themeMode = ThemeMode.Dark,
            ),
        )
        val viewModel = AppViewModel(ObserveUserPreferencesUseCase(repository))

        // When
        viewModel.loadTheme()
        advanceUntilIdle()

        // Then
        assertThat(viewModel.themeMode.first()).isEqualTo(ThemeMode.Dark)
    }

    @Test
    fun `given theme already followed, when loading again, then should keep the stored theme`() = runTest {
        // Given
        val repository = StubUserPreferencesRepository(
            UserPreferences(
                dailyTarget = 2000,
                glassVolume = 250,
                volumeUnit = VolumeUnit.Milliliter,
                areNotificationsEnabled = false,
                notificationsFrequency = 2.hours,
                themeMode = ThemeMode.Light,
            ),
        )
        val viewModel = AppViewModel(ObserveUserPreferencesUseCase(repository))
        viewModel.loadTheme()
        advanceUntilIdle()

        // When
        viewModel.loadTheme()
        advanceUntilIdle()

        // Then
        assertThat(viewModel.themeMode.first()).isEqualTo(ThemeMode.Light)
    }
}
