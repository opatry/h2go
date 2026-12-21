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

package net.opatry.h2go.tracking.presentation

import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.currentTime
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import net.opatry.h2go.preference.domain.VolumeUnit
import net.opatry.h2go.tracking.domain.AddGlassUseCase
import net.opatry.h2go.tracking.domain.ObserveCurrentDateUseCase
import net.opatry.h2go.tracking.domain.ObserveDayUseCase
import net.opatry.h2go.tracking.domain.RemoveGlassUseCase
import net.opatry.h2go.tracking.domain.RestoreGlassUseCase
import net.opatry.h2go.tracking.fake.FakeDailyRecordRepository
import net.opatry.h2go.tracking.fake.FakeUserPreferencesRepository
import net.opatry.h2go.tracking.fake.aUserPreferences
import net.opatry.test.util.MainDispatcherExtension
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.ExtendWith
import kotlin.time.Clock
import kotlin.time.Duration
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant

/** Following the date never ends, so tests use `runCurrent()` and stop it when done: the scheduler is never idle. */
@OptIn(ExperimentalCoroutinesApi::class)
@ExtendWith(MainDispatcherExtension::class)
class TodayViewModelTest {
    private val preferences = FakeUserPreferencesRepository()
    private val records = FakeDailyRecordRepository()
    private var timeAsleep = Duration.ZERO
    private val viewModels = mutableListOf<TodayViewModel>()

    private fun runViewModelTest(testBody: suspend TestScope.() -> Unit) = runTest {
        try {
            testBody()
        } finally {
            viewModels.forEach { it.viewModelScope.cancel() }
        }
    }

    private fun TestScope.createViewModel(
        startTime: String = "2026-12-21T10:00:00Z",
        preferences: FakeUserPreferencesRepository = this@TodayViewModelTest.preferences,
    ): TodayViewModel {
        val origin = currentTime
        val clock = object : Clock {
            override fun now() = Instant.parse(startTime) + (currentTime - origin).milliseconds + timeAsleep
        }
        return TodayViewModel(
            observeCurrentDateUseCase = ObserveCurrentDateUseCase(clock) { TimeZone.UTC },
            observeDayUseCase = ObserveDayUseCase(records, preferences),
            addGlassUseCase = AddGlassUseCase(records, preferences, clock),
            removeGlassUseCase = RemoveGlassUseCase(records, clock),
            restoreGlassUseCase = RestoreGlassUseCase(records, clock),
        ).also(viewModels::add)
    }

    private fun TestScope.collectEvents(viewModel: TodayViewModel): List<TodayEvent> {
        val events = mutableListOf<TodayEvent>()
        backgroundScope.launch { viewModel.eventsFlow.toList(events) }
        runCurrent()
        return events
    }

    private val TodayViewModel.ready get() = uiState.value as TodayUiState.Ready

    @Test
    fun `given onboarding choices in ounces, when loading today, then should show them`() = runViewModelTest {
        // Given
        preferences.updateUserPreferences(aUserPreferences(64, 8, VolumeUnit.Oz))
        val viewModel = createViewModel()

        // When
        viewModel.loadToday()
        runCurrent()

        // Then
        assertThat(viewModel.uiState.value).isEqualTo(
            TodayUiState.Ready(
                date = LocalDate(2026, 12, 21),
                isOunce = true,
                consumedVolume = 0,
                target = 64,
                glasses = emptyList(),
                emptyGlassCount = 8,
                glassVolume = 8,
            )
        )
    }

    @Test
    fun `given today loaded, when adding a glass, then should update the glasses and the total`() = runViewModelTest {
        // Given
        val viewModel = createViewModel()
        viewModel.loadToday()
        runCurrent()

        // When
        viewModel.addGlass()
        runCurrent()

        // Then
        assertThat(viewModel.ready.isOunce).isFalse()
        assertThat(viewModel.ready.consumedVolume).isEqualTo(250)
        assertThat(viewModel.ready.glasses.map { it.volume }).containsExactly(250)
        assertThat(viewModel.ready.emptyGlassCount).isEqualTo(7)
    }

