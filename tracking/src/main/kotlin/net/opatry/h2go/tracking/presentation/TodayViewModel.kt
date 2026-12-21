package net.opatry.h2go.tracking.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.launch
import net.opatry.h2go.preference.domain.VolumeUnit
import net.opatry.h2go.tracking.domain.AddGlassUseCase
import net.opatry.h2go.tracking.domain.DayProgress
import net.opatry.h2go.tracking.domain.ObserveCurrentDateUseCase
import net.opatry.h2go.tracking.domain.ObserveDayUseCase
import net.opatry.h2go.tracking.domain.RemoveGlassUseCase

class TodayViewModel(
    private val observeCurrentDateUseCase: ObserveCurrentDateUseCase,
    private val observeDayUseCase: ObserveDayUseCase,
    private val addGlassUseCase: AddGlassUseCase,
    private val removeGlassUseCase: RemoveGlassUseCase,
) : ViewModel() {

    private val _uiState = MutableStateFlow<TodayUiState>(TodayUiState.Idle)
    val uiState: StateFlow<TodayUiState> = _uiState.asStateFlow()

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
            removeGlassUseCase(state.date, glassId)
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
