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

package net.opatry.h2go.app.sync.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch
import net.opatry.h2go.preference.domain.NotificationPermission
import net.opatry.h2go.preference.domain.ObserveUserPreferencesUseCase
import net.opatry.h2go.preference.domain.VolumeUnit
import net.opatry.h2go.sync.domain.DismissRestoreRecapUseCase
import net.opatry.h2go.sync.domain.ObserveRestoreRecapUseCase

/** The one-time recap of the settings restored from the account, shown on Today until it is dismissed. */
class RestoreRecapViewModel(
    private val observeRestoreRecap: ObserveRestoreRecapUseCase,
    private val dismissRestoreRecap: DismissRestoreRecapUseCase,
    private val observeUserPreferences: ObserveUserPreferencesUseCase,
    private val notificationPermission: NotificationPermission,
) : ViewModel() {

    private val _uiState = MutableStateFlow<RestoreRecapUiState>(RestoreRecapUiState.Idle)
    val uiState: StateFlow<RestoreRecapUiState> = _uiState.asStateFlow()

    /** Follows the recap: it is shown while a restore is pending and the preferences are known. */
    fun loadRestoreRecap() {
        viewModelScope.launch {
            combine(observeRestoreRecap(), observeUserPreferences()) { isDue, preferences ->
                if (isDue && preferences != null) {
                    RestoreRecapUiState.Shown(
                        dailyTarget = preferences.dailyTarget,
                        glassVolume = preferences.glassVolume,
                        isOunce = preferences.volumeUnit == VolumeUnit.Oz,
                        reminders = preferences.takeIf { it.areNotificationsEnabled }?.let {
                            RestoredReminders(
                                hours = it.notificationsFrequency.inWholeHours.toInt(),
                                startHour = it.reminderWindow.startHour,
                                endHour = it.reminderWindow.endHour,
                                isPermissionMissing = !notificationPermission.isAllowed(),
                            )
                        },
                    )
                } else {
                    RestoreRecapUiState.Idle
                }
            }.collect { _uiState.value = it }
        }
    }

    fun dismiss() {
        viewModelScope.launch {
            dismissRestoreRecap()
        }
    }
}

sealed interface RestoreRecapUiState {
    data object Idle : RestoreRecapUiState

    data class Shown(
        val dailyTarget: Int,
        val glassVolume: Int,
        /** Volumes are shown in ounces when true, in milliliters otherwise. */
        val isOunce: Boolean,
        /** Null when the reminders are off. */
        val reminders: RestoredReminders? = null,
    ) : RestoreRecapUiState
}

data class RestoredReminders(
    val hours: Int,
    val startHour: Int,
    val endHour: Int,
    /** The permission of the phone is not restored: it has to be asked again for the reminders to come. */
    val isPermissionMissing: Boolean = false,
)
