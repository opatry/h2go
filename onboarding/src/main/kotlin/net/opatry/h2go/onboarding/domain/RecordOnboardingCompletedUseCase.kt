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

package net.opatry.h2go.onboarding.domain

import net.opatry.h2go.diagnostics.Analytics
import net.opatry.h2go.diagnostics.AnalyticsEvent
import net.opatry.h2go.diagnostics.AnalyticsMarkKeys
import net.opatry.h2go.diagnostics.AnalyticsMarks
import net.opatry.h2go.preference.domain.UserPreferences
import net.opatry.h2go.preference.domain.withVolumeUnit
import kotlin.time.Clock

/**
 * Reports the end of onboarding, and when it ended, which the first glass is compared with.
 * [defaults] are the suggestions shown to the user: a choice is changed when it differs from them.
 */
class RecordOnboardingCompletedUseCase(
    private val analytics: Analytics,
    private val marks: AnalyticsMarks,
    private val clock: Clock,
) {
    suspend operator fun invoke(chosen: UserPreferences, defaults: UserPreferences) {
        // The suggestions are converted to the unit the user chose, as the form did with the choices
        val suggested = defaults.withVolumeUnit(chosen.volumeUnit)
        analytics.send(
            AnalyticsEvent.OnboardingCompleted(
                isTargetChanged = chosen.dailyTarget != suggested.dailyTarget,
                isGlassChanged = chosen.glassVolume != suggested.glassVolume,
                isUnitChanged = chosen.volumeUnit != defaults.volumeUnit,
                areRemindersOn = chosen.areNotificationsEnabled,
            ),
        )
        marks.write(AnalyticsMarkKeys.ONBOARDING_COMPLETED, clock.now().toString())
    }
}
