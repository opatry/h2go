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

package net.opatry.h2go.app.splash

import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test

class SplashTimingTest {

    @Test
    fun `given an icon animation midway, when computing the time left, then should return the rest of the animation`() {
        // Given
        val startMillis = 10_000L
        val nowMillis = 10_300L

        // When
        val remaining = remainingIconAnimationMillis(
            startMillis = startMillis,
            durationMillis = 1_000L,
            durationScale = 1f,
            nowMillis = nowMillis,
        )

        // Then
        assertThat(remaining).isEqualTo(700L)
    }

    @Test
    fun `given an icon animation already over, when computing the time left, then should return zero`() {
        // Given
        val startMillis = 10_000L
        val nowMillis = 12_000L

        // When
        val remaining = remainingIconAnimationMillis(
            startMillis = startMillis,
            durationMillis = 1_000L,
            durationScale = 1f,
            nowMillis = nowMillis,
        )

        // Then
        assertThat(remaining).isZero()
    }

    @Test
    fun `given slowed down animations, when computing the time left, then should stretch the animation`() {
        // Given
        val durationScale = 2f

        // When
        val remaining = remainingIconAnimationMillis(
            startMillis = 10_000L,
            durationMillis = 1_000L,
            durationScale = durationScale,
            nowMillis = 10_500L,
        )

        // Then
        assertThat(remaining).isEqualTo(1_500L)
    }

    @Test
    fun `given animations turned off, when computing the time left, then should return zero`() {
        // Given
        val durationScale = 0f

        // When
        val remaining = remainingIconAnimationMillis(
            startMillis = 10_000L,
            durationMillis = 1_000L,
            durationScale = durationScale,
            nowMillis = 10_100L,
        )

        // Then
        assertThat(remaining).isZero()
    }

    @Test
    fun `given no icon animation, when computing the time left, then should return zero`() {
        // Given
        val startMillis = 0L
        val durationMillis = 0L

        // When
        val remaining = remainingIconAnimationMillis(
            startMillis = startMillis,
            durationMillis = durationMillis,
            durationScale = 1f,
            nowMillis = 10_000L,
        )

        // Then
        assertThat(remaining).isZero()
    }

    @Test
    fun `given clock moved back, when computing the time left, then should not exceed the animation`() {
        // Given
        val startMillis = 1_000_000L
        val nowMillis = 10_000L

        // When
        val remaining = remainingIconAnimationMillis(
            startMillis = startMillis,
            durationMillis = 1_000L,
            durationScale = 1f,
            nowMillis = nowMillis,
        )

        // Then
        assertThat(remaining).isEqualTo(1_000L)
    }
}
