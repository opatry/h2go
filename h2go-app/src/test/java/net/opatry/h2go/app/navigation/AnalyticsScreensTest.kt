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
import kotlinx.datetime.LocalDate
import net.opatry.h2go.onboarding.navigation.OnboardingRoutes
import net.opatry.h2go.settings.navigation.SettingsRoutes
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test

class AnalyticsScreensTest {

    @Test
    fun `given the today screen, when naming it for analytics, then should give Today`() {
        // Given
        val route = MainRoutes.Today

        // When
        val name = route.analyticsScreenName()

        // Then
        assertThat(name).isEqualTo("Today")
    }

    @Test
    fun `given a past day, when naming it for analytics, then should give PastDay`() {
        // Given
        val route = MainRoutes.PastDay(LocalDate(2026, 12, 20))

        // When
        val name = route.analyticsScreenName()

        // Then
        assertThat(name).isEqualTo("PastDay")
    }

    @Test
    fun `given the onboarding screens, when naming them for analytics, then should give their fixed names`() {
        // Given
        val routes = listOf(
            OnboardingRoutes.Welcome,
            OnboardingRoutes.Preferences,
            OnboardingRoutes.Reminders,
            OnboardingRoutes.WelcomeBack,
        )

        // When
        val names = routes.map { it.analyticsScreenName() }

        // Then
        assertThat(names).containsExactly("Welcome", "Preferences", "Reminders", "WelcomeBack")
    }

    @Test
    fun `given the settings screens, when naming them for analytics, then should give their fixed names`() {
        // Given
        val routes = listOf(SettingsRoutes.Settings, SettingsRoutes.Credits)

        // When
        val names = routes.map { it.analyticsScreenName() }

        // Then
        assertThat(names).containsExactly("Settings", "Credits")
    }

    @Test
    fun `given a screen not reported, when naming it for analytics, then should give null`() {
        // Given
        val route = object : NavKey {}

        // When
        val name = route.analyticsScreenName()

        // Then
        assertThat(name).isNull()
    }
}
