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

package net.opatry.h2go.designsystem

import androidx.compose.animation.core.TargetBasedAnimation
import androidx.compose.animation.core.VectorConverter
import org.assertj.core.api.Assertions.assertThat
import org.assertj.core.api.Assertions.within
import org.junit.jupiter.api.Test

private const val NANOS_PER_MILLI = 1_000_000L
private const val WAVE_HEIGHT = 1f

class LoadingMotionTest {
    private val phases = (0..200).map { it / 200f }

    @Test
    fun `given each loop, when it plays, then the phase should run evenly from 0 to 1 and restart`() {
        LoadingLoop.entries.forEach { loop ->
            // Given
            val animation = TargetBasedAnimation(loop.phaseSpec(), Float.VectorConverter, 0f, loop.stillPhase)

            // When
            val values = listOf(0f, 0.25f, 0.5f, 0.99f, 1.25f).map { fraction ->
                animation.getValueFromNanos((loop.durationMillis * fraction).toLong() * NANOS_PER_MILLI)
            }

            // Then
            listOf(0f, 0.25f, 0.5f, 0.99f, 0.25f).zip(values).forEach { (expected, value) ->
                assertThat(value).describedAs(loop.name).isCloseTo(expected, within(0.01f))
            }
        }
    }

    @Test
    fun `given the glass, when it rocks, then should tilt as much on both sides and loop without a jump`() {
        // When
        val tilts = phases.map(::glassTilt)

        // Then
        assertThat(tilts.max()).isCloseTo(15f, within(0.1f))
        assertThat(tilts.min()).isCloseTo(-15f, within(0.1f))
        assertThat(tilts.last()).isCloseTo(tilts.first(), within(0.01f))
    }

    @Test
    fun `given falling drops, when the loop plays, then no drop should ever move up`() {
        repeat(3) { index ->
            // When
            val bottoms = phases.mapNotNull { fallingDropFrame(index, it)?.bottom }

            // Then
            assertThat(bottoms).isNotEmpty().isSorted()
        }
    }

    @Test
    fun `given falling drops, when the loop plays, then should appear and leave from first to last`() {
        // When
        val visiblePhases = (0..2).map { index -> phases.filter { fallingDropFrame(index, it) != null } }

        // Then
        assertThat(visiblePhases.map { it.first() }).isSorted().doesNotHaveDuplicates()
        assertThat(visiblePhases.map { it.last() }).isSorted().doesNotHaveDuplicates()
    }

    @Test
    fun `given falling drops, when the loop restarts, then no drop should be visible`() {
        // When
        val frames = listOf(0f, 1f).flatMap { phase -> (0..2).map { fallingDropFrame(it, phase) } }

        // Then
        assertThat(frames).containsOnlyNulls()
    }

    @Test
    fun `given animations are off, when showing the still falling drops, then all three should be at rest`() {
        // When
        val frames = (0..2).map { fallingDropFrame(it, LoadingLoop.FallingDrops.stillPhase) }

        // Then
        assertThat(frames).allSatisfy { frame ->
            assertThat(frame?.bottom).isEqualTo(16f)
            assertThat(frame?.squash).isCloseTo(0f, within(0.001f))
            assertThat(frame?.alpha).isEqualTo(1f)
        }
    }

    @Test
    fun `given a drop above water, when it touches the surface, then ripples should replace it`() {
        // When
        val falling = 0.2f
        val spreading = 0.7f

        // Then
        assertThat(rippleDropFrame(falling)?.bottom).isBetween(8f, 19f)
        assertThat(rippleGrowths(falling)).containsOnly(0f)
        assertThat(rippleDropFrame(spreading)).isNull()
        assertThat(rippleGrowths(spreading)).allSatisfy { assertThat(it).isBetween(0.1f, 0.9f) }
    }

    @Test
    fun `given ripples, when the loop ends, then both should have fully spread`() {
        // When
        val growths = rippleGrowths(1f)

        // Then
        assertThat(growths).allSatisfy { assertThat(it).isCloseTo(1f, within(0.001f)) }
    }

    @Test
    fun `given a droplet, when progress changes, then water should go from below it to above it`() {
        // When
        val tops = listOf(0f, 0.5f, 1f).map { dropletWaterTop(it, WAVE_HEIGHT) }

        // Then
        assertThat(tops).containsExactly(23f, 12.5f, 2f)
    }

    @Test
    fun `given a droplet, when progress is out of range, then water should stay within its bounds`() {
        // When
        val tops = listOf(-1f, 2f).map { dropletWaterTop(it, WAVE_HEIGHT) }

        // Then
        assertThat(tops).containsExactly(23f, 2f)
    }
}
