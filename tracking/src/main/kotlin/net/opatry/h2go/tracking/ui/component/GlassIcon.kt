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

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.lerp
import net.opatry.h2go.designsystem.H2GoTheme
import net.opatry.h2go.designsystem.progress

private const val VIEWPORT_WIDTH = 52f
private const val VIEWPORT_HEIGHT = 60f
private const val GLASS_OUTLINE = "M5 3H47L42.5 52a6 6 0 0 1-6 5.5H15.5a6 6 0 0 1-6-5.5Z"
private const val OUTLINE_WIDTH = 2f

// the water of a full glass stops a little below the rim
private const val FULL_WATER_TOP = 8.5f
private const val EMPTY_WATER_TOP = 58f
private const val GLASS_ALPHA = 0.55f

/** A glass filled to [fillLevel], from 0 (empty) to 1 (full). The level is only read when drawing. */
@Composable
internal fun GlassIcon(
    fillLevel: () -> Float,
    modifier: Modifier = Modifier,
) {
    val outline = remember { PathParser().parsePathString(GLASS_OUTLINE).toPath() }
    val glassColor = MaterialTheme.colorScheme.surface.copy(alpha = GLASS_ALPHA)
    val waterColor = MaterialTheme.colorScheme.progress
    val emptyOutlineColor = MaterialTheme.colorScheme.outline
    Canvas(modifier = modifier.size(VIEWPORT_WIDTH.dp, VIEWPORT_HEIGHT.dp)) {
        val level = fillLevel()
        scale(size.width / VIEWPORT_WIDTH, size.height / VIEWPORT_HEIGHT, pivot = Offset.Zero) {
            drawPath(outline, color = glassColor)
            if (level > 0f) {
                clipPath(outline) {
                    drawRect(
                        color = waterColor,
                        topLeft = Offset(0f, lerp(EMPTY_WATER_TOP, FULL_WATER_TOP, level)),
                        size = Size(VIEWPORT_WIDTH, VIEWPORT_HEIGHT),
                    )
                }
            }
            drawPath(
                path = outline,
                color = if (level > 0f) waterColor else emptyOutlineColor,
                style = Stroke(width = OUTLINE_WIDTH),
            )
        }
    }
}

@PreviewLightDark
@Composable
private fun GlassIconPreview() {
    H2GoTheme {
        Surface {
            Row(modifier = Modifier.padding(16.dp), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                GlassIcon(fillLevel = { 0f })
                GlassIcon(fillLevel = { 1f })
            }
        }
    }
}
