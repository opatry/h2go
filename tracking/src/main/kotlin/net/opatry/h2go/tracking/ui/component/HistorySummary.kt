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

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import kotlinx.datetime.LocalDate
import net.opatry.h2go.designsystem.H2GoMotion
import net.opatry.h2go.designsystem.component.volumeText
import net.opatry.h2go.tracking.R
import net.opatry.h2go.tracking.presentation.HistoryBar
import net.opatry.h2go.tracking.presentation.HistoryRangeOption
import net.opatry.h2go.tracking.presentation.HistoryUiState

private val SummarySpacing = 16.dp
private val ValueTargetSpacing = 6.dp
private val SummaryBottomSpacing = 8.dp
private val SelectedDayMinHeight = 96.dp

@Composable
internal fun DailyStats(state: HistoryUiState.Ready, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(bottom = SummaryBottomSpacing)
            .semantics { liveRegion = LiveRegionMode.Polite },
        horizontalArrangement = Arrangement.spacedBy(SummarySpacing),
    ) {
        val average = state.dailyAverage
            ?.let { volumeText(it, state.isOunce) }
            ?: stringResource(R.string.tracking_history_no_value)
        Text(
            text = stringResource(R.string.tracking_history_daily_average, average),
            style = MaterialTheme.typography.bodyMedium,
        )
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

@Composable
internal fun SelectedDay(
    state: HistoryUiState.Ready,
    onOpenDay: (LocalDate) -> Unit,
    onShowWeek: (LocalDate) -> Unit,
    modifier: Modifier = Modifier,
) {
    AnimatedContent(
        targetState = state.selectedBar,
        modifier = modifier.fillMaxWidth().heightIn(min = SelectedDayMinHeight),
        contentKey = { bar -> bar?.date },
        transitionSpec = { fadeIn(tween(H2GoMotion.SHORT)) togetherWith fadeOut(tween(H2GoMotion.SHORT)) },
        label = "selectedDay",
    ) { bar ->
        // The selected bar: its value and its actions. It fades in and out as the selection changes.
        if (bar != null) {
            SelectedDayDetails(bar, state, onOpenDay, onShowWeek)
        }
    }
}

@Composable
private fun SelectedDayDetails(
    bar: HistoryBar,
    state: HistoryUiState.Ready,
    onOpenDay: (LocalDate) -> Unit,
    onShowWeek: (LocalDate) -> Unit,
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.Bottom) {
            Text(
                text = volumeText(bar.consumedVolume ?: 0, state.isOunce),
                style = MaterialTheme.typography.headlineMedium,
                modifier = Modifier.alignByBaseline(),
            )
            Spacer(modifier = Modifier.width(ValueTargetSpacing))
            Text(
                text = stringResource(R.string.tracking_of_target, volumeText(bar.target ?: 0, state.isOunce)),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.alignByBaseline(),
            )
        }
        // Right-aligned, like the buttons of a dialog. A month of the year view is not a day that can be edited.
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
            if (state.range == HistoryRangeOption.Month) {
                TextButton(onClick = { onShowWeek(bar.date) }) {
                    Text(text = stringResource(R.string.tracking_show_week))
                }
            }
            if (state.range != HistoryRangeOption.Year) {
                TextButton(onClick = { onOpenDay(bar.date) }) {
                    Text(text = stringResource(R.string.tracking_open_day))
                }
            }
        }
    }
}
