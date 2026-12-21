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

// drawings are made of literal coordinates in their viewport
@file:Suppress("MagicNumber")

package net.opatry.h2go.designsystem.component

import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.progressSemantics
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import net.opatry.h2go.designsystem.BrandColor
import net.opatry.h2go.designsystem.DropFrame
import net.opatry.h2go.designsystem.H2GoTheme
import net.opatry.h2go.designsystem.LoadingLoop
import net.opatry.h2go.designsystem.dropletWaterTop
import net.opatry.h2go.designsystem.fallingDropFrame
import net.opatry.h2go.designsystem.glassTilt
import net.opatry.h2go.designsystem.phaseSpec
import net.opatry.h2go.designsystem.rippleDropFrame
import net.opatry.h2go.designsystem.rippleGrowths

private const val VIEWPORT = 24f
private const val GLASS = "M5 3H19L17.3 20.2A2 2 0 0 1 15.3 22H8.7A2 2 0 0 1 6.7 20.2Z"
private const val DROPLET =
    "M12 22a7 7 0 0 0 7-7c0-2-1-3.9-3-5.5s-3.5-4-4-6.5c-.5 2.5-2 4.9-4 6.5S5 13 5 15a7 7 0 0 0 7 7Z"
private const val DROPLET_CENTER_X = 12f
private const val DROPLET_BOTTOM = 22f

private const val WAVE_LENGTH = 14f
private const val WAVE_HEIGHT = 0.9f
private const val WAVES_PER_LOOP = 2
private const val DEEP_WATER_OFFSET = 3.5f
private const val DEEP_WATER_SHIFT = 5f

private const val GLASS_WATER_TOP = 10.5f
private val GlassPivot = Offset(12f, 13f)

private const val DROP_COUNT = 3
private const val FIRST_DROP_X = 4f
private const val DROP_SPACING = 8f
private const val DROP_SCALE = 0.4f

private const val RIPPLE_STROKE = 1.5f
private val RippleCenter = Offset(12f, 19f)
private val RippleStartRadius = Size(1f, 0.3f)
private val RippleEndRadius = Size(10f, 3.3f)

private const val MONO_CONTAINER_ALPHA = 0.35f
private const val MONO_WATER_ALPHA = 0.6f

private val LargeSize = 48.dp
private val RippleSize = 64.dp
private val InlineSize = 24.dp

/**
 * Loading indicators of the app, to use in place of the Material ones.
 *
 * - [FallingDrops]: inside a button, a row or any other small spot.
 * - [RockingGlass]: a screen or a large area is loading. The default choice when there is room.
 * - [DropRipple]: a calm, longer wait in an empty area.
 * - [FillingDroplet]: the progress is known.
 *
 * All follow the animation settings of the device, and show a still picture when animations are off.
 */
object H2GoLoadingIndicator {

    /** Colors of an indicator filled with water. See [multiColor] and [monoColor]. */
    @Immutable
    data class Colors(
        val container: Color,
        val water: Color,
        val deepWater: Color,
    )

    /** Brand blues, for an indicator on a surface or background color. */
    @Composable
    fun multiColor(): Colors {
        val scheme = MaterialTheme.colorScheme
        val isLight = scheme.surface.luminance() > 0.5f
        return Colors(
            container = if (isLight) scheme.primaryContainer else BrandColor.Ice,
            water = BrandColor.Aqua,
            deepWater = BrandColor.Ocean,
        )
    }

    /** Shades of a single [color], for an indicator on a colored container such as a primary one. */
    @Composable
    fun monoColor(color: Color = LocalContentColor.current): Colors = Colors(
        container = color.copy(alpha = color.alpha * MONO_CONTAINER_ALPHA),
        water = color.copy(alpha = color.alpha * MONO_WATER_ALPHA),
        deepWater = color,
    )

