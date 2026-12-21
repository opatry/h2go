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

package net.opatry.detekt

import io.gitlab.arturbosch.detekt.api.CodeSmell
import io.gitlab.arturbosch.detekt.api.Config
import io.gitlab.arturbosch.detekt.api.Debt
import io.gitlab.arturbosch.detekt.api.Entity
import io.gitlab.arturbosch.detekt.api.Issue
import io.gitlab.arturbosch.detekt.api.Rule
import io.gitlab.arturbosch.detekt.api.Severity
import org.jetbrains.kotlin.psi.KtCallExpression
import org.jetbrains.kotlin.psi.KtLambdaArgument
import org.jetbrains.kotlin.psi.KtValueArgument
import org.jetbrains.kotlin.psi.psiUtil.getParentOfType

/**
 * Compose animations take their durations from `H2GoMotion`: no other duration in a `tween`, and no animation left on
 * the default timing of Compose. The period of an `infiniteRepeatable` is its own, and a `spring` has no duration.
 */
class MotionDurationRule(config: Config = Config.empty) : Rule(config) {
    private data class Timing(val name: String, val position: Int)

    private companion object {
        private const val ANIMATION_PACKAGE = "androidx.compose.animation"
        private const val TOKENS = "H2GoMotion."
        private val animateAsState = Regex("animate[A-Z][A-Za-z]*AsState")

        private val durations = listOf(Timing("durationMillis", 0), Timing("delayMillis", 1))

        private val firstSpec = listOf(Timing("animationSpec", 0))
        private val animatedSpec = listOf(Timing("animationSpec", 1))
        private val requiredTimings = mapOf(
            "AnimatedVisibility" to listOf(Timing("enter", 2), Timing("exit", 3)),
            "AnimatedContent" to listOf(Timing("transitionSpec", 2)),
            "Crossfade" to listOf(Timing("animationSpec", 2)),
            "animateContentSize" to firstSpec,
        ) + listOf(
            "fadeIn", "fadeOut", "scaleIn", "scaleOut",
            "slideIn", "slideInHorizontally", "slideInVertically",
            "slideOut", "slideOutHorizontally", "slideOutVertically",
            "expandIn", "expandHorizontally", "expandVertically",
            "shrinkOut", "shrinkHorizontally", "shrinkVertically",
        ).associateWith { firstSpec }
    }

    override val issue = Issue(
        id = "MotionDurationRule",
        severity = Severity.Style,
        description = "Animation durations come from H2GoMotion",
        debt = Debt.FIVE_MINS,
    )

    override fun visitCallExpression(expression: KtCallExpression) {
        super.visitCallExpression(expression)
        val usesAnimations = expression.containingKtFile.importDirectives
            .any { it.importPath?.pathStr.orEmpty().startsWith(ANIMATION_PACKAGE) }
        if (!usesAnimations) return

        val name = expression.calleeExpression?.text.orEmpty()
        if (name == "tween") {
            checkTween(expression)
        } else {
            checkDefaultTiming(name, expression)
        }
    }

    private fun checkTween(call: KtCallExpression) {
        if (call.isInInfiniteLoop()) return
        val given = durations.mapNotNull { call.argumentOf(it) }
        val hasDuration = call.argumentOf(durations.first()) != null
        if (!hasDuration || given.any { TOKENS !in it.text }) {
            call.report("Take the duration of this tween from H2GoMotion")
        }
    }

    private fun checkDefaultTiming(name: String, call: KtCallExpression) {
        val missing = timingsOf(name).filter { call.argumentOf(it) == null }
        if (missing.isNotEmpty()) {
            call.report("Set ${missing.joinToString(" and ") { it.name }} of $name, with a duration from H2GoMotion")
        }
    }

    private fun timingsOf(name: String): List<Timing> = requiredTimings[name]
        ?: if (animateAsState.matches(name)) animatedSpec else emptyList()

    private fun KtCallExpression.argumentOf(timing: Timing): KtValueArgument? {
        val arguments = valueArguments.filterNot { it is KtLambdaArgument }
        return arguments.find { it.getArgumentName()?.run { asName.asString() } == timing.name }
            ?: arguments.getOrNull(timing.position)?.takeUnless { it.isNamed() }
    }

    private fun KtCallExpression.isInInfiniteLoop(): Boolean =
        generateSequence(getParentOfType<KtCallExpression>(strict = true)) { it.getParentOfType(strict = true) }
            .any { it.calleeExpression?.text == "infiniteRepeatable" }

    private fun KtCallExpression.report(message: String) {
        report(CodeSmell(issue = issue, entity = Entity.from(this), message = message))
    }
}
