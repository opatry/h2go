/*
 * Copyright (c) 2026 Olivier Patry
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

package net.opatry.h2go.settings.domain

import net.opatry.h2go.diagnostics.Analytics
import net.opatry.h2go.diagnostics.AnalyticsEvent
import net.opatry.h2go.diagnostics.AnalyticsEvent.SettingChanged.Setting
import net.opatry.h2go.preference.domain.UserPreferences

/**
 * Reports each setting the user changed, without its value. A unit change converts the target and the glass size too:
 * those conversions are not changes of their own, so they are not reported.
 */
class RecordSettingChangesUseCase(
    private val analytics: Analytics,
) {
    operator fun invoke(before: UserPreferences, after: UserPreferences) {
        changedSettings(before, after).forEach { analytics.send(AnalyticsEvent.SettingChanged(it)) }
    }

    private fun changedSettings(before: UserPreferences, after: UserPreferences): List<Setting> = when {
        before.volumeUnit != after.volumeUnit -> listOf(Setting.Unit)
        else -> buildList {
            if (before.dailyTarget != after.dailyTarget) add(Setting.Target)
            if (before.glassVolume != after.glassVolume) add(Setting.Glass)
        }
    } + buildList {
        val isReminderChanged = before.areNotificationsEnabled != after.areNotificationsEnabled ||
            before.notificationsFrequency != after.notificationsFrequency ||
            before.reminderWindow != after.reminderWindow
        if (isReminderChanged) add(Setting.Reminders)
        if (before.themeMode != after.themeMode) add(Setting.Theme)
    }
}
