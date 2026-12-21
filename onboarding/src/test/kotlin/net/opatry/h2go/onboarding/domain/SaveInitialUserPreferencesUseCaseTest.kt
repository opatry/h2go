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

package net.opatry.h2go.onboarding.domain

import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import net.opatry.h2go.onboarding.fake.FakeUserPreferencesRepository
import net.opatry.h2go.onboarding.fake.aUserPreferences
import net.opatry.h2go.preference.domain.VolumeUnit
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.MethodSource
import kotlin.time.Duration
import kotlin.time.Duration.Companion.hours

class SaveInitialUserPreferencesUseCaseTest {

    data class PreferencesParam(
        val volumeUnit: VolumeUnit,
        val dailyTarget: Int,
        val glassVolume: Int,
        val areNotificationsEnabled: Boolean,
        val notificationsFrequency: Duration,
    )

    companion object {
        @JvmStatic
        fun preferenceParams() = arrayOf(
            PreferencesParam(
                volumeUnit = VolumeUnit.Milliliter,
                dailyTarget = 2000,
                glassVolume = 250,
                areNotificationsEnabled = true,
                notificationsFrequency = 2.hours,
            ),
            PreferencesParam(
                volumeUnit = VolumeUnit.Oz,
                dailyTarget = 68,
                glassVolume = 6,
                areNotificationsEnabled = false,
                notificationsFrequency = 4.hours,
            ),
        )
    }

    @ParameterizedTest(name = "given {0}, when saving user preferences, then should store matching preferences")
    @MethodSource("preferenceParams")
    fun saveUserPreferences(
        // Given
        givenParam: PreferencesParam,
    ) = runTest {
        val repository = FakeUserPreferencesRepository()
        val useCase = SaveInitialUserPreferencesUseCase(repository)

        // When
        useCase(
            volumeUnit = givenParam.volumeUnit,
            dailyTarget = givenParam.dailyTarget,
            glassVolume = givenParam.glassVolume,
            areNotificationsEnabled = givenParam.areNotificationsEnabled,
            notificationsFrequency = givenParam.notificationsFrequency,
        )

        // Then
        assertThat(repository.getUserPreferences().first()).isEqualTo(
            aUserPreferences(
                dailyTarget = givenParam.dailyTarget,
                glassVolume = givenParam.glassVolume,
                volumeUnit = givenParam.volumeUnit,
                areNotificationsEnabled = givenParam.areNotificationsEnabled,
                notificationsFrequency = givenParam.notificationsFrequency,
            )
        )
    }
}
