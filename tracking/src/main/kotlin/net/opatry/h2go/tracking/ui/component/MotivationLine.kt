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

import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import net.opatry.h2go.designsystem.H2GoMotion
import net.opatry.h2go.designsystem.component.HydrationMessage
import net.opatry.h2go.tracking.R
import net.opatry.h2go.tracking.presentation.TodayMotivation
import net.opatry.lucideicons.Bubbles
import net.opatry.lucideicons.CircleFadingCheck
import net.opatry.lucideicons.Droplet
import net.opatry.lucideicons.GlassWater
import net.opatry.lucideicons.LucideIcons
import net.opatry.lucideicons.Milestone
import net.opatry.lucideicons.Moon
import net.opatry.lucideicons.PartyPopper
import net.opatry.lucideicons.Sunrise
import net.opatry.lucideicons.Trophy

private val MotivationLineHeight = 24.dp

/** Test tag of the message, present only while the message is shown. */
internal const val MOTIVATION_TEXT_TAG = "motivationText"

private const val ENCOURAGEMENT_HOLD_MILLIS = 5_000L

@Composable
fun MotivationLine(motivation: TodayMotivation?) {
    // Keyed on the message: a new message is shown again, then an encouragement fades out on its own.
    // Advice stays, it carries the info button.
    var shown by remember(motivation) { mutableStateOf(true) }
    LaunchedEffect(motivation) {
        if (motivation != null && !motivation.isAdvice) {
            delay(ENCOURAGEMENT_HOLD_MILLIS)
            shown = false
        }
    }
    // The line keeps its height when hidden, so the content below does not jump
    Crossfade(
        targetState = motivation.takeIf { shown },
        animationSpec = tween(H2GoMotion.SHORT),
        label = "motivation",
    ) { message ->
        Box(
            modifier = Modifier
                .padding(start = 16.dp, top = 12.dp, end = 16.dp)
                .fillMaxWidth()
                .defaultMinSize(minHeight = MotivationLineHeight),
        ) {
            if (message != null) {
                HydrationMessage(
                    text = stringResource(message.textRes()),
                    icon = message.icon(),
                    showsInfoButton = message.isAdvice,
                    modifier = Modifier.testTag(MOTIVATION_TEXT_TAG),
                )
            }
        }
    }
}

internal fun TodayMotivation.icon(): ImageVector = when (this) {
    TodayMotivation.BehindFirst,
    TodayMotivation.BehindSecond,
    TodayMotivation.BehindThird,
    -> LucideIcons.GlassWater
    TodayMotivation.OnPaceFirst -> LucideIcons.Droplet
    TodayMotivation.OnPaceSecond -> LucideIcons.CircleFadingCheck
    TodayMotivation.OnPaceThird -> LucideIcons.Milestone
    TodayMotivation.GoalReachedFirst -> LucideIcons.Trophy
    TodayMotivation.GoalReachedSecond -> LucideIcons.PartyPopper
    TodayMotivation.GoalReachedThird -> LucideIcons.Sunrise
    TodayMotivation.AdviceRising -> LucideIcons.Bubbles
    TodayMotivation.AdvicePeak -> LucideIcons.Moon
}

internal fun TodayMotivation.textRes(): Int = when (this) {
    TodayMotivation.BehindFirst -> R.string.tracking_motivation_behind_1
    TodayMotivation.BehindSecond -> R.string.tracking_motivation_behind_2
    TodayMotivation.BehindThird -> R.string.tracking_motivation_behind_3
    TodayMotivation.OnPaceFirst -> R.string.tracking_motivation_on_pace_1
    TodayMotivation.OnPaceSecond -> R.string.tracking_motivation_on_pace_2
    TodayMotivation.OnPaceThird -> R.string.tracking_motivation_on_pace_3
    TodayMotivation.GoalReachedFirst -> R.string.tracking_motivation_goal_1
    TodayMotivation.GoalReachedSecond -> R.string.tracking_motivation_goal_2
    TodayMotivation.GoalReachedThird -> R.string.tracking_motivation_goal_3
    TodayMotivation.AdviceRising -> R.string.tracking_advice_rising
    TodayMotivation.AdvicePeak -> R.string.tracking_advice_peak
}

private val TodayMotivation.isAdvice: Boolean
    get() = this == TodayMotivation.AdviceRising || this == TodayMotivation.AdvicePeak
