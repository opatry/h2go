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

package net.opatry.h2go.app.dev

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import net.opatry.h2go.app.dev.data.DevDataSets
import net.opatry.h2go.preference.data.UserPreferencesDao

// Time for the restart message to show before the app is killed.
private const val RESTART_DELAY_MILLIS = 1_500L

sealed interface DevMenuEvent {
    data object RestartingShortly : DevMenuEvent
}

/** Changes that need a restart of the app: the data set and the onboarding state. */
class DevMenuViewModel(
    private val dataSets: DevDataSets,
    private val userPreferencesDao: UserPreferencesDao,
) : ViewModel() {

    private val _isFakeDataOn = MutableStateFlow(dataSets.isFakeDataEnabled())
    val isFakeDataOn: StateFlow<Boolean> = _isFakeDataOn.asStateFlow()

    private val _isBusy = MutableStateFlow(false)
    val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

    private val _events = MutableSharedFlow<DevMenuEvent>(extraBufferCapacity = 1)
    val events: SharedFlow<DevMenuEvent> = _events.asSharedFlow()

    fun setFakeData(enabled: Boolean, onRestart: () -> Unit) {
        restartAfter(onRestart) {
            if (enabled) dataSets.enableFakeData() else dataSets.disableFakeData()
            _isFakeDataOn.update { enabled }
        }
    }

    fun resetOnboarding(onRestart: () -> Unit) {
        restartAfter(onRestart) { userPreferencesDao.clear() }
    }

    private fun restartAfter(onRestart: () -> Unit, change: suspend () -> Unit) {
        if (_isBusy.value) return
        _isBusy.update { true }
        viewModelScope.launch {
            change()
            _events.emit(DevMenuEvent.RestartingShortly)
            delay(RESTART_DELAY_MILLIS)
            onRestart()
        }
    }
}
