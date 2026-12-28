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

package net.opatry.h2go.settings.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import net.opatry.h2go.designsystem.component.VolumeUnitChoice
import net.opatry.h2go.diagnostics.Analytics
import net.opatry.h2go.diagnostics.AnalyticsEvent
import net.opatry.h2go.diagnostics.AppLogger
import net.opatry.h2go.preference.domain.NotificationPermission
import net.opatry.h2go.preference.domain.ObserveUserPreferencesUseCase
import net.opatry.h2go.preference.domain.ReminderWindow
import net.opatry.h2go.preference.domain.UserPreferences
import net.opatry.h2go.preference.domain.withVolumeUnit
import net.opatry.h2go.settings.domain.RecordSettingChangesUseCase
import net.opatry.h2go.tracking.domain.ApplyPreferencesUseCase
import net.opatry.h2go.tracking.domain.HomeScreenWidget
import kotlin.time.Duration.Companion.hours

@Suppress("LongParameterList", "TooManyFunctions")
class SettingsViewModel(
    private val observeUserPreferencesUseCase: ObserveUserPreferencesUseCase,
    private val applyPreferencesUseCase: ApplyPreferencesUseCase,
    private val notificationPermission: NotificationPermission,
    private val homeScreenWidget: HomeScreenWidget,
    private val recordSettingChanges: RecordSettingChangesUseCase,
    private val analytics: Analytics,
    private val logger: AppLogger,
) : ViewModel() {

    private val _uiState = MutableStateFlow<SettingsUiState>(SettingsUiState.Idle)
    val uiState: StateFlow<SettingsUiState> = _uiState.asStateFlow()

    private val _events = MutableSharedFlow<SettingsEvent>(extraBufferCapacity = 1)
    val events: SharedFlow<SettingsEvent> = _events.asSharedFlow()

    private var observeJob: Job? = null

    // The system dialog was opened: the widget showing up afterwards is worth telling.
    private var isAddingWidget = false

    /** Starts following the stored preferences. Calling it again while following does nothing. */
    fun loadSettings() {
        if (observeJob != null) return
        observeJob = viewModelScope.launch {
            observeUserPreferencesUseCase().filterNotNull().collect { preferences ->
                _uiState.value = SettingsUiState.Ready(
                    preferences = preferences,
                    isReminderBlocked = isReminderBlocked(preferences),
                    canAddWidget = canAddWidget(),
                )
            }
        }
    }

    /** Re-reads the system permission, for when the user comes back from Android settings. */
    fun refreshNotificationPermission() {
        _uiState.update { state ->
            if (state is SettingsUiState.Ready) {
                state.copy(isReminderBlocked = isReminderBlocked(state.preferences))
            } else {
                state
            }
        }
    }

    /** Re-reads the home screen, for when the user comes back from the dialog or the launcher. */
    fun refreshWidgetStatus() {
        val canAdd = canAddWidget()
        _uiState.update { state ->
            if (state is SettingsUiState.Ready) state.copy(canAddWidget = canAdd) else state
        }
        if (isAddingWidget && homeScreenWidget.isPlaced()) {
            isAddingWidget = false
            viewModelScope.launch { _events.emit(SettingsEvent.WidgetAdded) }
        }
    }

    fun addWidget() {
        isAddingWidget = true
        homeScreenWidget.requestPin()
        logger.event("widget_pin_requested", mapOf("from" to "settings"))
        analytics.send(AnalyticsEvent.WidgetPinRequested(AnalyticsEvent.WidgetPinRequested.From.Settings))
    }

    fun updateVolumeUnit(choice: VolumeUnitChoice) = savePreferences { it.withVolumeUnit(choice.toDomain()) }

    fun stepDailyTarget(direction: Int) = savePreferences {
        it.copy(dailyTarget = it.volumeUnit.stepDailyTarget(it.dailyTarget, direction))
    }

    fun stepGlassVolume(direction: Int) = savePreferences {
        it.copy(glassVolume = it.volumeUnit.stepGlassVolume(it.glassVolume, direction))
    }

    fun enableReminders(enabled: Boolean) = savePreferences {
        it.copy(areNotificationsEnabled = enabled)
    }

    fun updateReminderFrequency(hours: Int) = savePreferences {
        it.copy(notificationsFrequency = hours.hours)
    }

    fun updateReminderWindow(startHour: Int, endHour: Int) = savePreferences {
        it.copy(reminderWindow = ReminderWindow(startHour, endHour))
    }

    fun updateThemeMode(choice: ThemeChoice) = savePreferences {
        it.copy(themeMode = choice.toDomain())
    }

    private fun canAddWidget() = homeScreenWidget.isPinningSupported() && !homeScreenWidget.isPlaced()

    private fun isReminderBlocked(preferences: UserPreferences) =
        preferences.areNotificationsEnabled && !notificationPermission.isAllowed()

    private fun savePreferences(transform: (UserPreferences) -> UserPreferences) {
        val readyState = _uiState.value as? SettingsUiState.Ready ?: return
        val before = readyState.preferences
        val preferences = transform(before)
        // Shown at once, so a second change made before storage answers builds on the first one.
        _uiState.value = readyState.copy(
            preferences = preferences,
            isReminderBlocked = isReminderBlocked(preferences),
        )
        viewModelScope.launch {
            applyPreferencesUseCase(preferences)
            recordSettingChanges(before, preferences)
            logger.event("preferences_changed")
        }
    }
}
