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

package net.opatry.h2go.tracking.ui.component

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import net.opatry.h2go.designsystem.H2GoTheme
import net.opatry.h2go.designsystem.water

// a full day stops below the top bar
private const val FULL_HEIGHT_FRACTION = 0.84f
private const val WAVE_PERIOD_MILLIS = 4_500
private val WaveLength = 200.dp
private val WaveHeight = 7.dp

/**
 * Water filling the background up to [level], from 0 to 1, with a moving surface.
 *
 * Both animations are only read when drawing, so a frame never recomposes anything. They follow the animation
 * settings of the device: with animations off, the level jumps and the surface stays still.
 */
@Composable
internal fun WaterBackground(
    level: Float,
    modifier: Modifier = Modifier,
) {
    val color = MaterialTheme.colorScheme.water
    val animatedLevel by animateFloatAsState(
        targetValue = level,
        animationSpec = spring(dampingRatio = Spring.DampingRatioLowBouncy, stiffness = Spring.StiffnessLow),
        label = "waterLevel",
    )
    // no frame is requested for an empty background
    val wavePhase by if (level > 0f) rememberWavePhase() else remember { mutableFloatStateOf(0f) }
    Spacer(
        modifier = modifier
            .fillMaxSize()
            .drawWithCache {
                val waveLength = WaveLength.toPx()
                val water = waterPath(size.width + waveLength, size.height, waveLength, WaveHeight.toPx())
                onDrawBehind {
                    if (animatedLevel > 0f) {
                        val top = size.height * (1 - animatedLevel * FULL_HEIGHT_FRACTION)
                        translate(left = -wavePhase * waveLength, top = top) {
                            drawPath(water, color)
                        }
                    }
                }
            },
    )
}

@Composable
private fun rememberWavePhase(): State<Float> = rememberInfiniteTransition(label = "wave").animateFloat(
    initialValue = 0f,
    targetValue = 1f,
    animationSpec = infiniteRepeatable(tween(WAVE_PERIOD_MILLIS, easing = LinearEasing)),
    label = "wavePhase",
)

private fun waterPath(width: Float, height: Float, waveLength: Float, waveHeight: Float) = Path().apply {
    val halfWave = waveLength / 2
    moveTo(0f, 0f)
    var x = 0f
    var crest = -waveHeight
    while (x < width) {
        // the control point is twice as far as the curve goes
        relativeQuadraticTo(halfWave / 2, crest * 2, halfWave, 0f)
        x += halfWave
        crest = -crest
    }
    lineTo(x, height)
    lineTo(0f, height)
    close()
}

@PreviewLightDark
@Composable
private fun WaterBackgroundPreview() {
    H2GoTheme {
        Surface {
            WaterBackground(level = 0.5f)
        }
    }
}
