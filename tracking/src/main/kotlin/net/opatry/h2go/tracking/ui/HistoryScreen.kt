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

package net.opatry.h2go.tracking.ui

import androidx.annotation.VisibleForTesting
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.tooling.preview.PreviewParameterProvider
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.datetime.LocalDate
import net.opatry.h2go.designsystem.H2GoMotion
import net.opatry.h2go.designsystem.H2GoTheme
import net.opatry.h2go.designsystem.component.H2GoEmptyState
import net.opatry.h2go.designsystem.component.H2GoScaffold
import net.opatry.h2go.designsystem.component.H2GoSegmentedControl
import net.opatry.h2go.designsystem.component.H2GoStateContent
import net.opatry.h2go.designsystem.component.H2GoTopBar
import net.opatry.h2go.designsystem.component.volumeText
import net.opatry.h2go.tracking.R
import net.opatry.h2go.tracking.presentation.HistoryBar
import net.opatry.h2go.tracking.presentation.HistoryRangeOption
import net.opatry.h2go.tracking.presentation.HistoryUiState
import net.opatry.h2go.tracking.presentation.HistoryViewModel
import net.opatry.h2go.tracking.presentation.previewHistoryState
import net.opatry.h2go.tracking.ui.HistoryScreenTestTag.CHART
import net.opatry.h2go.tracking.ui.HistoryScreenTestTag.PERIODS
import net.opatry.h2go.tracking.ui.component.DailyStats
import net.opatry.h2go.tracking.ui.component.HistoryChart
import net.opatry.h2go.tracking.ui.component.HistoryChartLegend
import net.opatry.h2go.tracking.ui.component.HistoryFormatters
import net.opatry.h2go.tracking.ui.component.PeriodNavigation
import net.opatry.h2go.tracking.ui.component.SelectedDay
import net.opatry.h2go.tracking.ui.component.SwipeablePeriod
import net.opatry.h2go.tracking.ui.component.rememberHistoryFormatters
import net.opatry.h2go.tracking.ui.component.weekNumber
import net.opatry.lucideicons.ChartColumnLight
import net.opatry.lucideicons.LucideIcons
import org.koin.androidx.compose.koinViewModel

@VisibleForTesting
object HistoryScreenTestTag {
    const val PERIODS = "HISTORY_PERIODS"
    const val CHART = "HISTORY_CHART"
}

private val ContentPadding = 16.dp
private val ChartCardPadding = 12.dp
private val SectionSpacing = 12.dp

// The empty message and its illustration fit too.
private val ChartCardMinHeight = 280.dp

@Composable
fun HistoryScreen(
    onBack: () -> Unit,
    onOpenDay: (LocalDate) -> Unit,
    viewModel: HistoryViewModel = koinViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    LifecycleResumeEffect(Unit) {
        viewModel.loadHistory()
        onPauseOrDispose {}
    }

    HistoryScreen(
        uiState = uiState,
        onSelectRange = viewModel::selectRange,
        onShowPrevious = viewModel::showPrevious,
        onShowNext = viewModel::showNext,
        onSelectBar = viewModel::selectBar,
        onDrillDown = viewModel::drillDown,
        onOpenDay = onOpenDay,
        onBack = onBack,
    )
}

@Suppress("LongParameterList") // one callback per action of the screen
@Composable
internal fun HistoryScreen(
    uiState: HistoryUiState,
    onSelectRange: (HistoryRangeOption) -> Unit,
    onShowPrevious: () -> Unit,
    onShowNext: () -> Unit,
    onSelectBar: (LocalDate) -> Unit,
    onDrillDown: (LocalDate) -> Unit,
    onOpenDay: (LocalDate) -> Unit,
    onBack: () -> Unit,
) {
    val scrollState = rememberScrollState()
    val topBarLifted by remember { derivedStateOf { scrollState.value > 0 } }
    H2GoScaffold(
        topBar = {
            H2GoTopBar(title = stringResource(R.string.tracking_history), lifted = topBarLifted, onBack = onBack)
        },
    ) { bottomPadding ->
        H2GoStateContent(state = uiState, modifier = Modifier.fillMaxSize()) { state ->
            when (state) {
                HistoryUiState.Idle -> Box(modifier = Modifier.fillMaxSize())
                is HistoryUiState.Ready -> HistoryContent(
                    state = state,
                    callbacks = HistoryCallbacks(
                        onSelectRange,
                        onShowPrevious,
                        onShowNext,
                        onSelectBar,
                        onDrillDown,
                        onOpenDay,
                    ),
                    scrollState = scrollState,
                    bottomPadding = bottomPadding,
                )
            }
        }
    }
}

