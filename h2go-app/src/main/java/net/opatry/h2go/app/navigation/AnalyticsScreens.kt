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

package net.opatry.h2go.app.navigation

import androidx.navigation3.runtime.NavKey
import net.opatry.h2go.onboarding.navigation.OnboardingRoutes
import net.opatry.h2go.settings.navigation.SettingsRoutes

/**
 * The name of a screen in analytics. Fixed here rather than taken from the class name, which R8 may shorten in
 * release builds. Null for a screen that is not reported.
 */
internal fun NavKey.analyticsScreenName(): String? = when (this) {
    MainRoutes.Today -> "Today"
    MainRoutes.History -> "History"
    is MainRoutes.PastDay -> "PastDay"
    OnboardingRoutes.Welcome -> "Welcome"
    OnboardingRoutes.Preferences -> "Preferences"
    OnboardingRoutes.Reminders -> "Reminders"
    OnboardingRoutes.WelcomeBack -> "WelcomeBack"
    SettingsRoutes.Settings -> "Settings"
    SettingsRoutes.Credits -> "Credits"
    else -> null
}