    @Test
    fun `given glasses added past the target, then the water level should rise and stop at full`() = runViewModelTest {
        // Given
        val viewModel = createViewModel()
        viewModel.loadToday()
        runCurrent()
        val levels = mutableListOf(viewModel.ready.waterLevel)

        // When
        repeat(9) {
            viewModel.addGlass()
            runCurrent()
            levels += viewModel.ready.waterLevel
        }

        // Then
        assertThat(levels).containsExactly(0f, 0.125f, 0.25f, 0.375f, 0.5f, 0.625f, 0.75f, 0.875f, 1f, 1f)
    }

    @Test
    fun `given a glass, when removing it then undoing, then should put it back`() = runViewModelTest {
        // Given
        val viewModel = createViewModel()
        viewModel.loadToday()
        runCurrent()
        viewModel.addGlass()
        runCurrent()
        val glass = viewModel.ready.glasses.single()
        val events = collectEvents(viewModel)

        // When
        viewModel.removeGlass(glass.id)
        runCurrent()
        val afterRemoval = viewModel.ready
        viewModel.restoreGlass(glass.id)
        runCurrent()

        // Then
        assertThat(events).containsExactly(TodayEvent.GlassRemoved(glass.id))
        assertThat(afterRemoval.glasses).isEmpty()
        assertThat(afterRemoval.consumedVolume).isZero()
        assertThat(viewModel.ready.glasses).containsExactly(glass)
    }

    @Test
    fun `given a glass, when tapping it twice, then should offer to undo only once`() = runViewModelTest {
        // Given
        val viewModel = createViewModel()
        viewModel.loadToday()
        runCurrent()
        viewModel.addGlass()
        runCurrent()
        val glass = viewModel.ready.glasses.single()
        val events = collectEvents(viewModel)

        // When
        viewModel.removeGlass(glass.id)
        viewModel.removeGlass(glass.id)
        runCurrent()

        // Then
        assertThat(events).hasSize(1)
    }

    @Test
    fun `given the screen open, when midnight passes, then should start an empty day`() = runViewModelTest {
        // Given
        val viewModel = createViewModel(startTime = "2026-12-21T23:55:00Z")
        viewModel.loadToday()
        runCurrent()
        viewModel.addGlass()
        runCurrent()

        // When
        advanceTimeBy(6.minutes)
        viewModel.addGlass()
        viewModel.addGlass()
        runCurrent()

        // Then
        assertThat(viewModel.ready.date).isEqualTo(LocalDate(2026, 12, 22))
        assertThat(viewModel.ready.glasses).hasSize(2)
    }

    @Test
    fun `given the device slept past midnight, when resuming, then should show the new day`() = runViewModelTest {
        // Given
        val viewModel = createViewModel()
        viewModel.loadToday()
        runCurrent()

        // When
        timeAsleep = 1.days
        viewModel.loadToday()
        runCurrent()

        // Then
        assertThat(viewModel.ready.date).isEqualTo(LocalDate(2026, 12, 22))
    }

    @Test
    fun `given today not loaded, when adding or removing a glass, then should stay idle`() = runViewModelTest {
        // Given
        val viewModel = createViewModel()
        val events = collectEvents(viewModel)

        // When
        viewModel.addGlass()
        viewModel.removeGlass("a")
        runCurrent()

        // Then
        assertThat(viewModel.uiState.value).isEqualTo(TodayUiState.Idle)
        assertThat(events).isEmpty()
    }

    @Test
    fun `given no preferences yet, when loading today, then should stay idle`() = runViewModelTest {
        // Given
        val viewModel = createViewModel(preferences = FakeUserPreferencesRepository(initialPreferences = null))

        // When
        viewModel.loadToday()
        runCurrent()

        // Then
        assertThat(viewModel.uiState.value).isEqualTo(TodayUiState.Idle)
    }
}
