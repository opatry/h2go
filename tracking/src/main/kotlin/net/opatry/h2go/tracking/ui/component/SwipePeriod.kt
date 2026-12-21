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

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import kotlinx.coroutines.launch
import net.opatry.h2go.designsystem.H2GoMotion

private const val SWIPE_THRESHOLD_FRACTION = 0.25f
private const val RESISTANCE = 0.3f
private const val NO_DIRECTION = 0

/**
 * Swipe left or right to move to the next or previous period. The content follows the finger, then slides out and
 * the new period slides in from the side it comes from. A swipe past an edge (no older data, or today) is resisted.
 * [periodKey] changes when the period does: the new content is then shown from the side of the swipe.
 */
@Suppress("LongParameterList", "CognitiveComplexMethod") // the gesture state machine reads best in one place
@Composable
fun SwipeablePeriod(
    periodKey: Any,
    canGoPrevious: Boolean,
    canGoNext: Boolean,
    onShowPrevious: () -> Unit,
    onShowNext: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val scope = rememberCoroutineScope()
    val offset = remember { Animatable(0f) }
    var width by remember { mutableFloatStateOf(0f) }
    // Direction the next period comes from, in widths: -1 from the left, 1 from the right.
    var enterFrom by remember { mutableIntStateOf(NO_DIRECTION) }

    LaunchedEffect(periodKey) {
        if (enterFrom != NO_DIRECTION) {
            offset.snapTo(enterFrom * width)
            enterFrom = NO_DIRECTION
            offset.animateTo(0f, tween(durationMillis = H2GoMotion.SHORT))
        }
    }

    fun commit(direction: Int) {
        scope.launch {
            if (direction == NO_DIRECTION) {
                offset.animateTo(0f, tween(durationMillis = H2GoMotion.SHORT))
            } else {
                enterFrom = -direction
                offset.animateTo(direction * width, tween(durationMillis = H2GoMotion.SHORT))
                if (direction > 0) onShowPrevious() else onShowNext()
            }
        }
    }

    Box(
        modifier = modifier
            .onSizeChanged { width = it.width.toFloat() }
            .clipToBounds()
            .pointerInput(canGoPrevious, canGoNext) {
                detectHorizontalDragGestures(
                    onHorizontalDrag = { change, dragAmount ->
                        change.consume()
                        val factor = if (isAllowed(dragAmount, canGoPrevious, canGoNext)) 1f else RESISTANCE
                        scope.launch { offset.snapTo(offset.value + dragAmount * factor) }
                    },
                    onDragEnd = {
                        val threshold = width * SWIPE_THRESHOLD_FRACTION
                        commit(navigationDirection(offset.value, threshold, canGoPrevious, canGoNext))
                    },
                    onDragCancel = { commit(NO_DIRECTION) },
                )
            },
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer { translationX = offset.value },
        ) {
            content()
        }
    }
}

private fun isAllowed(dragAmount: Float, canGoPrevious: Boolean, canGoNext: Boolean): Boolean =
    if (dragAmount > 0) canGoPrevious else canGoNext

private fun navigationDirection(
    released: Float,
    threshold: Float,
    canGoPrevious: Boolean,
    canGoNext: Boolean,
): Int = when {
    released > threshold && canGoPrevious -> 1
    released < -threshold && canGoNext -> -1
    else -> NO_DIRECTION
}
