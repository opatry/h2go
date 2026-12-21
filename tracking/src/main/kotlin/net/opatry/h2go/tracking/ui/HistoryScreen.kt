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

import android.text.format.DateFormat
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.datetime.LocalDate
import kotlinx.datetime.toJavaLocalDate
import net.opatry.h2go.designsystem.H2GoMotion
import net.opatry.h2go.designsystem.component.H2GoEmptyState
import net.opatry.h2go.designsystem.component.H2GoScaffold
import net.opatry.h2go.designsystem.component.H2GoSegmentedControl
import net.opatry.h2go.designsystem.component.H2GoTopBar
import net.opatry.h2go.designsystem.component.volumeText
import net.opatry.h2go.tracking.R
import net.opatry.h2go.tracking.presentation.HistoryBar
import net.opatry.h2go.tracking.presentation.HistoryRangeOption
import net.opatry.h2go.tracking.presentation.HistoryUiState
import net.opatry.h2go.tracking.presentation.HistoryViewModel
import net.opatry.h2go.tracking.ui.component.DailyStats
import net.opatry.h2go.tracking.ui.component.HistoryChart
import net.opatry.h2go.tracking.ui.component.HistoryChartLegend
import net.opatry.h2go.tracking.ui.component.SelectedDay
import net.opatry.h2go.tracking.ui.component.SwipeablePeriod
import net.opatry.h2go.tracking.ui.component.dayRangeText
import net.opatry.h2go.tracking.ui.component.isMonthDayLabelled
import net.opatry.h2go.tracking.ui.component.weekNumber
import net.opatry.lucideicons.ChartColumnLight
import net.opatry.lucideicons.ChevronLeft
import net.opatry.lucideicons.ChevronRight
import net.opatry.lucideicons.LucideIcons
import org.koin.androidx.compose.koinViewModel
import java.time.format.DateTimeFormatter
import java.util.Locale

private val ContentPadding = 16.dp
private val ChartCardPadding = 12.dp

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
    H2GoScaffold(
        topBar = {
            H2GoTopBar(title = stringResource(R.string.tracking_history), onBack = onBack)
        },
    ) { bottomPadding ->
        val modifier = Modifier.padding(bottom = bottomPadding).fillMaxSize()
        when (uiState) {
            HistoryUiState.Idle -> Box(modifier = modifier)
            is HistoryUiState.Ready -> HistoryContent(
                state = uiState,
                callbacks = HistoryCallbacks(
                    onSelectRange,
                    onShowPrevious,
                    onShowNext,
                    onSelectBar,
                    onDrillDown,
                    onOpenDay
                ),
                modifier = modifier,
            )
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
    modifier: Modifier = Modifier,
) {
    val formatters = rememberHistoryFormatters()
    Column(
        modifier = modifier.padding(horizontal = ContentPadding).padding(top = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        H2GoSegmentedControl(
            options = HistoryRangeOption.entries,
            selected = state.range,
            onSelected = callbacks.onSelectRange,
            labelOf = { range -> stringResource(range.labelRes()) },
            modifier = Modifier.fillMaxWidth(),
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
        )
        if (state.hasData) {
            DailyStats(state)
        }
        ChartCard(state, callbacks, formatters, modifier = Modifier.weight(1f).fillMaxWidth())
        if (state.hasData) {
            SelectedDay(state, onOpenDay = callbacks.onOpenDay, onShowWeek = callbacks.onDrillDown)
        }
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
    Surface(
        modifier = modifier,
        shape = MaterialTheme.shapes.large,
        color = cardColor,
        contentColor = MaterialTheme.colorScheme.onSurface,
    ) {
        Column(modifier = Modifier.padding(ChartCardPadding)) {
            SwipeablePeriod(
                periodKey = state.periodStart to state.range,
                canGoPrevious = state.canGoPrevious,
                canGoNext = state.canGoNext,
                onShowPrevious = callbacks.onShowPrevious,
                onShowNext = callbacks.onShowNext,
                modifier = Modifier.weight(1f).fillMaxWidth(),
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
            AnimatedVisibility(visible = state.hasData) {
                HistoryChartLegend(modifier = Modifier.fillMaxWidth().padding(top = 8.dp))
            }
        }
    }
}

@Composable
private fun PeriodNavigation(
    text: String,
    canGoPrevious: Boolean,
    canGoNext: Boolean,
    onShowPrevious: () -> Unit,
    onShowNext: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconButton(onClick = onShowPrevious, enabled = canGoPrevious) {
            Icon(
                imageVector = LucideIcons.ChevronLeft,
                contentDescription = stringResource(R.string.tracking_history_previous),
            )
        }
        Text(
            text = text,
            style = MaterialTheme.typography.titleMedium,
            textAlign = TextAlign.Center,
            modifier = Modifier.weight(1f),
        )
        IconButton(onClick = onShowNext, enabled = canGoNext) {
            Icon(
                imageVector = LucideIcons.ChevronRight,
                contentDescription = stringResource(R.string.tracking_history_next),
            )
        }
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

@Composable
private fun rememberHistoryFormatters(): HistoryFormatters {
    val locale = LocalConfiguration.current.locales[0]
    return remember(locale) { HistoryFormatters(locale) }
}

/** Date texts of the history, in the locale of the device. */
private class HistoryFormatters(private val locale: Locale) {
    private val dayFormatter = formatter(locale, "d")
    private val weekdayFormatter = formatter(locale, "EEE")
    private val monthShortFormatter = formatter(locale, "MMM")
    private val fullDayFormatter = formatter(locale, "EEEEdMMMM")
    private val monthYearFormatter = formatter(locale, "MMMMy")
    private val yearFormatter = formatter(locale, "y")

    fun labelOf(range: HistoryRangeOption, date: LocalDate, selected: LocalDate?): String = when (range) {
        HistoryRangeOption.Week -> weekdayFormatter.format(date.toJavaLocalDate())
        HistoryRangeOption.Month ->
            if (isMonthDayLabelled(date.day, selected?.day)) dayFormatter.format(date.toJavaLocalDate()) else ""
        HistoryRangeOption.Year -> monthShortFormatter.format(date.toJavaLocalDate())
    }

    fun fullDay(date: LocalDate): String = fullDayFormatter.format(date.toJavaLocalDate())

    fun weekNumber(date: LocalDate): Int = weekNumber(date, locale)

    fun dayRange(start: LocalDate, end: LocalDate): String = dayRangeText(start, end, locale)

    fun month(date: LocalDate): String = monthYearFormatter.format(date.toJavaLocalDate())

    fun year(date: LocalDate): String = yearFormatter.format(date.toJavaLocalDate())

    private fun formatter(locale: Locale, skeleton: String): DateTimeFormatter =
        DateTimeFormatter.ofPattern(DateFormat.getBestDateTimePattern(locale, skeleton), locale)
}
