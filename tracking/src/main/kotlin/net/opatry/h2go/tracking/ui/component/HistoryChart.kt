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

import androidx.annotation.StringRes
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.lerp
import kotlinx.coroutines.launch
import kotlinx.datetime.LocalDate
import net.opatry.h2go.designsystem.H2GoMotion
import net.opatry.h2go.designsystem.chartSelection
import net.opatry.h2go.designsystem.progress
import net.opatry.h2go.designsystem.targetReached
import net.opatry.h2go.tracking.R
import net.opatry.h2go.tracking.presentation.HistoryBar
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

private const val BAR_WIDTH_FRACTION = 0.65f
private const val BAND_INITIAL_WIDTH_FRACTION = 0.5f
private val BarCornerRadius = 4.dp
private val LabelHeight = 28.dp
private val TargetStrokeWidth = 2.dp
private val TargetOutlineWidth = 2.dp

// The target line and its outline fit above the bars when the target is the highest value.
private val BarsTopPadding = 4.dp
private val BandCornerRadius = 10.dp

// Wide enough for the label of a day in the narrow columns of a month.
private val BandMinWidth = 20.dp

// Keeps the band of the first and last columns inside the chart.
private val ColumnsHorizontalPadding = 5.dp

/**
 * Bars of consumption, one column per entry. Bars that met their target stand out, and the target of each entry is
 * drawn across its column. Entries without data have no bar. A band behind the selected column slides from one
 * selection to the next. Made for a `surfaceContainer` background.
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
    growsIn: Boolean = false,
) {
    val maxVolume = max(1, bars.maxOfOrNull { max(it.consumedVolume ?: 0, it.target ?: 0) } ?: 0)
    Box(modifier = modifier.padding(horizontal = ColumnsHorizontalPadding)) {
        // Another period has other columns: its selection appears in place rather than sliding from the previous one.
        key(bars.firstOrNull()?.date, bars.size) {
            SelectionBand(
                selectedIndex = bars.indexOfFirst { it.date == selectedDate },
                columnCount = bars.size,
                modifier = Modifier.matchParentSize(),
            )
        }
        Row(modifier = Modifier.fillMaxSize()) {
            bars.forEach { bar ->
                BarColumn(
                    bar = bar,
                    maxVolume = maxVolume,
                    label = labelOf(bar.date),
                    description = describe(bar),
                    isSelected = bar.date == selectedDate,
                    onSelect = onSelect,
                    growsIn = growsIn,
                    modifier = Modifier.weight(1f).fillMaxHeight(),
                )
            }
        }
        TargetLines(
            bars = bars,
            maxVolume = maxVolume,
            modifier = Modifier.matchParentSize().padding(top = BarsTopPadding, bottom = LabelHeight),
        )
    }
}

@Composable
private fun SelectionBand(
    selectedIndex: Int,
    columnCount: Int,
    modifier: Modifier,
) {
    val color = MaterialTheme.colorScheme.chartSelection
    val position = remember { Animatable(selectedIndex.toFloat()) }
    val presence = remember { Animatable(0f) }
    LaunchedEffect(selectedIndex) {
        // Without a selection (-1) the band fades out in place; the next one then appears where it is.
        val isSelected = selectedIndex >= 0
        launch { presence.animateTo(if (isSelected) 1f else 0f, tween(H2GoMotion.SHORT)) }
        if (isSelected) {
            if (presence.value == 0f) position.snapTo(selectedIndex.toFloat())
            position.animateTo(selectedIndex.toFloat(), spring(stiffness = Spring.StiffnessMediumLow))
        }
    }
    Canvas(modifier = modifier) {
        if (presence.value > 0f) {
            val columnWidth = size.width / max(1, columnCount)
            val width = max(columnWidth, BandMinWidth.toPx()) *
                lerp(BAND_INITIAL_WIDTH_FRACTION, 1f, presence.value)
            drawRoundRect(
                color = color,
                topLeft = Offset(x = (position.value + 1f / 2) * columnWidth - width / 2, y = 0f),
                size = Size(width, size.height),
                cornerRadius = CornerRadius(BandCornerRadius.toPx()),
                alpha = presence.value,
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
    growsIn: Boolean,
    modifier: Modifier,
) {
    val consumed = bar.consumedVolume
    val targetFraction = if (consumed != null) consumed.toFloat() / maxVolume else 0f
    val fraction = remember { Animatable(if (growsIn) 0f else targetFraction) }
    LaunchedEffect(targetFraction) { fraction.animateTo(targetFraction, tween(H2GoMotion.FILL)) }
    val color = barColor(isMet = consumed != null && bar.target != null && consumed >= bar.target)
    Column(
        modifier = modifier
            // the band shows the tap: a ripple would be a second signal, cut to the narrow column
            .clickable(
                interactionSource = null,
                indication = null,
                enabled = consumed != null,
                role = Role.Button,
            ) { onSelect(bar.date) }
            .semantics {
                contentDescription = description
                selected = isSelected
            },
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Spacer(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(top = BarsTopPadding)
                .drawBehind { drawBar(fraction.value, color) },
        )
        // A label may be wider than its column: it is centred on the column and never wrapped or cut.
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = with(MaterialTheme.colorScheme) { if (isSelected) onSurface else onSurfaceVariant },
            fontWeight = if (isSelected) FontWeight.ExtraBold else null,
            textAlign = TextAlign.Center,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Visible,
            modifier = Modifier
                .height(LabelHeight)
                .wrapContentSize(Alignment.Center, unbounded = true),
        )
    }
}

// Drawn rather than laid out: a month has 31 bars that change on every frame while they grow.
private fun DrawScope.drawBar(fraction: Float, color: Color) {
    if (fraction <= 0f) return
    val width = size.width * BAR_WIDTH_FRACTION
    val height = size.height * fraction
    val left = (size.width - width) / 2
    val corner = CornerRadius(min(BarCornerRadius.toPx(), min(width / 2, height)))
    val bar = RoundRect(
        rect = Rect(left = left, top = size.height - height, right = left + width, bottom = size.height),
        topLeft = corner,
        topRight = corner,
    )
    drawPath(Path().apply { addRoundRect(bar) }, color)
}

@Composable
private fun barColor(isMet: Boolean): Color =
    with(MaterialTheme.colorScheme) { if (isMet) targetReached else progress }

@Composable
private fun TargetLines(
    bars: List<HistoryBar>,
    maxVolume: Int,
    modifier: Modifier,
) {
    val color = MaterialTheme.colorScheme.onSurface
    val outline = MaterialTheme.colorScheme.surfaceContainer
    // One line per run of days sharing a target. An outline in the background colour separates it from the bars.
    Canvas(modifier = modifier) {
        val columnWidth = size.width / max(1, bars.size)
        val path = Path()
        targetRuns(bars).forEach { run ->
            val y = size.height * (1 - run.target.toFloat() / maxVolume)
            path.moveTo(run.first * columnWidth, y)
            path.lineTo((run.last + 1) * columnWidth, y)
        }
        drawPath(path, color = outline, style = Stroke(width = (TargetStrokeWidth + TargetOutlineWidth * 2).toPx()))
        drawPath(path, color = color, style = Stroke(width = TargetStrokeWidth.toPx()))
    }
}

/** What the colors and the line of a [HistoryChart] mean. */
@Composable
fun HistoryChartLegend(modifier: Modifier = Modifier) {
    FlowRow(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        val barKey = DpSize(12.dp, 12.dp)
        val barShape = RoundedCornerShape(3.dp)
        LegendItem(R.string.tracking_history_legend_reached, barColor(isMet = true), barKey, barShape)
        LegendItem(R.string.tracking_history_legend_below, barColor(isMet = false), barKey, barShape)
        LegendItem(
            labelRes = R.string.tracking_history_legend_target,
            color = MaterialTheme.colorScheme.onSurface,
            keySize = DpSize(16.dp, TargetStrokeWidth),
            keyShape = RectangleShape,
        )
    }
}

