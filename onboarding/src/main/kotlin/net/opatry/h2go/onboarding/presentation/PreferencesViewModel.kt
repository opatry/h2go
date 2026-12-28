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

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import net.opatry.h2go.designsystem.component.VolumeUnitChoice
import net.opatry.h2go.diagnostics.AppLogger
import net.opatry.h2go.onboarding.domain.RecordOnboardingCompletedUseCase
import net.opatry.h2go.onboarding.domain.SaveInitialUserPreferencesUseCase
import net.opatry.h2go.preference.domain.ReminderWindow
import net.opatry.h2go.preference.domain.UserPreferences
import net.opatry.h2go.preference.domain.defaultUserPreferences
import net.opatry.h2go.preference.domain.withVolumeUnit
import java.util.Locale
import kotlin.time.Duration.Companion.hours

@Suppress("TooManyFunctions")
class PreferencesViewModel(
    private val saveInitialUserPreferencesUseCase: SaveInitialUserPreferencesUseCase,
    private val recordOnboardingCompleted: RecordOnboardingCompletedUseCase,
    private val logger: AppLogger,
) : ViewModel() {

    private val _uiState = MutableStateFlow<PreferencesUiState>(PreferencesUiState.Idle)
    val uiState = _uiState.asStateFlow()

    private val _eventsFlow = MutableSharedFlow<PreferencesEvent>()
    val eventsFlow = _eventsFlow.asSharedFlow()

    private var countryCode = Locale.getDefault().country

    /** Fills the form with defaults for the user's region. Keeps what is already filled in. */
    fun loadPreferences(countryCode: String = Locale.getDefault().country) {
        this.countryCode = countryCode
        _uiState.update { state ->
            state as? PreferencesUiState.Ready ?: PreferencesUiState.Ready(
                preferences = defaultUserPreferences(countryCode),
                isSaving = false,
            )
        }
    }

    fun updateVolumeUnit(choice: VolumeUnitChoice) = updatePreferences { it.withVolumeUnit(choice.toDomain()) }

    fun stepDailyTarget(direction: Int) = updatePreferences {
        it.copy(dailyTarget = it.volumeUnit.stepDailyTarget(it.dailyTarget, direction))
    }

    fun stepGlassVolume(direction: Int) = updatePreferences {
        it.copy(glassVolume = it.volumeUnit.stepGlassVolume(it.glassVolume, direction))
    }

    fun enableNotifications(enabled: Boolean) = updatePreferences {
        it.copy(areNotificationsEnabled = enabled)
    }

    fun updateNotificationsFrequency(hours: Int) = updatePreferences {
        it.copy(notificationsFrequency = hours.hours)
    }

    fun updateReminderWindow(startHour: Int, endHour: Int) = updatePreferences {
        it.copy(reminderWindow = ReminderWindow(startHour, endHour))
    }

    fun savePreferences() {
        val readyState = _uiState.value as? PreferencesUiState.Ready ?: return
        viewModelScope.launch {
            setSaving(true)
            val preferences = readyState.preferences
            try {
                saveInitialUserPreferencesUseCase(
                    volumeUnit = preferences.volumeUnit,
                    dailyTarget = preferences.dailyTarget,
                    glassVolume = preferences.glassVolume,
                    areNotificationsEnabled = preferences.areNotificationsEnabled,
                    notificationsFrequency = preferences.notificationsFrequency,
                    reminderWindow = preferences.reminderWindow,
                )
                recordOnboardingCompleted(chosen = preferences, defaults = defaultUserPreferences(countryCode))
                logger.event("onboarding_completed")
                _eventsFlow.emit(PreferencesEvent.NavigateToMain)
            } catch (e: CancellationException) {
                throw e
            } catch (@Suppress("detekt:TooGenericExceptionCaught") e: Exception) {
                logger.nonFatal(e, "onboarding.save")
                _eventsFlow.emit(PreferencesEvent.Error(e.message))
            } finally {
                setSaving(false)
            }
        }
    }

    private fun setSaving(isSaving: Boolean) {
        _uiState.update { state ->
            when (state) {
                PreferencesUiState.Idle -> state
                is PreferencesUiState.Ready -> state.copy(isSaving = isSaving)
            }
        }
    }

    private fun updatePreferences(transform: (UserPreferences) -> UserPreferences) {
        _uiState.update { state ->
            if (state is PreferencesUiState.Ready) {
                state.copy(preferences = transform(state.preferences))
            } else {
                state
            }
        }
    }
}