private data class HistoryCallbacks(
    val onSelectRange: (HistoryRangeOption) -> Unit,
    val onShowPrevious: () -> Unit,
    val onShowNext: () -> Unit,
    val onSelectBar: (LocalDate) -> Unit,
    val onDrillDown: (LocalDate) -> Unit,
    val onOpenDay: (LocalDate) -> Unit,
)

// A month opens its week on a second tap on the selected day; the first tap only inspects it.
private fun opensFinerPeriod(state: HistoryUiState.Ready, date: LocalDate): Boolean = when (state.range) {
    HistoryRangeOption.Year -> true
    HistoryRangeOption.Month -> date == state.selectedBar?.date
    HistoryRangeOption.Week -> false
}

@Composable
private fun HistoryContent(
    state: HistoryUiState.Ready,
    callbacks: HistoryCallbacks,
    scrollState: ScrollState,
    bottomPadding: Dp,
) {
    val formatters = rememberHistoryFormatters()
    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        // The chart takes the height that is left. When that is too little, in landscape or with a large font, it keeps
        // its minimum and the content scrolls: the intrinsic height is what includes this minimum.
        Column(
            modifier = Modifier
                .verticalScroll(scrollState)
                .heightIn(min = maxHeight)
                .height(IntrinsicSize.Min)
                .padding(start = ContentPadding, top = 8.dp, end = ContentPadding, bottom = bottomPadding),
        ) {
            H2GoSegmentedControl(
                options = HistoryRangeOption.entries,
                selected = state.range,
                onSelected = callbacks.onSelectRange,
                labelOf = { range -> stringResource(range.labelRes()) },
                modifier = Modifier.fillMaxWidth().padding(bottom = SectionSpacing).testTag(PERIODS),
            )
            PeriodNavigation(
                text = when (state.range) {
                    HistoryRangeOption.Week -> stringResource(
                        R.string.tracking_history_week_period,
                        formatters.weekNumber(state.periodStart),
                        formatters.dayRange(state.periodStart, state.periodEnd),
                    )
                    HistoryRangeOption.Month -> formatters.month(state.periodStart)
                    HistoryRangeOption.Year -> formatters.year(state.periodStart)
                },
                canGoPrevious = state.canGoPrevious,
                canGoNext = state.canGoNext,
                onShowPrevious = callbacks.onShowPrevious,
                onShowNext = callbacks.onShowNext,
                modifier = Modifier.padding(bottom = SectionSpacing),
            )
            DataVisibility(visible = state.hasData) {
                DailyStats(state, modifier = Modifier.padding(bottom = SectionSpacing))
            }
            ChartCard(
                state = state,
                callbacks = callbacks,
                formatters = formatters,
                modifier = Modifier.weight(1f).heightIn(min = ChartCardMinHeight).fillMaxWidth().testTag(CHART),
            )
            DataVisibility(visible = state.hasData) {
                SelectedDay(
                    state = state,
                    onOpenDay = callbacks.onOpenDay,
                    onShowWeek = callbacks.onDrillDown,
                    modifier = Modifier.padding(top = SectionSpacing),
                )
            }
        }
    }
}

@Composable
private fun ColumnScope.DataVisibility(visible: Boolean, content: @Composable () -> Unit) {
    // The chart takes or gives back the height of these parts as they move.
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(tween(H2GoMotion.SHORT)) + expandVertically(tween(H2GoMotion.SHORT)),
        exit = fadeOut(tween(H2GoMotion.SHORT)) + shrinkVertically(tween(H2GoMotion.SHORT)),
    ) {
        content()
    }
}

