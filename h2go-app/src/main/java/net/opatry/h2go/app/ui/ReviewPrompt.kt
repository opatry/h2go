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

package net.opatry.h2go.app.ui

import androidx.activity.compose.LocalActivity
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import net.opatry.h2go.app.platform.PlayReviews
import net.opatry.h2go.app.review.presentation.ReviewEvent
import net.opatry.h2go.app.review.presentation.ReviewHold
import net.opatry.h2go.app.review.presentation.ReviewViewModel
import net.opatry.h2go.app.sync.presentation.RestoreRecapUiState
import net.opatry.h2go.app.sync.presentation.RestoreRecapViewModel
import net.opatry.h2go.app.update.presentation.AppUpdateUiState
import net.opatry.h2go.app.update.presentation.AppUpdateViewModel
import net.opatry.h2go.tracking.presentation.TodayUiState
import net.opatry.h2go.tracking.presentation.TodayViewModel
import org.koin.androidx.compose.koinViewModel
import org.koin.compose.koinInject

/**
 * Shows the rating card of Play over Today at a good moment. The other view models are the ones of the prompts of the
 * same screen: the card waits for its turn.
 */
@Composable
fun ReviewPrompt(
    viewModel: ReviewViewModel = koinViewModel(),
    todayViewModel: TodayViewModel = koinViewModel(),
    appUpdateViewModel: AppUpdateViewModel = koinViewModel(),
    restoreRecapViewModel: RestoreRecapViewModel = koinViewModel(),
    playReviews: PlayReviews = koinInject(),
) {
    val todayState by todayViewModel.uiState.collectAsStateWithLifecycle()
    val appUpdateState by appUpdateViewModel.uiState.collectAsStateWithLifecycle()
    val restoreRecapState by restoreRecapViewModel.uiState.collectAsStateWithLifecycle()
    val readyToday = todayState as? TodayUiState.Ready
    val hold = when {
        readyToday != null && !readyToday.hasRoomForPrompt -> ReviewHold.Advice
        readyToday == null || appUpdateState != AppUpdateUiState.Idle ||
            restoreRecapState != RestoreRecapUiState.Idle -> ReviewHold.Prompt

        else -> null
    }
    LaunchedEffect(viewModel, hold) {
        viewModel.holdBack(hold)
    }

    LifecycleResumeEffect(viewModel) {
        viewModel.loadMoments()
        onPauseOrDispose { viewModel.pause() }
    }

    val activity = LocalActivity.current
    LaunchedEffect(viewModel, activity) {
        viewModel.events.collect { event ->
            when (event) {
                ReviewEvent.CardReady -> activity?.let(playReviews::show)
            }
        }
    }
}
