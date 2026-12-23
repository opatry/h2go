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

import net.opatry.h2go.designsystem.component.VolumeUnitChoice
import net.opatry.h2go.preference.domain.UserPreferences
import net.opatry.h2go.preference.domain.VolumeUnit
import net.opatry.h2go.preference.domain.isVeryHighDailyTarget

sealed interface SettingsUiState {
    data object Idle : SettingsUiState

    data class Ready(
        val preferences: UserPreferences,
        /** Reminders are on in the app, but Android does not let H2Go notify. */
        val isReminderBlocked: Boolean,
        val widget: WidgetStatus = WidgetStatus.Unsupported,
    ) : SettingsUiState {
        val volumeUnit: VolumeUnitChoice get() = preferences.volumeUnit.toChoice()
        val isOunce: Boolean get() = preferences.volumeUnit == VolumeUnit.Oz
        val themeChoice: ThemeChoice get() = preferences.themeMode.toChoice()
        val canDecreaseDailyTarget: Boolean
            get() = preferences.dailyTarget > preferences.volumeUnit.dailyTargetRange.first
        val canIncreaseDailyTarget: Boolean
            get() = preferences.dailyTarget < preferences.volumeUnit.dailyTargetRange.last
        val isVeryHighDailyTarget: Boolean get() = preferences.volumeUnit.isVeryHighDailyTarget(preferences.dailyTarget)
        val canDecreaseGlassVolume: Boolean
            get() = preferences.glassVolume > preferences.volumeUnit.glassVolumeRange.first
        val canIncreaseGlassVolume: Boolean
            get() = preferences.glassVolume < preferences.volumeUnit.glassVolumeRange.last
    }
}

enum class WidgetStatus {
    /** The launcher cannot place a widget on request: nothing to offer. */
    Unsupported,
    Missing,
    Placed,
}

sealed interface SettingsEvent {
    data object WidgetAdded : SettingsEvent
}

private fun VolumeUnit.toChoice(): VolumeUnitChoice = when (this) {
    VolumeUnit.Milliliter -> VolumeUnitChoice.Milliliter
    VolumeUnit.Oz -> VolumeUnitChoice.Ounce
}

internal fun VolumeUnitChoice.toDomain(): VolumeUnit = when (this) {
    VolumeUnitChoice.Milliliter -> VolumeUnit.Milliliter
    VolumeUnitChoice.Ounce -> VolumeUnit.Oz
}
