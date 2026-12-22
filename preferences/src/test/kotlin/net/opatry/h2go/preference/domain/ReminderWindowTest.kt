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

package net.opatry.h2go.preference.domain

import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows

class ReminderWindowTest {

    @Test
    fun `given no window chosen, when reading the default, then it is 08 to 22`() {
        // Given
        val expected = ReminderWindow(startHour = 8, endHour = 22)

        // When
        val window = ReminderWindow.Default

        // Then
        assertThat(window).isEqualTo(expected)
    }

    @Test
    fun `given a window ending at midnight, when creating it, then it is accepted`() {
        // Given
        val startHour = 18
        val endHour = 24

        // When
        val window = ReminderWindow(startHour, endHour)

        // Then
        assertThat(window.endHour).isEqualTo(24)
    }

    @Test
    fun `given a window that does not start before it ends, when creating it, then it is rejected`() {
        // Given
        val startHour = 12
        val endHour = 12

        // When / Then
        assertThrows<IllegalArgumentException> { ReminderWindow(startHour, endHour) }
    }

    @Test
    fun `given an hour outside the day, when creating the window, then it is rejected`() {
        // Given
        val startHour = -1

        // When / Then
        assertThrows<IllegalArgumentException> { ReminderWindow(startHour, endHour = 22) }
    }

    @Test
    fun `given a start of 24 or an end outside 1 to 24, when creating it, then it is rejected`() {
        // Given
        val windows = listOf(24 to 24, 3 to 0, 3 to 25)

        // When / Then
        windows.forEach { (startHour, endHour) ->
            assertThrows<IllegalArgumentException> { ReminderWindow(startHour, endHour) }
        }
    }
}