@Composable
private fun LegendItem(@StringRes labelRes: Int, color: Color, keySize: DpSize, keyShape: Shape) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Box(modifier = Modifier.size(keySize).background(color, keyShape))
        Text(
            text = stringResource(labelRes),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

private const val MONTH_LABEL_EVERY = 5

/**
 * Whether a [day] of a month has a label. Its columns are too narrow to label each day: only every fifth is. The
 * [selectedDay] always is, and its neighbours are not, as the two labels would touch.
 */
internal fun isMonthDayLabelled(day: Int, selectedDay: Int?): Boolean = when {
    day == selectedDay -> true
    selectedDay != null && abs(day - selectedDay) == 1 -> false
    else -> day == 1 || day % MONTH_LABEL_EVERY == 0
}

/** Consecutive entries, from [first] to [last] included, that share the same [target]. */
internal data class TargetRun(val first: Int, val last: Int, val target: Int)

/** Groups the entries by the target they share: a run breaks where the target changes or an entry has none. */
internal fun targetRuns(bars: List<HistoryBar>): List<TargetRun> {
    val runs = mutableListOf<TargetRun>()
    for (index in bars.indices) {
        val target = bars[index].target ?: continue
        val last = runs.lastOrNull()
        if (last != null && last.last == index - 1 && last.target == target) {
            runs[runs.lastIndex] = last.copy(last = index)
        } else {
            runs.add(TargetRun(first = index, last = index, target = target))
        }
    }
    return runs
}
