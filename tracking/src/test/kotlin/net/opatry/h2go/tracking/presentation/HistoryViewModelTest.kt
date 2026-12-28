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
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import net.opatry.h2go.diagnostics.AnalyticsEvent
import net.opatry.h2go.preference.domain.VolumeUnit
import net.opatry.h2go.tracking.domain.DailyRecord
import net.opatry.h2go.tracking.domain.Glass
import net.opatry.h2go.tracking.domain.ObserveCurrentDateUseCase
import net.opatry.h2go.tracking.domain.ObserveHistoryUseCase
import net.opatry.h2go.tracking.fake.FakeClock
import net.opatry.h2go.tracking.fake.FakeDailyRecordRepository
import net.opatry.h2go.tracking.fake.FakeUserPreferencesRepository
import net.opatry.h2go.tracking.fake.aUserPreferences
import net.opatry.test.util.MainDispatcherExtension
import net.opatry.test.util.RecordingAnalytics
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.ExtendWith
import kotlin.time.Instant

/** Following the date never ends, so tests use `runCurrent()` and stop the view model when done. */
@OptIn(ExperimentalCoroutinesApi::class)
@ExtendWith(MainDispatcherExtension::class)
class HistoryViewModelTest {
    private val records = FakeDailyRecordRepository(
        DailyRecord(
            LocalDate(2026, 12, 14),
            target = 500,
            unit = VolumeUnit.Milliliter,
            glasses = listOf(glass("a", 500))
        ),
        DailyRecord(
            LocalDate(2026, 12, 15),
            target = 500,
            unit = VolumeUnit.Milliliter,
            glasses = listOf(glass("b", 250))
        ),
    )
    private val viewModels = mutableListOf<HistoryViewModel>()
    private val analytics = RecordingAnalytics()

    private fun glass(id: String, volume: Int) =
        Glass(id, volume, VolumeUnit.Milliliter, Instant.parse("2026-12-14T10:00:00Z"))

    private fun runViewModelTest(testBody: suspend TestScope.() -> Unit) = runTest {
        try {
            testBody()
        } finally {
            viewModels.forEach { it.viewModelScope.cancel() }
        }
    }

    private fun createViewModel(
        firstDayOfWeek: DayOfWeek = DayOfWeek.MONDAY,
        volumeUnit: VolumeUnit = VolumeUnit.Milliliter,
        records: FakeDailyRecordRepository = this@HistoryViewModelTest.records,
    ): HistoryViewModel {
        val clock = FakeClock(Instant.parse("2026-12-21T10:00:00Z"))
        val preferences = FakeUserPreferencesRepository(aUserPreferences(volumeUnit = volumeUnit))
        return HistoryViewModel(
            observeCurrentDateUseCase = ObserveCurrentDateUseCase(clock) { TimeZone.UTC },
            observeHistoryUseCase = ObserveHistoryUseCase(records, preferences, firstDayOfWeek),
            analytics = analytics,
        ).also(viewModels::add)
    }

    private val HistoryViewModel.ready get() = uiState.value as HistoryUiState.Ready

    @Test
    fun `given a day whose glasses were all removed, when loading this week, then should show the empty state`() =
        runViewModelTest {
            // Given
            val viewModel = createViewModel(
                records = FakeDailyRecordRepository(
                    DailyRecord(LocalDate(2026, 12, 21), target = 500, unit = VolumeUnit.Milliliter),
                ),
            )

            // When
            viewModel.loadHistory()
            runCurrent()

            // Then
            assertThat(viewModel.ready.bars.single { it.date == LocalDate(2026, 12, 21) }.consumedVolume).isEqualTo(0)
            assertThat(viewModel.ready.hasData).isFalse()
        }

    @Test
    fun `given days logged, when loading this week, then should show its seven bars`() = runViewModelTest {
        // Given
        val viewModel = createViewModel()

        // When
        viewModel.loadHistory()
        runCurrent()

        // Then
        assertThat(viewModel.ready.range).isEqualTo(HistoryRangeOption.Week)
        assertThat(viewModel.ready.bars).hasSize(7)
        assertThat(viewModel.ready.hasData).isFalse()
    }

