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

package net.opatry.h2go.tracking.domain

import kotlinx.datetime.TimeZone
import net.opatry.h2go.preference.domain.ReminderWindow
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import kotlin.time.Instant

class DrinkingLimitTest {
    private val utc = TimeZone.UTC
    private val window = ReminderWindow(startHour = 8, endHour = 22)
    private val goalMl = 2000.0

    private fun advice(at: String, consumedMl: Double, goal: Double = goalMl) =
        drinkingAdvice(consumedMl, Instant.parse("2026-12-21T$at:00Z"), utc, window, goal)

    @Test
    fun `given the start of the window, when drinking above 0 75 L, then the limit is still rising`() {
        // Given / When
        val advice = advice(at = "08:00", consumedMl = 800.0)

        // Then
        assertThat(advice).isEqualTo(DrinkingAdvice.Rising)
    }

    @Test
    fun `given the start of the window, when drinking up to 0 75 L, then no advice shows`() {
        // Given / When
        val advice = advice(at = "08:00", consumedMl = 750.0)

        // Then
        assertThat(advice).isNull()
    }

    @Test
    fun `given midday, when the total is under the rising limit, then no advice shows`() {
        // Given / When
        val advice = advice(at = "12:00", consumedMl = 1600.0)

        // Then
        assertThat(advice).isNull()
    }

    @Test
    fun `given midday, when the total is over the rising limit, then the advice is rising`() {
        // Given / When
        val advice = advice(at = "12:00", consumedMl = 1700.0)

        // Then
        assertThat(advice).isEqualTo(DrinkingAdvice.Rising)
    }

    @Test
    fun `given three quarters of the window, when the total is over 3 L, then the advice is at its peak`() {
        // Given / When
        val advice = advice(at = "19:00", consumedMl = 3100.0)

        // Then
        assertThat(advice).isEqualTo(DrinkingAdvice.Peak)
    }

    @Test
    fun `given the window almost over, when the total is under 3 L, then no advice shows`() {
        // Given / When
        val advice = advice(at = "21:00", consumedMl = 2900.0)

        // Then
        assertThat(advice).isNull()
    }

    @Test
    fun `given a high goal, when the total is under the goal plus 1 L, then no advice shows at the peak`() {
        // Given / When
        val advice = advice(at = "19:00", consumedMl = 4400.0, goal = 3500.0)

        // Then
        assertThat(advice).isNull()
    }

    @Test
    fun `given a whole day logged in the evening, when the total passes the peak, then the advice is at its peak`() {
        // Given / When
        val advice = advice(at = "22:00", consumedMl = 3500.0)

        // Then
        assertThat(advice).isEqualTo(DrinkingAdvice.Peak)
    }
}
