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

package net.opatry.h2go.app.review.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import kotlinx.datetime.LocalDate
import net.opatry.h2go.app.review.domain.IsReviewDueUseCase
import net.opatry.h2go.app.review.domain.ObserveReviewMomentsUseCase
import net.opatry.h2go.app.review.domain.RecordReviewRequestUseCase
import net.opatry.h2go.app.review.domain.StoreReviews
import net.opatry.h2go.diagnostics.AppLogger
import kotlin.time.Duration.Companion.seconds

private val ReviewDelay = 2.seconds

/** The rating card of the store, asked for over Today. */
class ReviewViewModel(
    private val observeReviewMoments: ObserveReviewMomentsUseCase,
    private val isReviewDue: IsReviewDueUseCase,
    private val recordReviewRequest: RecordReviewRequestUseCase,
    private val storeReviews: StoreReviews,
    private val logger: AppLogger,
) : ViewModel() {

    private val _events = MutableSharedFlow<ReviewEvent>(extraBufferCapacity = 1)
    val events: SharedFlow<ReviewEvent> = _events.asSharedFlow()

    private var momentsJob: Job? = null
    private var isHeldBack = false
    private var isFailureReported = false

    /** Follows the glasses of today. Call it each time the screen resumes. */
    fun loadMoments() {
        momentsJob?.cancel()
        momentsJob = viewModelScope.launch {
            observeReviewMoments().collectLatest { today ->
                // Waits for the glass to fill, and for the last tap of a series.
                delay(ReviewDelay)
                requestReview(today)
            }
        }
    }

    /** Asks for nothing until [loadMoments]: the card must not come over another app or screen. */
    fun pause() {
        momentsJob?.cancel()
    }

    /** While held back, a moment is skipped, not postponed: two prompts in a row would be one too many. */
    fun holdBack(isHeldBack: Boolean) {
        this.isHeldBack = isHeldBack
    }

    private suspend fun requestReview(today: LocalDate) {
        if (isHeldBack || !isReviewDue(today) || !prepareCard()) return
        // Another prompt may have come while the store was answering.
        if (isHeldBack) return
        recordReviewRequest(today)
        logger.event("review_requested")
        _events.emit(ReviewEvent.CardReady)
    }

    private suspend fun prepareCard(): Boolean = try {
        storeReviews.prepare()
        true
    } catch (e: CancellationException) {
        throw e
    } catch (@Suppress("detekt:TooGenericExceptionCaught") e: Exception) {
        logFailure(e)
        false
    }

    // A device offline or without the store fails after each glass: one error report is enough.
    private fun logFailure(error: Exception) {
        if (isFailureReported) return
        isFailureReported = true
        logger.nonFatal(error, "review.prepare")
    }
}

sealed interface ReviewEvent {
    /** The card of the store has to be shown now. */
    data object CardReady : ReviewEvent
}