    @Test
    fun `given this week, when showing the previous period, then should show the week before`() = runViewModelTest {
        // Given
        val viewModel = createViewModel()
        viewModel.loadHistory()
        runCurrent()

        // When
        viewModel.showPrevious()
        runCurrent()

        // Then
        assertThat(viewModel.ready.periodStart).isEqualTo(LocalDate(2026, 12, 14))
        assertThat(viewModel.ready.canGoNext).isTrue()
    }

    @Test
    fun `given the current week, when showing the next period, then should not move past today`() = runViewModelTest {
        // Given
        val viewModel = createViewModel()
        viewModel.loadHistory()
        runCurrent()

        // When
        viewModel.showNext()
        runCurrent()

        // Then
        assertThat(viewModel.ready.periodStart).isEqualTo(LocalDate(2026, 12, 21))
        assertThat(viewModel.ready.canGoNext).isFalse()
    }

    @Test
    fun `given a bar with data, when selecting it, then should show that day`() = runViewModelTest {
        // Given
        val viewModel = createViewModel()
        viewModel.loadHistory()
        runCurrent()
        viewModel.showPrevious()
        runCurrent()

        // When
        viewModel.selectBar(LocalDate(2026, 12, 14))
        runCurrent()

        // Then
        assertThat(viewModel.ready.selectedBar?.consumedVolume).isEqualTo(500)
    }

    @Test
    fun `given a bar without data, when selecting it, then should not select it`() = runViewModelTest {
        // Given
        val viewModel = createViewModel()
        viewModel.loadHistory()
        runCurrent()

        // When
        viewModel.selectBar(LocalDate(2026, 12, 16))
        runCurrent()

        // Then
        assertThat(viewModel.ready.selectedBar).isNull()
    }

    @Test
    fun `given logged days in two months, when going to the previous month and back, then should go back again`() =
        runViewModelTest {
            // Given
            val twoMonths = FakeDailyRecordRepository(
                DailyRecord(
                    LocalDate(2026, 11, 10),
                    target = 500,
                    unit = VolumeUnit.Milliliter,
                    glasses = listOf(glass("c", 250))
                ),
                DailyRecord(
                    LocalDate(2026, 12, 14),
                    target = 500,
                    unit = VolumeUnit.Milliliter,
                    glasses = listOf(glass("a", 500))
                ),
            )
            val viewModel = createViewModel(records = twoMonths)
            viewModel.loadHistory()
            runCurrent()
            viewModel.selectRange(HistoryRangeOption.Month)
            runCurrent()
            viewModel.showPrevious()
            runCurrent()
            viewModel.showNext()
            runCurrent()

            // When
            viewModel.showPrevious()
            runCurrent()

            // Then
            assertThat(viewModel.ready.periodStart).isEqualTo(LocalDate(2026, 11, 1))
        }

    @Test
    fun `given the history, when choosing the month period, then should send history_period_shown`() =
        runViewModelTest {
            // Given
            val viewModel = createViewModel()
            viewModel.loadHistory()
            runCurrent()

            // When
            viewModel.selectRange(HistoryRangeOption.Month)
            runCurrent()

            // Then
            assertThat(analytics.events).containsExactly(
                AnalyticsEvent.HistoryPeriodShown(AnalyticsEvent.HistoryPeriodShown.Period.Month),
            )
        }

    @Test
    fun `given a year, when switching to month, then should show the current month, not January`() = runViewModelTest {
        // Given
        val viewModel = createViewModel()
        viewModel.loadHistory()
        runCurrent()
        viewModel.selectRange(HistoryRangeOption.Year)
        runCurrent()

        // When
        viewModel.selectRange(HistoryRangeOption.Month)
        runCurrent()

        // Then
        assertThat(viewModel.ready.periodStart).isEqualTo(LocalDate(2026, 12, 1))
    }

