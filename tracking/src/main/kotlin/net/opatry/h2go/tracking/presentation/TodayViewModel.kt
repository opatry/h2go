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
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.minus
import kotlinx.datetime.plus
import net.opatry.h2go.diagnostics.AppLogger
import net.opatry.h2go.preference.domain.VolumeUnit
import net.opatry.h2go.tracking.domain.AddGlassUseCase
import net.opatry.h2go.tracking.domain.DayProgress
import net.opatry.h2go.tracking.domain.DrinkingAdvice
import net.opatry.h2go.tracking.domain.ObserveCurrentDateUseCase
import net.opatry.h2go.tracking.domain.ObserveDayUseCase
import net.opatry.h2go.tracking.domain.ObserveDrinkingAdviceUseCase
import net.opatry.h2go.tracking.domain.RemoveGlassUseCase
import net.opatry.h2go.tracking.domain.isFarInThePast
import net.opatry.h2go.tracking.domain.motivationFor

@OptIn(ExperimentalCoroutinesApi::class)
class TodayViewModel(
    private val observeCurrentDateUseCase: ObserveCurrentDateUseCase,
    private val observeDayUseCase: ObserveDayUseCase,
    private val observeDrinkingAdviceUseCase: ObserveDrinkingAdviceUseCase,
    private val addGlassUseCase: AddGlassUseCase,
    private val removeGlassUseCase: RemoveGlassUseCase,
    private val logger: AppLogger,
) : ViewModel() {

    private val _uiState = MutableStateFlow<TodayUiState>(TodayUiState.Idle)
    val uiState: StateFlow<TodayUiState> = _uiState.asStateFlow()

    private val _events = MutableSharedFlow<TodayEvent>(extraBufferCapacity = 1)
    val events: SharedFlow<TodayEvent> = _events.asSharedFlow()

    private var observeJob: Job? = null

    private var lastLimitSnackbarDay: LocalDate? = null

    /** Follows the current day. Call it each time the screen resumes: the date may have changed in between. */
    fun loadToday() {
        follow(fixedDate = null)
    }

    /** Shows [date] instead of today, for editing a past day. Future days are not shown. */
    fun loadDay(date: LocalDate) {
        follow(fixedDate = date)
    }

    fun showPreviousDay() {
        val state = _uiState.value as? TodayUiState.Ready ?: return
        if (state.showsNavigation) loadDay(state.date.minusOneDay())
    }

    fun showNextDay() {
        val state = _uiState.value as? TodayUiState.Ready ?: return
        if (state.showsNavigation && state.canGoNext) loadDay(state.date.plusOneDay())
    }

    fun addGlass() {
        val state = _uiState.value as? TodayUiState.Ready ?: return
        viewModelScope.launch {
            addGlassUseCase(state.date)
            logger.event("glass_added")
            if (state.isFarInPast) _events.emit(TodayEvent.EditedFarInPast)
        }
    }

    fun removeGlass(glassId: String) {
        val state = _uiState.value as? TodayUiState.Ready ?: return
        viewModelScope.launch {
            removeGlassUseCase(state.date, glassId)
            logger.event("glass_removed")
            if (state.isFarInPast) _events.emit(TodayEvent.EditedFarInPast)
        }
    }

    private fun follow(fixedDate: LocalDate?) {
        observeJob?.cancel()
        observeJob = viewModelScope.launch {
            observeCurrentDateUseCase()
                .flatMapLatest { today ->
                    // A future day cannot be shown: it falls back to today.
                    val day = minOf(fixedDate ?: today, today)
                    combine(observeDayUseCase(day), observeDrinkingAdviceUseCase(day)) { progress, advice ->
                        progress.toUiState(today, isFixed = fixedDate != null, advice = advice)
                    }
                }
                .collect { state ->
                    val wasAboveLimit = (_uiState.value as? TodayUiState.Ready)?.isAboveLimit == true
                    _uiState.value = state
                    if (state.isAboveLimit && !wasAboveLimit && lastLimitSnackbarDay != state.date) {
                        lastLimitSnackbarDay = state.date
                        _events.emit(TodayEvent.LimitCrossed)
                    }
                }
        }
    }

    private fun DayProgress.toUiState(today: LocalDate, isFixed: Boolean, advice: DrinkingAdvice?) = TodayUiState.Ready(
        date = date,
        isOunce = unit == VolumeUnit.Oz,
        consumedVolume = consumedVolume,
        target = target,
        glasses = glasses.map { GlassItem(id = it.id, volume = it.volume) },
        emptyGlassCount = emptyGlassCount,
        glassVolume = glassVolume,
        showsNavigation = isFixed,
        canGoNext = date < today,
        isFarInPast = isFarInThePast(date, today),
        motivation = todayMotivation(consumedVolume, target, date, isFixed, advice),
        isAboveLimit = !isFixed && advice != null,
    )
}

private fun todayMotivation(
    consumedVolume: Int,
    target: Int,
    date: LocalDate,
    isFixed: Boolean,
    advice: DrinkingAdvice?,
): TodayMotivation? = when {
    // Encouragement is for today only: a past day is only edited.
    isFixed -> null
    // Advice takes the slot of the encouragement.
    advice != null -> advice.toTodayMotivation()
    else -> motivationFor(consumedVolume, target, date.dayOfYear)?.toTodayMotivation()
}

private fun LocalDate.minusOneDay(): LocalDate = minus(1, DateTimeUnit.DAY)

private fun LocalDate.plusOneDay(): LocalDate = plus(1, DateTimeUnit.DAY)
