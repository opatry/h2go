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

package net.opatry.h2go.designsystem.component

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import net.opatry.h2go.designsystem.H2GoMotion
import net.opatry.h2go.designsystem.R

/**
 * Calm line under a daily goal above 3 L. It appears and disappears with the goal. [showsInfoButton] puts the
 * info icon next to it (onboarding); otherwise a "Learn more" link goes under it (Settings, already in a sheet).
 */
@Composable
fun VeryHighGoalAdvice(
    visible: Boolean,
    showsInfoButton: Boolean,
    modifier: Modifier = Modifier,
) {
    AnimatedVisibility(
        visible = visible,
        modifier = modifier,
        enter = fadeIn(tween(H2GoMotion.SHORT)) + expandVertically(tween(H2GoMotion.SHORT)),
        exit = fadeOut(tween(H2GoMotion.SHORT)) + shrinkVertically(tween(H2GoMotion.SHORT)),
    ) {
        Column(modifier = Modifier.padding(top = 8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = stringResource(R.string.design_system_very_high_goal),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )
                if (showsInfoButton) {
                    HydrationAdviceInfoButton()
                }
            }
            if (!showsInfoButton) {
                HydrationAdviceLearnMore()
            }
        }
    }
}

/** Link to the reference page, opened in a Custom Tab. */
@Composable
fun HydrationAdviceLearnMore(modifier: Modifier = Modifier) {
    val openUrl = LocalOpenUrl.current
    val referenceUrl = stringResource(R.string.design_system_advice_reference_url)
    TextButton(onClick = { openUrl(referenceUrl) }, modifier = modifier) {
        Text(text = stringResource(R.string.design_system_advice_learn_more))
    }
}