    @Test
    fun `given a year, when drilling down into a month, then should show that month`() = runViewModelTest {
        // Given
        val viewModel = createViewModel()
        viewModel.loadHistory()
        runCurrent()
        viewModel.selectRange(HistoryRangeOption.Year)
        runCurrent()

        // When
        viewModel.drillDown(LocalDate(2026, 10, 1))
        runCurrent()

        // Then
        assertThat(viewModel.ready.range).isEqualTo(HistoryRangeOption.Month)
        assertThat(viewModel.ready.periodStart).isEqualTo(LocalDate(2026, 10, 1))
    }

    @Test
    fun `given a month, when drilling down into a day, then should show the week of that day`() = runViewModelTest {
        // Given
        val viewModel = createViewModel()
        viewModel.loadHistory()
        runCurrent()
        viewModel.selectRange(HistoryRangeOption.Month)
        runCurrent()

        // When
        viewModel.drillDown(LocalDate(2026, 12, 16))
        runCurrent()

        // Then
        assertThat(viewModel.ready.range).isEqualTo(HistoryRangeOption.Week)
        assertThat(viewModel.ready.periodStart).isEqualTo(LocalDate(2026, 12, 14))
    }

    @Test
    fun `given a week, when drilling down, then should stay on the week`() = runViewModelTest {
        // Given
        val viewModel = createViewModel()
        viewModel.loadHistory()
        runCurrent()

        // When
        viewModel.drillDown(LocalDate(2026, 12, 16))
        runCurrent()

        // Then
        assertThat(viewModel.ready.range).isEqualTo(HistoryRangeOption.Week)
    }

    @Test
    fun `given a week, when switching to month, then should show the month of its first day`() = runViewModelTest {
        // Given
        val viewModel = createViewModel()
        viewModel.loadHistory()
        runCurrent()
        viewModel.showPrevious()
        runCurrent()

        // When
        viewModel.selectRange(HistoryRangeOption.Month)
        runCurrent()

        // Then
        assertThat(viewModel.ready.range).isEqualTo(HistoryRangeOption.Month)
        assertThat(viewModel.ready.periodStart).isEqualTo(LocalDate(2026, 12, 1))
    }

    @Test
    fun `given nothing loaded yet, when navigating or changing range, then should do nothing`() = runViewModelTest {
        // Given
        val viewModel = createViewModel()

        // When
        viewModel.showPrevious()
        viewModel.showNext()
        viewModel.selectRange(HistoryRangeOption.Year)
        runCurrent()

        // Then
        assertThat(viewModel.uiState.value).isEqualTo(HistoryUiState.Idle)
    }

    @Test
    fun `given no record before this week, when showing the previous period, then should stay`() = runViewModelTest {
        // Given
        val viewModel = createViewModel(records = FakeDailyRecordRepository())
        viewModel.loadHistory()
        runCurrent()

        // When
        viewModel.showPrevious()
        runCurrent()

        // Then
        assertThat(viewModel.ready.periodStart).isEqualTo(LocalDate(2026, 12, 21))
    }

    @Test
    fun `given a year selected, when loading, then should show the year of today`() = runViewModelTest {
        // Given
        val viewModel = createViewModel()
        viewModel.loadHistory()
        runCurrent()

        // When
        viewModel.selectRange(HistoryRangeOption.Year)
        runCurrent()

        // Then
        assertThat(viewModel.ready.range).isEqualTo(HistoryRangeOption.Year)
        assertThat(viewModel.ready.periodStart).isEqualTo(LocalDate(2026, 1, 1))
        assertThat(viewModel.ready.bars).hasSize(12)
    }

    @Test
    fun `given preferences in ounces, when loading, then should show the history in ounces`() = runViewModelTest {
        // Given
        val viewModel = createViewModel(volumeUnit = VolumeUnit.Oz)

        // When
        viewModel.loadHistory()
        runCurrent()

        // Then
        assertThat(viewModel.ready.isOunce).isTrue()
    }

    @Test
    fun `given history loaded, when loading again, then should keep the same period`() = runViewModelTest {
        // Given
        val viewModel = createViewModel()
        viewModel.loadHistory()
        runCurrent()

        // When
        viewModel.loadHistory()
        runCurrent()

        // Then
        assertThat(viewModel.ready.periodStart).isEqualTo(LocalDate(2026, 12, 21))
    }
}
