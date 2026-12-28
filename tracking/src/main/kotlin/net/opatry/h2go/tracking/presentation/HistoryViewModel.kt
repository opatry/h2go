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

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.datetime.LocalDate
import net.opatry.h2go.diagnostics.Analytics
import net.opatry.h2go.diagnostics.AnalyticsEvent
import net.opatry.h2go.preference.domain.VolumeUnit
import net.opatry.h2go.tracking.domain.History
import net.opatry.h2go.tracking.domain.HistoryRange
import net.opatry.h2go.tracking.domain.ObserveCurrentDateUseCase
import net.opatry.h2go.tracking.domain.ObserveHistoryUseCase
import net.opatry.h2go.tracking.domain.next
import net.opatry.h2go.tracking.domain.previous

@OptIn(ExperimentalCoroutinesApi::class)
class HistoryViewModel(
    private val observeCurrentDateUseCase: ObserveCurrentDateUseCase,
    private val observeHistoryUseCase: ObserveHistoryUseCase,
    private val analytics: Analytics,
) : ViewModel() {

    private val _uiState = MutableStateFlow<HistoryUiState>(HistoryUiState.Idle)
    val uiState: StateFlow<HistoryUiState> = _uiState.asStateFlow()

    // A null start follows today, so the period moves past midnight.
    private val selection = MutableStateFlow(Selection(HistoryRange.Week, start = null))
    private val selectedDate = MutableStateFlow<LocalDate?>(null)
    private var shown: History? = null
    private var today: LocalDate? = null

    private var observeJob: Job? = null

    /** Follows today and the selection. Call it each time the screen resumes, as the date may have changed. */
    fun loadHistory() {
        observeJob?.cancel()
        observeJob = viewModelScope.launch {
            observeCurrentDateUseCase()
                .onEach { today = it }
                .flatMapLatest { today ->
                    selection.flatMapLatest { current ->
                        val period = observeHistoryUseCase.periodOf(current.range, current.start ?: today)
                        observeHistoryUseCase(period, today)
                    }
                }
                .combine(selectedDate) { history, date -> history to date }
                .collect { (history, date) ->
                    shown = history
                    _uiState.value = history.toUiState(date)
                }
        }
    }

    fun selectRange(range: HistoryRangeOption) {
        val history = shown ?: return
        val today = today ?: return
        selectedDate.value = null
        // Coming from a year, the year's own first month would be an arbitrary jump: stay on its latest month,
        // which is the current one when the year is the current year.
        val anchor = if (history.period.range == HistoryRange.Year) {
            minOf(history.period.end, today)
        } else {
            history.period.start
        }
        selection.update { Selection(range.toDomain(), start = anchor) }
        analytics.send(AnalyticsEvent.HistoryPeriodShown(range.toPeriod()))
    }

    fun showPrevious() {
        val history = shown ?: return
        if (!history.canGoPrevious) return
        selectedDate.value = null
        selection.update { it.copy(start = history.period.previous().start) }
    }

    fun showNext() {
        val history = shown ?: return
        if (!history.canGoNext) return
        selectedDate.value = null
        selection.update { it.copy(start = history.period.next().start) }
    }

    /** Opens the finer period of the bar at [date]: a month of the year, or the week of a day of the month. */
    fun drillDown(date: LocalDate) {
        val history = shown ?: return
        val range = when (history.period.range) {
            HistoryRange.Year -> HistoryRange.Month
            HistoryRange.Month -> HistoryRange.Week
            HistoryRange.Week -> return
        }
        selectedDate.value = null
        selection.update { Selection(range, start = date) }
    }

    fun selectBar(date: LocalDate) {
        selectedDate.value = date
    }

    private fun History.toUiState(selectedDate: LocalDate?): HistoryUiState.Ready {
        val bars = entries.map { HistoryBar(it.date, it.consumedVolume, it.target) }
        return HistoryUiState.Ready(
            range = period.range.toOption(),
            periodStart = period.start,
            periodEnd = period.end,
            isOunce = unit == VolumeUnit.Oz,
            bars = bars,
            dailyAverage = dailyAverage,
            daysOnTarget = daysOnTarget,
            canGoPrevious = canGoPrevious,
            canGoNext = canGoNext,
            selectedBar = bars.find { it.date == selectedDate && it.consumedVolume != null },
        )
    }

    private fun HistoryRangeOption.toPeriod(): AnalyticsEvent.HistoryPeriodShown.Period = when (this) {
        HistoryRangeOption.Week -> AnalyticsEvent.HistoryPeriodShown.Period.Week
        HistoryRangeOption.Month -> AnalyticsEvent.HistoryPeriodShown.Period.Month
        HistoryRangeOption.Year -> AnalyticsEvent.HistoryPeriodShown.Period.Year
    }

    private fun HistoryRangeOption.toDomain(): HistoryRange = when (this) {
        HistoryRangeOption.Week -> HistoryRange.Week
        HistoryRangeOption.Month -> HistoryRange.Month
        HistoryRangeOption.Year -> HistoryRange.Year
    }

    private fun HistoryRange.toOption(): HistoryRangeOption = when (this) {
        HistoryRange.Week -> HistoryRangeOption.Week
        HistoryRange.Month -> HistoryRangeOption.Month
        HistoryRange.Year -> HistoryRangeOption.Year
    }

    private data class Selection(
        val range: HistoryRange,
        val start: LocalDate?,
    )
}
