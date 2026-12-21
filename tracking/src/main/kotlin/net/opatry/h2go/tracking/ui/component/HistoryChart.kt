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

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import kotlinx.datetime.LocalDate
import net.opatry.h2go.tracking.presentation.HistoryBar
import kotlin.math.max

private const val BAR_WIDTH_FRACTION = 0.7f
private const val TARGET_DASH_LENGTH = 10f
private const val GROW_DURATION_MILLIS = 600
private val BarHorizontalPadding = 2.dp
private val BarCornerRadius = 4.dp
private val LabelHeight = 24.dp
private val LabelTopPadding = 4.dp
private val TargetStrokeWidth = 2.dp
private val TargetDash = PathEffect.dashPathEffect(floatArrayOf(TARGET_DASH_LENGTH, TARGET_DASH_LENGTH))

/**
 * Bars of consumption, one column per entry. Bars that met their target stand out, and the target of each entry is
 * drawn across its column. Entries without data have no bar.
 */
@Suppress("LongParameterList") // the labels, the descriptions and the selection are all needed to draw a bar
@Composable
fun HistoryChart(
    bars: List<HistoryBar>,
    labelOf: (LocalDate) -> String,
    describe: @Composable (HistoryBar) -> String,
    selectedDate: LocalDate?,
    onSelect: (LocalDate) -> Unit,
    modifier: Modifier = Modifier,
) {
    val maxVolume = max(1, bars.maxOfOrNull { max(it.consumedVolume ?: 0, it.target ?: 0) } ?: 0)
    Column(modifier = modifier) {
        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
            Row(modifier = Modifier.fillMaxSize()) {
                bars.forEach { bar ->
                    BarColumn(
                        bar = bar,
                        maxVolume = maxVolume,
                        label = labelOf(bar.date),
                        description = describe(bar),
                        isSelected = bar.date == selectedDate,
                        onSelect = onSelect,
                        modifier = Modifier.weight(1f).fillMaxHeight(),
                    )
                }
            }
            TargetLines(
                bars = bars,
                maxVolume = maxVolume,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.fillMaxSize(),
            )
        }
    }
}

@Suppress("LongParameterList") // a bar needs its data, its texts and its selection
@Composable
private fun BarColumn(
    bar: HistoryBar,
    maxVolume: Int,
    label: String,
    description: String,
    isSelected: Boolean,
    onSelect: (LocalDate) -> Unit,
    modifier: Modifier,
) {
    val consumed = bar.consumedVolume
    // Bars grow from the baseline to their height once they are on screen, and again when their data changes.
    var isOnScreen by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { isOnScreen = true }
    val targetFraction = if (isOnScreen && consumed != null) consumed.toFloat() / maxVolume else 0f
    val fraction by animateFloatAsState(
        targetValue = targetFraction,
        animationSpec = tween(durationMillis = GROW_DURATION_MILLIS),
        label = "barFraction",
    )
    Column(
        modifier = modifier
            .clickable(enabled = consumed != null, role = Role.Button) { onSelect(bar.date) }
            .semantics { contentDescription = description },
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            modifier = Modifier.weight(1f).fillMaxWidth(),
            contentAlignment = Alignment.BottomCenter,
        ) {
            if (consumed != null) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(BAR_WIDTH_FRACTION)
                        .fillMaxHeight(fraction)
                        .padding(horizontal = BarHorizontalPadding)
                        .background(
                            color = barColor(isSelected, isMet = bar.target != null && consumed >= bar.target),
                            shape = RoundedCornerShape(topStart = BarCornerRadius, topEnd = BarCornerRadius),
                        ),
                )
            }
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            textAlign = TextAlign.Center,
            maxLines = 1,
            modifier = Modifier.height(LabelHeight).padding(top = LabelTopPadding),
        )
    }
}

@Composable
private fun barColor(isSelected: Boolean, isMet: Boolean): Color = when {
    isSelected -> MaterialTheme.colorScheme.tertiary
    isMet -> MaterialTheme.colorScheme.primary
    else -> MaterialTheme.colorScheme.primaryContainer
}

@Composable
private fun TargetLines(
    bars: List<HistoryBar>,
    maxVolume: Int,
    color: Color,
    modifier: Modifier,
) {
    // One horizontal segment per entry, at its own target, across the full width.
    Canvas(modifier = modifier) {
        val columnWidth = size.width / max(1, bars.size)
        val path = Path()
        bars.forEachIndexed { index, bar ->
            if (bar.target != null) {
                val y = size.height * (1 - bar.target.toFloat() / maxVolume)
                val left = index * columnWidth
                path.moveTo(left, y)
                path.lineTo(left + columnWidth, y)
            }
        }
        drawPath(path = path, color = color, style = Stroke(width = TargetStrokeWidth.toPx(), pathEffect = TargetDash))
    }
}
