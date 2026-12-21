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
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.launch
import net.opatry.h2go.preference.domain.VolumeUnit
import net.opatry.h2go.tracking.domain.AddGlassUseCase
import net.opatry.h2go.tracking.domain.DayProgress
import net.opatry.h2go.tracking.domain.ObserveCurrentDateUseCase
import net.opatry.h2go.tracking.domain.ObserveDayUseCase
import net.opatry.h2go.tracking.domain.RemoveGlassUseCase
import net.opatry.h2go.tracking.domain.RestoreGlassUseCase

class TodayViewModel(
    private val observeCurrentDateUseCase: ObserveCurrentDateUseCase,
    private val observeDayUseCase: ObserveDayUseCase,
    private val addGlassUseCase: AddGlassUseCase,
    private val removeGlassUseCase: RemoveGlassUseCase,
    private val restoreGlassUseCase: RestoreGlassUseCase,
) : ViewModel() {

    private val _uiState = MutableStateFlow<TodayUiState>(TodayUiState.Idle)
    val uiState: StateFlow<TodayUiState> = _uiState.asStateFlow()

    private val _eventsFlow = MutableSharedFlow<TodayEvent>()
    val eventsFlow: SharedFlow<TodayEvent> = _eventsFlow.asSharedFlow()

    private var observeJob: Job? = null

    /** Follows the current day. Call it each time the screen resumes: the date may have changed in between. */
    @OptIn(ExperimentalCoroutinesApi::class)
    fun loadToday() {
        observeJob?.cancel()
        observeJob = viewModelScope.launch {
            observeCurrentDateUseCase()
                .flatMapLatest(observeDayUseCase::invoke)
                .collect { _uiState.value = it.toUiState() }
        }
    }

    fun addGlass() {
        val state = _uiState.value as? TodayUiState.Ready ?: return
        viewModelScope.launch {
            addGlassUseCase(state.date)
        }
    }

    fun removeGlass(glassId: String) {
        val state = _uiState.value as? TodayUiState.Ready ?: return
        viewModelScope.launch {
            removeGlassUseCase(state.date, glassId)?.let { removedId ->
                _eventsFlow.emit(TodayEvent.GlassRemoved(removedId))
            }
        }
    }

    fun restoreGlass(glassId: String) {
        viewModelScope.launch {
            restoreGlassUseCase(glassId)
        }
    }

    private fun DayProgress.toUiState() = TodayUiState.Ready(
        date = date,
        isOunce = unit == VolumeUnit.Oz,
        consumedVolume = consumedVolume,
        target = target,
        glasses = glasses.map { GlassItem(id = it.id, volume = it.volume) },
        emptyGlassCount = emptyGlassCount,
        glassVolume = glassVolume,
    )
}
