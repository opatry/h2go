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

package net.opatry.h2go.onboarding.presentation

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import net.opatry.h2go.designsystem.component.VolumeUnitChoice
import net.opatry.h2go.diagnostics.AnalyticsEvent
import net.opatry.h2go.onboarding.domain.RecordOnboardingCompletedUseCase
import net.opatry.h2go.onboarding.domain.SaveInitialUserPreferencesUseCase
import net.opatry.h2go.onboarding.fake.FakeUserPreferencesRepository
import net.opatry.h2go.onboarding.fake.aUserPreferences
import net.opatry.h2go.preference.domain.ReminderWindow
import net.opatry.h2go.preference.domain.VolumeUnit
import net.opatry.test.util.InMemoryAnalyticsMarks
import net.opatry.test.util.MainDispatcherExtension
import net.opatry.test.util.RecordingAnalytics
import net.opatry.test.util.RecordingAppLogger
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.ExtendWith
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.Arguments
import org.junit.jupiter.params.provider.MethodSource
import kotlin.time.Clock
import kotlin.time.Duration.Companion.hours
import kotlin.time.Instant

@OptIn(ExperimentalCoroutinesApi::class)
@ExtendWith(MainDispatcherExtension::class)
class PreferencesViewModelTest {

    companion object {
        @JvmStatic
        fun saveErrorTestCases() = arrayOf(
            RuntimeException() to null,
            IllegalArgumentException("Some error") to "Some error",
        ).map { (givenException, expectedMessage) ->
            Arguments.of(givenException, expectedMessage)
        }
    }

    private val logger = RecordingAppLogger()
    private val analytics = RecordingAnalytics()
    private val marks = InMemoryAnalyticsMarks()
    private val clock = object : Clock {
        override fun now() = Instant.parse("2026-12-21T10:00:00Z")
    }

    private fun createViewModel(repository: FakeUserPreferencesRepository) = PreferencesViewModel(
        saveInitialUserPreferencesUseCase = SaveInitialUserPreferencesUseCase(repository),
        recordOnboardingCompleted = RecordOnboardingCompletedUseCase(analytics, marks, clock),
        logger = logger,
    )

    @Test
    fun `given loaded preferences, when save preferences succeeds, then should log onboarding_completed`() = runTest {
        // Given
        val viewModel = createViewModel(FakeUserPreferencesRepository())
        viewModel.loadPreferences(countryCode = "FR")

        // When
        viewModel.savePreferences()

        // Then
        advanceUntilIdle()
        assertThat(logger.events).containsExactly(RecordingAppLogger.Event("onboarding_completed", emptyMap()))
    }

    @Test
    fun `given loaded preferences, when save preferences fails, then should record the error as non-fatal`() = runTest {
        // Given
        val error = IllegalStateException("disk full")
        val viewModel = createViewModel(FakeUserPreferencesRepository(updateFailure = error))
        viewModel.loadPreferences(countryCode = "FR")

        // When
        viewModel.savePreferences()

        // Then
        advanceUntilIdle()
        assertThat(logger.nonFatals).containsExactly(RecordingAppLogger.NonFatal(error, "onboarding.save"))
    }

    @Test
    fun `given suggestions kept, when saving, then should send onboarding_completed unchanged`() = runTest {
        // Given
        val viewModel = createViewModel(FakeUserPreferencesRepository())
        viewModel.loadPreferences(countryCode = "FR")

        // When
        viewModel.savePreferences()

        // Then
        advanceUntilIdle()
        assertThat(analytics.events).containsExactly(
            AnalyticsEvent.OnboardingCompleted(
                isTargetChanged = false,
                isGlassChanged = false,
                isUnitChanged = false,
                areRemindersOn = false,
            ),
        )
        assertThat(marks.read("onboarding_completed")).isEqualTo("2026-12-21T10:00:00Z")
    }

    @Test
    fun `given a target and reminders changed, when save preferences succeeds, then should report them`() = runTest {
        // Given
        val viewModel = createViewModel(FakeUserPreferencesRepository())
        viewModel.loadPreferences(countryCode = "FR")
        viewModel.stepDailyTarget(direction = 1)
        viewModel.enableNotifications(enabled = true)

        // When
        viewModel.savePreferences()

        // Then
        advanceUntilIdle()
        assertThat(analytics.events).containsExactly(
            AnalyticsEvent.OnboardingCompleted(
                isTargetChanged = true,
                isGlassChanged = false,
                isUnitChanged = false,
                areRemindersOn = true,
            ),
        )
    }