@Composable
private fun ChartCard(
    state: HistoryUiState.Ready,
    callbacks: HistoryCallbacks,
    formatters: HistoryFormatters,
    modifier: Modifier = Modifier,
) {
    // The card groups the chart with its legend. An empty period has neither, its message sits on the background.
    val cardColor by animateColorAsState(
        targetValue = MaterialTheme.colorScheme.surfaceContainer.copy(alpha = if (state.hasData) 1f else 0f),
        animationSpec = tween(H2GoMotion.SHORT),
        label = "chartCard",
    )
    // Only the first chart of the screen grows in. The next ones slide in, and one signal is enough.
    var hasShownChart by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(state.hasData) {
        if (state.hasData) hasShownChart = true
    }
    Surface(
        modifier = modifier,
        shape = MaterialTheme.shapes.large,
        color = cardColor,
        contentColor = MaterialTheme.colorScheme.onSurface,
    ) {
        Column(modifier = Modifier.padding(ChartCardPadding)) {
            SwipeablePeriod(
                state = state,
                onShowPrevious = callbacks.onShowPrevious,
                onShowNext = callbacks.onShowNext,
                modifier = Modifier.weight(1f).fillMaxWidth(),
            ) { shown ->
                PeriodChart(shown, callbacks, formatters, growsIn = !hasShownChart)
            }
            DataVisibility(visible = state.hasData) {
                HistoryChartLegend(modifier = Modifier.fillMaxWidth().padding(top = 8.dp))
            }
        }
    }
}

@Composable
private fun PeriodChart(
    state: HistoryUiState.Ready,
    callbacks: HistoryCallbacks,
    formatters: HistoryFormatters,
    growsIn: Boolean,
) {
    if (state.hasData) {
        HistoryChart(
            bars = state.bars,
            labelOf = { date -> formatters.labelOf(state.range, date, state.selectedBar?.date) },
            describe = { bar -> describeBar(bar, state.isOunce, formatters) },
            selectedDate = state.selectedBar?.date,
            onSelect = { date ->
                if (opensFinerPeriod(state, date)) {
                    callbacks.onDrillDown(date)
                } else {
                    callbacks.onSelectBar(date)
                }
            },
            modifier = Modifier.fillMaxSize(),
            growsIn = growsIn,
        )
    } else {
        H2GoEmptyState(
            icon = LucideIcons.ChartColumnLight,
            title = stringResource(R.string.tracking_history_empty),
            description = stringResource(R.string.tracking_history_empty_description),
            modifier = Modifier.fillMaxSize(),
        )
    }
}

@Composable
private fun describeBar(bar: HistoryBar, isOunce: Boolean, formatters: HistoryFormatters): String {
    val date = formatters.fullDay(bar.date)
    val consumed = bar.consumedVolume ?: return stringResource(R.string.tracking_history_bar_no_data, date)
    return stringResource(
        R.string.tracking_history_bar,
        date,
        volumeText(consumed, isOunce),
        volumeText(bar.target ?: 0, isOunce),
    )
}

private fun HistoryRangeOption.labelRes(): Int = when (this) {
    HistoryRangeOption.Week -> R.string.tracking_history_week
    HistoryRangeOption.Month -> R.string.tracking_history_month
    HistoryRangeOption.Year -> R.string.tracking_history_year
}

private class HistoryUiStateProvider : PreviewParameterProvider<HistoryUiState> {
    override val values: Sequence<HistoryUiState> = sequenceOf(
        HistoryUiState.Idle,
        previewHistoryState(HistoryRangeOption.Week),
        previewHistoryState(HistoryRangeOption.Month, isSelected = true),
        previewHistoryState(HistoryRangeOption.Year),
        previewHistoryState(HistoryRangeOption.Week, hasData = false),
    )
}

@PreviewLightDark
@Preview(name = "Landscape", widthDp = 720, heightDp = 360)
@Composable
private fun HistoryScreenPreview(
    @PreviewParameter(HistoryUiStateProvider::class) uiState: HistoryUiState,
) {
    H2GoTheme {
        HistoryScreen(
            uiState = uiState,
            onSelectRange = {},
            onShowPrevious = {},
            onShowNext = {},
            onSelectBar = {},
            onDrillDown = {},
            onOpenDay = {},
            onBack = {},
        )
    }
}
