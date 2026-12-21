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

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.EnterExitState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.IntOffset
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import net.opatry.h2go.designsystem.H2GoMotion
import net.opatry.h2go.tracking.presentation.HistoryUiState
import kotlin.math.roundToInt

private const val SWIPE_THRESHOLD_FRACTION = 0.25f
private const val RESISTANCE = 0.3f

/** Where a period comes from when it replaces another one. */
internal enum class PeriodDirection { Previous, Next, None }

/** The next or previous period of a range slides in from its side. Another range has no side: it cross-fades. */
internal fun periodDirection(from: HistoryUiState.Ready, to: HistoryUiState.Ready): PeriodDirection = when {
    from.range != to.range -> PeriodDirection.None
    to.periodStart > from.periodStart -> PeriodDirection.Next
    to.periodStart < from.periodStart -> PeriodDirection.Previous
    else -> PeriodDirection.None
}

/**
 * Shows the period of [state] and moves to the previous or next one with a horizontal swipe. The period follows the
 * finger. However it changes, by a swipe, an arrow or another range, the transition is the same.
 */
@Composable
internal fun SwipeablePeriod(
    state: HistoryUiState.Ready,
    onShowPrevious: () -> Unit,
    onShowNext: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable (HistoryUiState.Ready) -> Unit,
) {
    val scope = rememberCoroutineScope()
    val currentOnShowPrevious by rememberUpdatedState(onShowPrevious)
    val currentOnShowNext by rememberUpdatedState(onShowNext)
    // Each period has its own offset, so that the one leaving starts from where the finger released it.
    var offset by remember { mutableStateOf(Animatable(0f)) }

    AnimatedContent(
        targetState = state,
        modifier = modifier
            .clipToBounds()
            .pointerInput(state.canGoPrevious, state.canGoNext) {
                detectHorizontalDragGestures(
                    onHorizontalDrag = { change, dragAmount ->
                        change.consume()
                        val isAllowed = if (dragAmount > 0) state.canGoPrevious else state.canGoNext
                        val factor = if (isAllowed) 1f else RESISTANCE
                        val dragged = offset
                        scope.launch { dragged.snapTo(dragged.value + dragAmount * factor) }
                    },
                    onDragEnd = {
                        when (state.swipeDirection(offset.value, threshold = size.width * SWIPE_THRESHOLD_FRACTION)) {
                            PeriodDirection.Previous -> currentOnShowPrevious()
                            PeriodDirection.Next -> currentOnShowNext()
                            PeriodDirection.None -> Unit
                        }
                        scope.release(offset)
                    },
                    onDragCancel = { scope.release(offset) },
                )
            },
        contentKey = { Triple(it.range, it.periodStart, it.hasData) },
        transitionSpec = {
            periodTransition(
                direction = periodDirection(from = initialState, to = targetState),
                released = offset.value.roundToInt(),
            )
        },
        label = "period",
    ) { shown ->
        val ownOffset = remember { Animatable(0f) }
        if (transition.targetState == EnterExitState.Visible) {
            SideEffect { offset = ownOffset }
            // A period that comes back before it was gone may still be off its place.
            LaunchedEffect(Unit) { ownOffset.animateTo(0f, tween(H2GoMotion.SHORT)) }
        }
        Box(modifier = Modifier.fillMaxSize().graphicsLayer { translationX = ownOffset.value }) {
            content(shown)
        }
    }
}

private fun HistoryUiState.Ready.swipeDirection(released: Float, threshold: Float): PeriodDirection = when {
    released > threshold && canGoPrevious -> PeriodDirection.Previous
    released < -threshold && canGoNext -> PeriodDirection.Next
    else -> PeriodDirection.None
}

private fun periodTransition(direction: PeriodDirection, released: Int): ContentTransform {
    val slide = tween<IntOffset>(H2GoMotion.SHORT)
    return when (direction) {
        PeriodDirection.Previous ->
            slideInHorizontally(slide) { released - it } togetherWith slideOutHorizontally(slide) { it }

        PeriodDirection.Next ->
            slideInHorizontally(slide) { released + it } togetherWith slideOutHorizontally(slide) { -it }

        PeriodDirection.None ->
            fadeIn(tween(H2GoMotion.SHORT)) togetherWith fadeOut(tween(H2GoMotion.SHORT))
    }
}

private fun CoroutineScope.release(offset: Animatable<Float, AnimationVector1D>) {
    // Added to the slide of a period that is leaving: it stays next to the one coming in.
    launch { offset.animateTo(0f, tween(H2GoMotion.SHORT)) }
}
