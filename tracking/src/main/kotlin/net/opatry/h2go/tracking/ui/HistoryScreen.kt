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
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.datetime.LocalDate
import kotlinx.datetime.toJavaLocalDate
import net.opatry.h2go.designsystem.component.H2GoEmptyState
import net.opatry.h2go.designsystem.component.H2GoSegmentedControl
import net.opatry.h2go.designsystem.component.H2GoTopBar
import net.opatry.h2go.designsystem.component.volumeText
import net.opatry.h2go.tracking.R
import net.opatry.h2go.tracking.presentation.HistoryBar
import net.opatry.h2go.tracking.presentation.HistoryRangeOption
import net.opatry.h2go.tracking.presentation.HistoryUiState
import net.opatry.h2go.tracking.presentation.HistoryViewModel
import net.opatry.h2go.tracking.ui.component.HistoryChart
import net.opatry.h2go.tracking.ui.component.SwipeablePeriod
import net.opatry.lucideicons.ChartColumnLight
import net.opatry.lucideicons.ChevronLeft
import net.opatry.lucideicons.ChevronRight
import net.opatry.lucideicons.LucideIcons
import org.koin.androidx.compose.koinViewModel
import java.time.format.DateTimeFormatter
import java.util.Locale

private const val MONTH_LABEL_EVERY = 5
private val ContentPadding = 16.dp
private val SummarySpacing = 16.dp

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
    Scaffold(
        topBar = {
            H2GoTopBar(title = stringResource(R.string.tracking_history), onBack = onBack)
        },
        contentWindowInsets = WindowInsets.safeDrawing,
    ) { innerPadding ->
        val modifier = Modifier.padding(innerPadding).fillMaxSize()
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
        modifier = modifier.padding(horizontal = ContentPadding, vertical = 8.dp),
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
            text = formatters.periodText(state),
            canGoPrevious = state.canGoPrevious,
            canGoNext = state.canGoNext,
            onShowPrevious = callbacks.onShowPrevious,
            onShowNext = callbacks.onShowNext,
        )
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
                    labelOf = { date -> formatters.labelOf(state.range, date) },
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
        if (state.hasData) {
            Summary(state, onOpenDay = callbacks.onOpenDay, onShowWeek = callbacks.onDrillDown)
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
private fun Summary(
    state: HistoryUiState.Ready,
    onOpenDay: (LocalDate) -> Unit,
    onShowWeek: (LocalDate) -> Unit,
) {
    val selected = state.selectedBar
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .semantics { liveRegion = LiveRegionMode.Polite },
    ) {
        if (selected != null) {
            Text(
                text = volumeText(selected.consumedVolume ?: 0, state.isOunce),
                style = MaterialTheme.typography.headlineMedium,
            )
            Text(
                text = stringResource(R.string.tracking_of_target, volumeText(selected.target ?: 0, state.isOunce)),
                style = MaterialTheme.typography.bodyMedium,
            )
            // A month of the year view is not a day that can be edited.
            if (state.range != HistoryRangeOption.Year) {
                TextButton(onClick = { onOpenDay(selected.date) }) {
                    Text(text = stringResource(R.string.tracking_open_day))
                }
            }
            if (state.range == HistoryRangeOption.Month) {
                TextButton(onClick = { onShowWeek(selected.date) }) {
                    Text(text = stringResource(R.string.tracking_show_week))
                }
            }
        }
        Row {
            val average = state.dailyAverage
                ?.let { volumeText(it, state.isOunce) }
                ?: stringResource(R.string.tracking_history_no_value)
            Text(
                text = stringResource(R.string.tracking_history_daily_average, average),
                style = MaterialTheme.typography.bodyMedium,
            )
            Spacer(modifier = Modifier.width(SummarySpacing))
            Text(
                text = pluralStringResource(
                    R.plurals.tracking_history_days_on_target,
                    state.daysOnTarget,
                    state.daysOnTarget,
                ),
                style = MaterialTheme.typography.bodyMedium,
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
private class HistoryFormatters(locale: Locale) {
    private val dayFormatter = formatter(locale, "d")
    private val weekdayFormatter = formatter(locale, "EEE")
    private val monthShortFormatter = formatter(locale, "MMM")
    private val fullDayFormatter = formatter(locale, "EEEEdMMMM")
    private val monthYearFormatter = formatter(locale, "MMMMy")
    private val yearFormatter = formatter(locale, "y")

    fun labelOf(range: HistoryRangeOption, date: LocalDate): String = when (range) {
        HistoryRangeOption.Week -> weekdayFormatter.format(date.toJavaLocalDate())
        // A month has up to 31 narrow columns: only every fifth day is labelled, so the numbers stay whole.
        HistoryRangeOption.Month ->
            if (date.day == 1 || date.day % MONTH_LABEL_EVERY == 0) dayFormatter.format(date.toJavaLocalDate()) else ""
        HistoryRangeOption.Year -> monthShortFormatter.format(date.toJavaLocalDate())
    }

    fun fullDay(date: LocalDate): String = fullDayFormatter.format(date.toJavaLocalDate())

    fun periodText(state: HistoryUiState.Ready): String = when (state.range) {
        HistoryRangeOption.Week ->
            "${dayFormatter.format(state.periodStart.toJavaLocalDate())} – ${fullDay(state.periodEnd)}"
        HistoryRangeOption.Month -> monthYearFormatter.format(state.periodStart.toJavaLocalDate())
        HistoryRangeOption.Year -> yearFormatter.format(state.periodStart.toJavaLocalDate())
    }

    private fun formatter(locale: Locale, skeleton: String): DateTimeFormatter =
        DateTimeFormatter.ofPattern(DateFormat.getBestDateTimePattern(locale, skeleton), locale)
}
