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

package net.opatry.detetk

import io.gitlab.arturbosch.detekt.api.Config
import io.gitlab.arturbosch.detekt.api.Finding
import io.gitlab.arturbosch.detekt.test.lint
import net.opatry.detekt.MotionDurationRule
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.ValueSource

class MotionDurationRuleTest {
    private fun messagesOf(call: String, import: String = "androidx.compose.animation.core.tween"): List<String> =
        MotionDurationRule(Config.empty).lint("import $import\n\nfun motion() { $call }").map(Finding::message)

    @ParameterizedTest
    @ValueSource(
        strings = [
            "tween<Float>()",
            "tween<Float>(300)",
            "tween<Float>(durationMillis = DURATION)",
            "tween<Float>(easing = LinearEasing)",
            "tween<Float>(H2GoMotion.SHORT, delayMillis = 100)",
            "tween<Float>(H2GoMotion.SHORT, 100)",
        ],
    )
    fun `given a tween, when a duration is not a token, then should report it`(call: String) {
        assertThat(messagesOf(call)).containsExactly("Take the duration of this tween from H2GoMotion")
    }

    @ParameterizedTest
    @ValueSource(
        strings = [
            "tween<Float>(H2GoMotion.SHORT)",
            "tween<Float>(durationMillis = H2GoMotion.SCREEN / 2, easing = LinearEasing)",
            "tween<Float>(H2GoMotion.SHORT, delayMillis = H2GoMotion.INDICATOR_DELAY)",
            "infiniteRepeatable(tween(4500, easing = LinearEasing))",
            "spring<Float>()",
            "fadeIn(spec)",
            "slideInHorizontally(spec) { it }",
            "fadeOut(animationSpec = spec)",
            "Modifier.animateContentSize(spec)",
            "animateFloatAsState(1f, spec)",
            "AnimatedVisibility(visible = true, enter = enter, exit = exit) {}",
            "AnimatedVisibility(true, Modifier, enter, exit) {}",
            "AnimatedContent(targetState = state, transitionSpec = { fade }) {}",
            "Crossfade(targetState = state, animationSpec = spec) {}",
        ],
    )
    fun `given an animation, when its timing is set, then should accept it`(call: String) {
        assertThat(messagesOf(call)).isEmpty()
    }

    @ParameterizedTest
    @ValueSource(
        strings = [
            "fadeIn()",
            "fadeOut(targetAlpha = 0.5f)",
            "slideInHorizontally { it }",
            "expandVertically()",
            "Modifier.animateContentSize()",
            "animateDpAsState(targetValue = 1.dp)",
            "AnimatedContent(targetState = state) {}",
            "Crossfade(state) {}",
        ],
    )
    fun `given an animation, when it is left on the default timing, then should report it`(call: String) {
        assertThat(messagesOf(call)).hasSize(1)
    }

    @Test
    fun `given an animated visibility, when only its enter is set, then should name what is missing`() {
        assertThat(messagesOf("AnimatedVisibility(visible = true, enter = enter) {}"))
            .containsExactly("Set exit of AnimatedVisibility, with a duration from H2GoMotion")
    }

    @Test
    fun `given a file without Compose animations, when a function has the same name, then should ignore it`() {
        assertThat(messagesOf("tween(300)", import = "com.example.tween")).isEmpty()
    }
}
