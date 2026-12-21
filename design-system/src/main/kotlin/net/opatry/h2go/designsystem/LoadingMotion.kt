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

import androidx.compose.animation.core.InfiniteRepeatableSpec
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.keyframes
import kotlin.math.PI
import kotlin.math.sin

/*
 * Motion of the loading indicators, as pure functions of the phase of their loop, from 0 to 1.
 * Lengths are in the 24 x 24 viewport the indicators are drawn in.
 */

/**
 * One loop of an indicator. [stillPhase] is the moment shown when the device has animations turned off, so it must be
 * one where the indicator is recognizable.
 */
internal enum class LoadingLoop(val durationMillis: Int, val stillPhase: Float) {
    RockingGlass(durationMillis = 3_600, stillPhase = 0.125f),
    FillingDroplet(durationMillis = 2_400, stillPhase = 0f),
    DropRipple(durationMillis = 1_600, stillPhase = 0.75f),
    FallingDrops(durationMillis = 2_400, stillPhase = 0.46f),
}

/**
 * Runs the phase from 0 to 1, for an animation whose target value is [LoadingLoop.stillPhase]: Compose jumps to the
 * target value of an infinite animation when animations are turned off.
 */
internal fun LoadingLoop.phaseSpec(): InfiniteRepeatableSpec<Float> = infiniteRepeatable(
    keyframes {
        durationMillis = this@phaseSpec.durationMillis
        0f at 0 using LinearEasing
        1f at this@phaseSpec.durationMillis
    },
)

private const val MAX_TILT_DEGREES = 15f
private const val TILTS_PER_LOOP = 2

/** Angle of the glass, in degrees. */
internal fun glassTilt(phase: Float): Float = MAX_TILT_DEGREES * sin(phase * TILTS_PER_LOOP * 2 * PI).toFloat()

/** A falling drop: position of its bottom, flattening (0 is none) and opacity. */
internal data class DropFrame(
    val bottom: Float,
    val squash: Float,
    val alpha: Float,
)

private const val DROP_START = 5f
private const val DROP_REST = 16f
private const val DROP_EXIT = 25f
private const val DROP_STAGGER = 0.092f
private const val FALL_DURATION = 0.158f
private const val LANDING_DURATION = 0.083f
private const val LANDING_SQUASH = 0.14f
private const val EXIT_START = 0.52f
private const val EXIT_DURATION = 0.15f
private const val APPEAR_FRACTION = 0.35f

/**
 * The drops land one after the other, wait, then fall away in the same order. A drop never moves up.
 *
 * @return `null` while the drop at [index] is not visible.
 */
internal fun fallingDropFrame(index: Int, phase: Float): DropFrame? {
    val dropPhase = phase - index * DROP_STAGGER
    val fall = progressOf(dropPhase, start = 0f, duration = FALL_DURATION)
    val exit = progressOf(dropPhase, start = EXIT_START, duration = EXIT_DURATION)
    if (fall <= 0f || exit >= 1f) return null

    val landing = progressOf(dropPhase, start = FALL_DURATION, duration = LANDING_DURATION)
    return DropFrame(
        bottom = DROP_START + (DROP_REST - DROP_START) * fall * fall + (DROP_EXIT - DROP_REST) * exit * exit,
        squash = LANDING_SQUASH * sin(landing * PI).toFloat(),
        alpha = (fall / APPEAR_FRACTION).coerceAtMost(1f) * (1 - exit * exit),
    )
}

private const val IMPACT = 0.4f
private const val SPLASH_START = 8f
private const val SPLASH_SURFACE = 19f
private const val SECOND_RIPPLE_START = 0.55f

/** The drop falling to the surface, or `null` once it has touched it. */
internal fun rippleDropFrame(phase: Float): DropFrame? {
    val fall = phase / IMPACT
    if (fall >= 1f) return null

    return DropFrame(
        bottom = SPLASH_START + (SPLASH_SURFACE - SPLASH_START) * fall * fall,
        squash = 0f,
        alpha = (fall / APPEAR_FRACTION).coerceAtMost(1f),
    )
}

/** Growth of both ripples, from 0 to 1. A ripple at 0 has not started. */
internal fun rippleGrowths(phase: Float): List<Float> = listOf(IMPACT, SECOND_RIPPLE_START).map { start ->
    progressOf(phase, start = start, duration = 1f - start)
}

private const val DROPLET_TOP = 3f
private const val DROPLET_BOTTOM = 22f

/** Top of the water in a droplet filled to [progress]: the wave is out of sight when empty and when full. */
internal fun dropletWaterTop(progress: Float, waveHeight: Float): Float {
    val empty = DROPLET_BOTTOM + waveHeight
    val full = DROPLET_TOP - waveHeight
    return empty + (full - empty) * progress.coerceIn(0f, 1f)
}

private fun progressOf(phase: Float, start: Float, duration: Float): Float {
    val progress = (phase - start) / duration
    return progress.coerceIn(0f, 1f)
}
