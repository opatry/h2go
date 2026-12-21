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

package net.opatry.h2go.app.navigation

import androidx.compose.animation.ContentTransform
import androidx.compose.animation.EnterExitState
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateDp
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.navigation3.runtime.NavEntryDecorator
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.contains
import androidx.navigation3.runtime.metadata
import androidx.navigation3.ui.LocalNavAnimatedContentScope
import androidx.navigation3.ui.NavDisplay
import androidx.navigationevent.NavigationEvent
import net.opatry.h2go.designsystem.H2GoMotion
import net.opatry.h2go.designsystem.cornerRadius

private val floatSpec = tween<Float>(durationMillis = H2GoMotion.SCREEN, easing = FastOutSlowInEasing)
private val intSpec = tween<IntOffset>(durationMillis = H2GoMotion.SCREEN, easing = FastOutSlowInEasing)

// The lift completes in the first half of the timeline: predictive back is seeked with the finger and
// committed well before the swipe ends, so the card must already be lifted at mid-drag.
private val liftSpec = tween<Dp>(durationMillis = H2GoMotion.SCREEN / LIFT_DIVISOR, easing = LinearEasing)

private const val EXIT_SCALE = 0.94f
private const val PEEK_DIVISOR = 4
private const val LIFT_DIVISOR = 2
private const val CENTER_FRACTION = 0.5f
private val SHADOW_ELEVATION = 12.dp
private val LeftAnchor = TransformOrigin(0f, CENTER_FRACTION)
private val RightAnchor = TransformOrigin(1f, CENTER_FRACTION)

/** A screen opened on top of the previous one. */
internal fun pushTransition(): ContentTransform =
    slideInHorizontally(intSpec) { it } togetherWith slideOutHorizontally(intSpec) { -it / PEEK_DIVISOR }

private fun popExit(anchor: TransformOrigin): ExitTransition =
    slideOutHorizontally(intSpec) { it } + scaleOut(floatSpec, targetScale = EXIT_SCALE, transformOrigin = anchor)

/** Back from a screen opened by a push. */
internal fun popTransition(): ContentTransform =
    slideInHorizontally(intSpec) { -it / PEEK_DIVISOR } togetherWith popExit(RightAnchor)

/** Back gesture in progress: the leaving screen follows the edge it was swiped from. */
internal fun predictivePopTransition(edge: Int): ContentTransform {
    val anchor = when (edge) {
        NavigationEvent.EDGE_LEFT -> LeftAnchor
        else -> RightAnchor
    }
    return slideInHorizontally(intSpec) { -it / PEEK_DIVISOR } togetherWith popExit(anchor)
}

internal fun fadeThroughTransition(): ContentTransform = fadeIn(floatSpec) togetherWith fadeOut(floatSpec)

/** Top-level screens switch by cross-fade, they are peers rather than steps of a path. */
internal fun peerTransitions(): Map<String, Any> = metadata {
    put(NavDisplay.TransitionKey) { fadeThroughTransition() }
    put(NavDisplay.PopTransitionKey) { fadeThroughTransition() }
    put(NavDisplay.PredictivePopTransitionKey) { fadeThroughTransition() }
}

/**
 * Keeps the screens that leave during a push or pop drawn as a card: rounded with the large shape
 * token and lifted by a shadow. Peers cross-fade flat, so they get no card.
 */
@Composable
internal fun rememberDisappearingDecorator(): NavEntryDecorator<NavKey> = remember {
    NavEntryDecorator { entry ->
        if (NavDisplay.TransitionKey in entry.metadata) {
            entry.Content()
        } else {
            LocalNavAnimatedContentScope.current.DisappearingScreenContainer {
                entry.Content()
            }
        }
    }
}

@Composable
private fun androidx.compose.animation.AnimatedVisibilityScope.DisappearingScreenContainer(
    content: @Composable () -> Unit,
) {
    val cardCorner = MaterialTheme.shapes.large.cornerRadius()
    val cornerRadius = transition.animateDp(
        transitionSpec = { liftSpec },
        label = "cornerRadius",
    ) { state ->
        if (state == EnterExitState.PostExit) cardCorner else 0.dp
    }
    val shadowElevation = transition.animateDp(
        transitionSpec = { liftSpec },
        label = "shadowElevation",
    ) { state ->
        if (state == EnterExitState.PostExit) SHADOW_ELEVATION else 0.dp
    }
    Box(
        // read in the layer: the card changes on every frame of the transition, without recomposing the screen
        modifier = Modifier.graphicsLayer {
            this.shadowElevation = shadowElevation.value.toPx()
            shape = RoundedCornerShape(cornerRadius.value)
            clip = shadowElevation.value > 0.dp
        },
    ) {
        content()
    }
}