    /**
     * A glass that tilts while its water stays level, like the app icon.
     *
     * Use it when a screen or a large area is loading, at 48 dp or more.
     */
    @Composable
    fun RockingGlass(
        modifier: Modifier = Modifier,
        colors: Colors = multiColor(),
    ) {
        val glass = rememberPath(GLASS)
        val wave = remember { wavePath() }
        val phase = rememberPhase(LoadingLoop.RockingGlass)
        IndicatorCanvas(LargeSize, modifier.progressSemantics()) {
            val tilt = glassTilt(phase.value)
            rotate(degrees = tilt, pivot = GlassPivot) {
                drawPath(glass, colors.container)
                clipPath(glass) {
                    rotate(degrees = -tilt, pivot = GlassPivot) {
                        drawWater(wave, top = GLASS_WATER_TOP, phase = phase.value, colors = colors)
                    }
                }
            }
        }
    }

    /**
     * A droplet filled to [progress], from 0 to 1.
     *
     * Use it only when the progress is known: its level always means something. [progress] is only read when drawing
     * and for accessibility.
     */
    @Composable
    fun FillingDroplet(
        progress: () -> Float,
        modifier: Modifier = Modifier,
        colors: Colors = multiColor(),
    ) {
        val droplet = rememberPath(DROPLET)
        val wave = remember { wavePath() }
        val phase = rememberPhase(LoadingLoop.FillingDroplet)
        val semantics = Modifier.semantics(mergeDescendants = true) {
            progressBarRangeInfo = ProgressBarRangeInfo(progress().coerceIn(0f, 1f), 0f..1f)
        }
        IndicatorCanvas(LargeSize, modifier.then(semantics)) {
            drawPath(droplet, colors.container)
            clipPath(droplet) {
                val top = dropletWaterTop(progress(), WAVE_HEIGHT)
                drawWater(wave, top = top, phase = phase.value, colors = colors)
            }
        }
    }

    /**
     * A drop that falls on water and spreads in ripples.
     *
     * Use it for a calm wait in an empty area, at 64 dp or more: its thin lines get lost when small.
     */
    @Composable
    fun DropRipple(
        modifier: Modifier = Modifier,
        color: Color = MaterialTheme.colorScheme.primary,
    ) {
        val droplet = rememberPath(DROPLET)
        val phase = rememberPhase(LoadingLoop.DropRipple)
        IndicatorCanvas(RippleSize, modifier.progressSemantics()) {
            rippleDropFrame(phase.value)?.let { frame ->
                drawDrop(droplet, color, centerX = RippleCenter.x, frame = frame)
            }
            rippleGrowths(phase.value).filter { it > 0f }.forEach { growth -> drawRipple(growth, color) }
        }
    }

    /**
     * Three drops that land one after the other, then fall away in the same order.
     *
     * Use it in small spots such as a button or a row, around 24 dp. It takes the content color around it, so it
     * matches the label beside it, also when disabled.
     */
    @Composable
    fun FallingDrops(
        modifier: Modifier = Modifier,
        color: Color = LocalContentColor.current,
    ) {
        val droplet = rememberPath(DROPLET)
        val phase = rememberPhase(LoadingLoop.FallingDrops)
        IndicatorCanvas(InlineSize, modifier.progressSemantics()) {
            repeat(DROP_COUNT) { index ->
                fallingDropFrame(index, phase.value)?.let { frame ->
                    drawDrop(droplet, color, centerX = FIRST_DROP_X + index * DROP_SPACING, frame = frame)
                }
            }
        }
    }
}

@Composable
private fun rememberPath(pathData: String): Path = remember(pathData) {
    PathParser().parsePathString(pathData).toPath()
}

@Composable
private fun rememberPhase(loop: LoadingLoop): State<Float> {
    // a static preview shows the start of the loop, where some indicators are still empty
    if (LocalInspectionMode.current) return remember(loop) { mutableFloatStateOf(loop.stillPhase) }
    return rememberInfiniteTransition(label = "loading").animateFloat(
        initialValue = 0f,
        targetValue = loop.stillPhase,
        animationSpec = remember(loop) { loop.phaseSpec() },
        label = "loadingPhase",
    )
}