    private fun readyStateOf(viewModel: PreferencesViewModel) =
        viewModel.uiState.value as PreferencesUiState.Ready

    @Test
    fun `given idle state, when loading in a ml region, then should default to ml without reminders`() = runTest {
        // Given
        val viewModel = createViewModel(FakeUserPreferencesRepository())

        // When
        viewModel.loadPreferences(countryCode = "FR")

        // Then
        assertThat(readyStateOf(viewModel).preferences).isEqualTo(
            aUserPreferences(
                dailyTarget = 2000,
                glassVolume = 250,
                volumeUnit = VolumeUnit.Milliliter,
                areNotificationsEnabled = false,
                notificationsFrequency = 2.hours,
            )
        )
    }

    @Test
    fun `given idle state, when loading preferences in an ounce region, then should default to ounces`() = runTest {
        // Given
        val viewModel = createViewModel(FakeUserPreferencesRepository())

        // When
        viewModel.loadPreferences(countryCode = "US")

        // Then
        assertThat(readyStateOf(viewModel).preferences.volumeUnit).isEqualTo(VolumeUnit.Oz)
        assertThat(readyStateOf(viewModel).preferences.dailyTarget).isEqualTo(64)
        assertThat(readyStateOf(viewModel).preferences.glassVolume).isEqualTo(8)
    }

    @Test
    fun `given loaded preferences, when loading again, then should keep what the user already changed`() = runTest {
        // Given
        val viewModel = createViewModel(FakeUserPreferencesRepository())
        viewModel.loadPreferences(countryCode = "FR")
        viewModel.stepGlassVolume(1)

        // When
        viewModel.loadPreferences(countryCode = "FR")

        // Then
        assertThat(readyStateOf(viewModel).preferences.glassVolume).isEqualTo(300)
    }

    @Test
    fun `given milliliters, when switching to ounces, then should convert targets to the closest steps`() = runTest {
        // Given
        val viewModel = createViewModel(FakeUserPreferencesRepository())
        viewModel.loadPreferences(countryCode = "FR")

        // When
        viewModel.updateVolumeUnit(VolumeUnitChoice.Ounce)

        // Then
        assertThat(readyStateOf(viewModel).preferences.volumeUnit).isEqualTo(VolumeUnit.Oz)
        assertThat(readyStateOf(viewModel).preferences.dailyTarget).isEqualTo(68)
        assertThat(readyStateOf(viewModel).preferences.glassVolume).isEqualTo(8)
    }

    @Test
    fun `given loaded preferences, when stepping daily target, then should stop at bounds`() = runTest {
        // Given
        val viewModel = createViewModel(FakeUserPreferencesRepository())
        viewModel.loadPreferences(countryCode = "FR")

        // When
        viewModel.stepDailyTarget(1)
        viewModel.stepDailyTarget(-1)
        viewModel.stepDailyTarget(-1)
        repeat(100) { viewModel.stepDailyTarget(-1) }

        // Then
        assertThat(readyStateOf(viewModel).preferences.dailyTarget).isEqualTo(500)
    }

    @Test
    fun `given loaded preferences, when enabling reminders and frequency, then should update state`() = runTest {
        // Given
        val viewModel = createViewModel(FakeUserPreferencesRepository())
        viewModel.loadPreferences(countryCode = "FR")

        // When
        viewModel.enableNotifications(true)
        viewModel.updateNotificationsFrequency(4)

        // Then
        assertThat(readyStateOf(viewModel).preferences.areNotificationsEnabled).isTrue()
        assertThat(readyStateOf(viewModel).preferences.notificationsFrequency).isEqualTo(4.hours)
    }

    @Test
    fun `given loaded preferences, when choosing a reminder window, then should update state`() = runTest {
        // Given
        val viewModel = createViewModel(FakeUserPreferencesRepository())
        viewModel.loadPreferences(countryCode = "FR")

        // When
        viewModel.updateReminderWindow(startHour = 9, endHour = 20)

        // Then
        assertThat(readyStateOf(viewModel).preferences.reminderWindow).isEqualTo(ReminderWindow(9, 20))
    }

