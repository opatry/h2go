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

class VeryHighGoalTest {

    @Test
    fun `given a goal of exactly 3 L, when checking, then it is not very high`() {
        // Given
        val target = 3000

        // When
        val isVeryHigh = VolumeUnit.Milliliter.isVeryHighDailyTarget(target)

        // Then
        assertThat(isVeryHigh).isFalse()
    }

    @Test
    fun `given a goal just above 3 L, when checking, then it is very high`() {
        // Given
        val target = 3001

        // When
        val isVeryHigh = VolumeUnit.Milliliter.isVeryHighDailyTarget(target)

        // Then
        assertThat(isVeryHigh).isTrue()
    }

    @Test
    fun `given a goal of 101 oz, when checking, then it is not very high`() {
        // Given
        val target = 101

        // When
        val isVeryHigh = VolumeUnit.Oz.isVeryHighDailyTarget(target)

        // Then
        assertThat(isVeryHigh).isFalse()
    }

    @Test
    fun `given a goal of 102 oz, when checking, then it is very high`() {
        // Given
        val target = 102

        // When
        val isVeryHigh = VolumeUnit.Oz.isVeryHighDailyTarget(target)

        // Then
        assertThat(isVeryHigh).isTrue()
    }
}