@Composable
private fun IndicatorCanvas(defaultSize: Dp, modifier: Modifier, onDraw: DrawScope.() -> Unit) {
    Spacer(
        modifier = modifier
            // a size set by the caller comes first, so it wins over the default one
            .size(defaultSize)
            .drawBehind {
                scale(size.minDimension / VIEWPORT, pivot = Offset.Zero, block = onDraw)
            },
    )
}

private fun DrawScope.drawWater(wave: Path, top: Float, phase: Float, colors: H2GoLoadingIndicator.Colors) {
    val shift = phase * WAVES_PER_LOOP % 1f * WAVE_LENGTH
    // both layers move in opposite directions
    translate(left = -shift, top = top) { drawPath(wave, colors.water) }
    translate(left = shift - WAVE_LENGTH - DEEP_WATER_SHIFT, top = top + DEEP_WATER_OFFSET) {
        drawPath(wave, colors.deepWater)
    }
}

private fun DrawScope.drawDrop(droplet: Path, color: Color, centerX: Float, frame: DropFrame) {
    val origin = Offset(DROPLET_CENTER_X, DROPLET_BOTTOM)
    withTransform(
        {
            translate(left = centerX - origin.x, top = frame.bottom - origin.y)
            scale(scaleX = DROP_SCALE * (1 + frame.squash), scaleY = DROP_SCALE * (1 - frame.squash), pivot = origin)
        },
    ) {
        drawPath(droplet, color, alpha = frame.alpha)
    }
}

private fun DrawScope.drawRipple(growth: Float, color: Color) {
    val radius = Size(
        width = RippleStartRadius.width + (RippleEndRadius.width - RippleStartRadius.width) * growth,
        height = RippleStartRadius.height + (RippleEndRadius.height - RippleStartRadius.height) * growth,
    )
    drawOval(
        color = color.copy(alpha = color.alpha * (1 - growth)),
        topLeft = RippleCenter - Offset(radius.width, radius.height),
        size = radius * 2f,
        style = Stroke(width = RIPPLE_STROKE),
    )
}

private fun wavePath(): Path = Path().apply {
    val halfWave = WAVE_LENGTH / 2
    // still covers the viewport when moved by a full wave
    val width = VIEWPORT + 2 * WAVE_LENGTH + DEEP_WATER_SHIFT
    moveTo(0f, 0f)
    var x = 0f
    var crest = -WAVE_HEIGHT
    while (x < width) {
        // the control point is twice as far as the curve goes
        relativeQuadraticTo(halfWave / 2, crest * 2, halfWave, 0f)
        x += halfWave
        crest = -crest
    }
    lineTo(x, VIEWPORT)
    lineTo(0f, VIEWPORT)
    close()
}

@PreviewLightDark
@Composable
private fun MultiColorLoadingPreview() {
    H2GoTheme {
        Surface {
            Row(modifier = Modifier.padding(16.dp), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                H2GoLoadingIndicator.RockingGlass()
                H2GoLoadingIndicator.FillingDroplet(progress = { 0.6f })
                H2GoLoadingIndicator.DropRipple()
                H2GoLoadingIndicator.FallingDrops()
            }
        }
    }
}

@PreviewLightDark
@Composable
private fun MonoColorLoadingPreview() {
    H2GoTheme {
        Surface(color = MaterialTheme.colorScheme.primary) {
            Row(modifier = Modifier.padding(16.dp), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                H2GoLoadingIndicator.RockingGlass(colors = H2GoLoadingIndicator.monoColor())
                H2GoLoadingIndicator.FillingDroplet(
                    progress = { 0.6f },
                    colors = H2GoLoadingIndicator.monoColor(),
                )
                H2GoLoadingIndicator.DropRipple(color = MaterialTheme.colorScheme.onPrimary)
                H2GoLoadingIndicator.FallingDrops()
            }
        }
    }
}
