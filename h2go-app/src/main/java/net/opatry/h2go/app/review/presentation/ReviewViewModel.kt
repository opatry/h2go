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
import net.opatry.h2go.diagnostics.AnalyticsEvent
import net.opatry.h2go.diagnostics.AppLogger
import net.opatry.h2go.tracking.domain.SendOncePerDayUseCase
import kotlin.time.Duration.Companion.seconds

private val ReviewDelay = 2.seconds

private typealias Trigger = AnalyticsEvent.RatingDue.Trigger

/** The rating card of the store, asked for over Today. */
class ReviewViewModel(
    private val observeReviewMoments: ObserveReviewMomentsUseCase,
    private val isReviewDue: IsReviewDueUseCase,
    private val recordReviewRequest: RecordReviewRequestUseCase,
    private val storeReviews: StoreReviews,
    private val sendOncePerDay: SendOncePerDayUseCase,
    private val logger: AppLogger,
) : ViewModel() {

    private val _events = MutableSharedFlow<ReviewEvent>(extraBufferCapacity = 1)
    val events: SharedFlow<ReviewEvent> = _events.asSharedFlow()

    private var momentsJob: Job? = null
    private var hold: ReviewHold? = null
    private var isFailureReported = false

    /** Follows the glasses of today. Call it each time the screen resumes. */
    fun loadMoments() {
        momentsJob?.cancel()
        momentsJob = viewModelScope.launch {
            // The first moment is the screen opening: the others are glasses added.
            var isOpening = true
            observeReviewMoments().collectLatest { today ->
                val trigger = if (isOpening) Trigger.TodayOpened else Trigger.GlassAdded
                isOpening = false
                // Waits for the glass to fill, and for the last tap of a series.
                delay(ReviewDelay)
                requestReview(today, trigger)
            }
        }
    }

    /** Asks for nothing until [loadMoments]: the card must not come over another app or screen. */
    fun pause() {
        momentsJob?.cancel()
    }

    /** While held back, a moment is skipped, not postponed: two prompts in a row would be one too many. */
    fun holdBack(hold: ReviewHold?) {
        this.hold = hold
    }

    private suspend fun requestReview(today: LocalDate, trigger: Trigger) {
        val rule = isReviewDue(today) ?: return
        val outcome = outcomeOf(today)
        sendOncePerDay(AnalyticsEvent.RatingDue(rule, trigger, outcome))
        if (outcome == AnalyticsEvent.RatingDue.Outcome.Requested) _events.emit(ReviewEvent.CardReady)
    }

    private suspend fun outcomeOf(today: LocalDate): AnalyticsEvent.RatingDue.Outcome {
        // Held back, the store is not asked at all: its card would come over the other prompt.
        val blocked = hold?.outcome
        if (blocked != null) return blocked
        return if (prepareCard()) requestedAfterStore(today) else AnalyticsEvent.RatingDue.Outcome.StoreUnavailable
    }

    private suspend fun requestedAfterStore(today: LocalDate): AnalyticsEvent.RatingDue.Outcome {
        // Another prompt may have come while the store was answering.
        val blocked = hold?.outcome
        if (blocked != null) return blocked
        recordReviewRequest(today)
        logger.event("review_requested")
        return AnalyticsEvent.RatingDue.Outcome.Requested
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

/** What keeps the card back from a moment: another prompt on Today, or another prompt of the screen. */
enum class ReviewHold(val outcome: AnalyticsEvent.RatingDue.Outcome) {
    Advice(AnalyticsEvent.RatingDue.Outcome.BlockedByAdvice),
    Prompt(AnalyticsEvent.RatingDue.Outcome.BlockedByPrompt),
}

sealed interface ReviewEvent {
    /** The card of the store has to be shown now. */
    data object CardReady : ReviewEvent
}
