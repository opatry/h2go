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

import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test

class MotivationTest {

    @Test
    fun `given less than half the target, when picking a message, then it is a behind-pace message`() {
        // Given
        val consumed = 999
        val target = 2000

        // When
        val message = motivationFor(consumed, target, dayOfYear = 1)

        // Then
        assertThat(message).isEqualTo(MotivationMessage.BehindSecond)
    }

    @Test
    fun `given exactly half the target, when picking a message, then it is an on-pace message`() {
        // Given
        val consumed = 1000
        val target = 2000

        // When
        val message = motivationFor(consumed, target, dayOfYear = 1)

        // Then
        assertThat(message).isEqualTo(MotivationMessage.OnPaceSecond)
    }

    @Test
    fun `given the target reached, when picking a message, then it is a goal reached message`() {
        // Given
        val consumed = 2000
        val target = 2000

        // When
        val message = motivationFor(consumed, target, dayOfYear = 3)

        // Then
        assertThat(message).isEqualTo(MotivationMessage.GoalReachedFirst)
    }

    @Test
    fun `given the target exceeded, when picking a message, then it is still a goal reached message`() {
        // Given
        val consumed = 2500
        val target = 2000

        // When
        val message = motivationFor(consumed, target, dayOfYear = 2)

        // Then
        assertThat(message).isEqualTo(MotivationMessage.GoalReachedThird)
    }

    @Test
    fun `given the same situation on two days, when picking a message, then the phrasing changes`() {
        // Given
        val consumed = 0
        val target = 2000

        // When
        val today = motivationFor(consumed, target, dayOfYear = 10)
        val tomorrow = motivationFor(consumed, target, dayOfYear = 11)

        // Then
        assertThat(today).isNotEqualTo(tomorrow)
    }

    @Test
    fun `given the same day of year, when picking a message twice, then the phrasing is stable`() {
        // Given
        val consumed = 500
        val target = 2000

        // When
        val first = motivationFor(consumed, target, dayOfYear = 42)
        val second = motivationFor(consumed, target, dayOfYear = 42)

        // Then
        assertThat(first).isEqualTo(second)
    }

    @Test
    fun `given no target, when picking a message, then there is no message`() {
        // Given
        val consumed = 0
        val target = 0

        // When
        val message = motivationFor(consumed, target, dayOfYear = 1)

        // Then
        assertThat(message).isNull()
    }
}