    @Test
    fun `given loaded preferences, when saving preferences, then should persist them and navigate to main`() = runTest {
        // Given
        val repository = FakeUserPreferencesRepository()
        val viewModel = createViewModel(repository)
        viewModel.loadPreferences(countryCode = "FR")
        viewModel.stepDailyTarget(1)
        val collectedEvents = mutableListOf<PreferencesEvent>()
        val eventCollectorJob = launch(UnconfinedTestDispatcher()) {
            viewModel.eventsFlow.toList(collectedEvents)
        }

        // When
        viewModel.savePreferences()

        // Then
        advanceUntilIdle()
        eventCollectorJob.cancel()

        assertThat(repository.getUserPreferences().first()).isEqualTo(
            aUserPreferences(
                dailyTarget = 2250,
                glassVolume = 250,
                volumeUnit = VolumeUnit.Milliliter,
                areNotificationsEnabled = false,
                notificationsFrequency = 2.hours,
            )
        )
        assertThat(readyStateOf(viewModel).isSaving).isFalse()
        assertThat(collectedEvents).containsExactly(PreferencesEvent.NavigateToMain)
    }

    @ParameterizedTest(name = "with {0} message, then should show {1}")
    @MethodSource("saveErrorTestCases")
    fun `given loaded preferences, when save preferences fails, then should notify error and keep nothing stored`(
        givenException: Exception,
        expectedErrorMessage: String?,
    ) = runTest {
        // Given
        val repository = FakeUserPreferencesRepository(updateFailure = givenException)
        val viewModel = createViewModel(repository)
        viewModel.loadPreferences(countryCode = "FR")
        val collectedEvents = mutableListOf<PreferencesEvent>()
        val eventCollectorJob = launch(UnconfinedTestDispatcher()) {
            viewModel.eventsFlow.toList(collectedEvents)
        }

        // When
        viewModel.savePreferences()

        // Then
        advanceUntilIdle()
        eventCollectorJob.cancel()

        assertThat(repository.getUserPreferences().first()).isNull()
        assertThat(readyStateOf(viewModel).isSaving).isFalse()
        assertThat(collectedEvents).containsExactly(PreferencesEvent.Error(expectedErrorMessage))
    }

    @Test
    fun `given loaded preferences, when saving is cancelled, then should not report an error`() = runTest {
        // Given
        val viewModel = createViewModel(FakeUserPreferencesRepository(updateFailure = CancellationException()))
        viewModel.loadPreferences(countryCode = "FR")
        val collectedEvents = mutableListOf<PreferencesEvent>()
        val eventCollectorJob = launch(UnconfinedTestDispatcher()) {
            viewModel.eventsFlow.toList(collectedEvents)
        }

        // When
        viewModel.savePreferences()

        // Then
        advanceUntilIdle()
        eventCollectorJob.cancel()
        assertThat(collectedEvents).isEmpty()
        assertThat(readyStateOf(viewModel).isSaving).isFalse()
    }

    @Test
    fun `given idle state, when stepping daily target, then should stay idle`() = runTest {
        // Given
        val viewModel = createViewModel(FakeUserPreferencesRepository())

        // When
        viewModel.stepDailyTarget(1)
        advanceUntilIdle()

        // Then
        assertThat(viewModel.uiState.value).isEqualTo(PreferencesUiState.Idle)
    }

    @Test
    fun `given idle state, when saving, then should stay idle`() = runTest {
        // Given
        val viewModel = createViewModel(FakeUserPreferencesRepository())

        // When
        viewModel.savePreferences()
        advanceUntilIdle()

        // Then
        assertThat(viewModel.uiState.value).isEqualTo(PreferencesUiState.Idle)
    }

    @Test
    fun `given loaded preferences, when loading again, then should keep the current choices`() = runTest {
        // Given
        val viewModel = createViewModel(FakeUserPreferencesRepository())
        viewModel.loadPreferences(countryCode = "US")
        viewModel.updateVolumeUnit(VolumeUnitChoice.Milliliter)

        // When
        viewModel.loadPreferences(countryCode = "US")
        advanceUntilIdle()

        // Then
        assertThat(readyStateOf(viewModel).volumeUnit).isEqualTo(VolumeUnitChoice.Milliliter)
    }
}
