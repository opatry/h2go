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
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test

class TodayRestartTest {

    @Test
    fun `given a stack past Today, when reset, then only Today remains`() {
        // Given
        val pastDay = MainRoutes.PastDay(LocalDate(2026, 1, 1))
        val stack = mutableListOf<NavKey>(MainRoutes.Today, MainRoutes.History, pastDay)

        // When
        val reset = stack.resetToTodayIfPastOnboarding()

        // Then
        assertThat(reset).isTrue()
        assertThat(stack).containsExactly(MainRoutes.Today)
    }

    @Test
    fun `given a stack in onboarding without Today, when reset, then the stack is kept`() {
        // Given
        val stack = mutableListOf<NavKey>(OnboardingRoutes.Welcome, OnboardingRoutes.Preferences)

        // When
        val reset = stack.resetToTodayIfPastOnboarding()

        // Then
        assertThat(reset).isFalse()
        assertThat(stack).containsExactly(OnboardingRoutes.Welcome, OnboardingRoutes.Preferences)
    }
}
