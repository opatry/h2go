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

import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.datetime.LocalDate
import net.opatry.h2go.designsystem.component.H2GoTopBar
import net.opatry.h2go.tracking.R
import net.opatry.h2go.tracking.presentation.TodayEvent
import net.opatry.h2go.tracking.presentation.TodayUiState
import net.opatry.h2go.tracking.presentation.TodayViewModel
import net.opatry.lucideicons.ChevronLeft
import net.opatry.lucideicons.ChevronRight
import net.opatry.lucideicons.LucideIcons
import org.koin.androidx.compose.koinViewModel

/** Edits a past day, the same way as Today. Opened from History. */
@Composable
fun PastDayScreen(
    date: LocalDate,
    onBack: () -> Unit,
    viewModel: TodayViewModel = koinViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    ShowDayEvents(events = viewModel.events, snackbarHostState = snackbarHostState)

    LifecycleResumeEffect(date) {
        viewModel.loadDay(date)
        onPauseOrDispose {}
    }

    PastDayScreen(
        uiState = uiState,
        onAddGlass = viewModel::addGlass,
        onRemoveGlass = viewModel::removeGlass,
        onShowPreviousDay = viewModel::showPreviousDay,
        onShowNextDay = viewModel::showNextDay,
        onBack = onBack,
        snackbarHostState = snackbarHostState,
    )
}

/** Shows the one-shot messages of the view model as info snackbars. */
@Composable
internal fun ShowDayEvents(
    events: SharedFlow<TodayEvent>,
    snackbarHostState: SnackbarHostState,
) {
    val editedFarInPast = stringResource(R.string.tracking_edited_far_in_past)
    val limitCrossed = stringResource(R.string.tracking_advice_snackbar)
    LaunchedEffect(events) {
        events.collect { event ->
            when (event) {
                TodayEvent.EditedFarInPast -> snackbarHostState.showSnackbar(editedFarInPast)
                TodayEvent.LimitCrossed -> snackbarHostState.showSnackbar(limitCrossed)
            }
        }
    }
}

@Suppress("LongParameterList") // one callback per action, as the other screens
@Composable
internal fun PastDayScreen(
    uiState: TodayUiState,
    onAddGlass: () -> Unit,
    onRemoveGlass: (glassId: String) -> Unit,
    onShowPreviousDay: () -> Unit,
    onShowNextDay: () -> Unit,
    onBack: () -> Unit,
    snackbarHostState: SnackbarHostState = remember { SnackbarHostState() },
) {
    val ready = uiState as? TodayUiState.Ready
    DayScreen(
        uiState = uiState,
        // The top bar already shows the date of the day.
        showDate = false,
        topBar = {
            H2GoTopBar(
                title = ready?.let { dateText(it.date) }.orEmpty(),
                onBack = onBack,
                actions = {
                    IconButton(onClick = onShowPreviousDay) {
                        Icon(
                            imageVector = LucideIcons.ChevronLeft,
                            contentDescription = stringResource(R.string.tracking_previous_day),
                        )
                    }
                    IconButton(onClick = onShowNextDay, enabled = ready?.canGoNext == true) {
                        Icon(
                            imageVector = LucideIcons.ChevronRight,
                            contentDescription = stringResource(R.string.tracking_next_day),
                        )
                    }
                },
            )
        },
        onAddGlass = onAddGlass,
        onRemoveGlass = onRemoveGlass,
        snackbarHostState = snackbarHostState,
    )
}
