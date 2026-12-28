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

import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import net.opatry.h2go.app.review.FakeDailyRecordRepository
import net.opatry.h2go.app.review.FakeReviewRequests
import net.opatry.h2go.app.review.FakeStoreReviews
import net.opatry.h2go.app.review.domain.IsReviewDueUseCase
import net.opatry.h2go.app.review.domain.ObserveReviewMomentsUseCase
import net.opatry.h2go.app.review.domain.RecordReviewRequestUseCase
import net.opatry.h2go.diagnostics.AnalyticsEvent
import net.opatry.h2go.tracking.domain.ObserveCurrentDateUseCase
import net.opatry.h2go.tracking.domain.SendOncePerDayUseCase
import net.opatry.test.util.InMemoryAnalyticsMarks
import net.opatry.test.util.MainDispatcherExtension
import net.opatry.test.util.RecordingAnalytics
import net.opatry.test.util.RecordingAppLogger
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.ExtendWith
import java.io.IOException
import kotlin.time.Clock
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant

/** Following the date never ends, so tests advance the time by steps and stop it when done. */
@OptIn(ExperimentalCoroutinesApi::class)
@ExtendWith(MainDispatcherExtension::class)
class ReviewViewModelTest {
    private val today = LocalDate(2026, 12, 21)
    private val firstDayOnTarget = LocalDate(2026, 12, 10)
    private val clock = object : Clock {
        override fun now() = Instant.parse("2026-12-21T10:00:00Z")
    }
    private val records = FakeDailyRecordRepository()
    private val requests = FakeReviewRequests()
    private val store = FakeStoreReviews()
    private val logger = RecordingAppLogger()
    private val analytics = RecordingAnalytics()
    private val marks = InMemoryAnalyticsMarks()
    private val events = mutableListOf<ReviewEvent>()

    private val viewModel by lazy {
        ReviewViewModel(
            observeReviewMoments = ObserveReviewMomentsUseCase(
                ObserveCurrentDateUseCase(clock) { TimeZone.UTC },
                records,
            ),
            isReviewDue = IsReviewDueUseCase(records, requests),
            recordReviewRequest = RecordReviewRequestUseCase(requests),
            storeReviews = store,
            sendOncePerDay = SendOncePerDayUseCase(marks, analytics, clock) { TimeZone.UTC },
            logger = logger,
        )
    }

    private fun runReviewTest(testBody: suspend TestScope.() -> Unit) = runTest {
        backgroundScope.launch { viewModel.events.collect(events::add) }
        runCurrent()
        try {
            testBody()
        } finally {
            viewModel.viewModelScope.cancel()
        }
    }

    private fun TestScope.settle() {
        advanceTimeBy(3.seconds)
        runCurrent()
    }

    private suspend fun TestScope.openTodayAfterOneDayOnTarget() {
        records.log(firstDayOnTarget, volume = 2000)
        viewModel.loadMoments()
        settle()
    }

    @Test
    fun `given one glass left, when it is added, then the card should come after the glass has filled`() =
        runReviewTest {
            // Given
            openTodayAfterOneDayOnTarget()

            // When
            records.log(today, volume = 2000)
            advanceTimeBy(1_900.milliseconds)
            val whileFilling = events.toList()
            settle()

            // Then
            assertThat(whileFilling).isEmpty()
            assertThat(events).containsExactly(ReviewEvent.CardReady)
            assertThat(requests.date).isEqualTo(today)
            assertThat(logger.events.map { it.name }).containsExactly("review_requested")
        }

    @Test
    fun `given the card shown, when more glasses are added, then it should not come again`() = runReviewTest {
        // Given
        openTodayAfterOneDayOnTarget()
        records.log(today, volume = 2000)
        settle()

        // When
        records.log(today)
        settle()

        // Then
        assertThat(events).hasSize(1)
    }

    @Test
    fun `given a goal reached from the widget, when opening the app, then the card should come`() = runReviewTest {
        // Given
        records.log(firstDayOnTarget, today, volume = 2000)

        // When
        viewModel.loadMoments()
        settle()

        // Then
        assertThat(events).containsExactly(ReviewEvent.CardReady)
    }

    @Test
    fun `given a new user, when adding a glass, then the store should not be asked`() = runReviewTest {
        // Given
        store.answer = { error("The store should not be asked") }
        viewModel.loadMoments()

        // When
        records.log(today)
        settle()

        // Then
        assertThat(events).isEmpty()
        assertThat(logger.nonFatals).isEmpty()
    }

    @Test
    fun `given another prompt on screen, when it closes, then the card should wait for the next glass`() =
        runReviewTest {
            // Given
            openTodayAfterOneDayOnTarget()
            viewModel.holdBack(ReviewHold.Prompt)
            records.log(today, volume = 2000)
            settle()

            // When
            viewModel.holdBack(null)
            settle()
            val onceClosed = events.toList()
            records.log(today)
            settle()

            // Then
            assertThat(onceClosed).isEmpty()
            assertThat(events).containsExactly(ReviewEvent.CardReady)
        }

    @Test
    fun `given another prompt coming while the store answers, then the request should not count`() = runReviewTest {
        // Given
        openTodayAfterOneDayOnTarget()
        store.answer = { viewModel.holdBack(ReviewHold.Prompt) }

        // When
        records.log(today, volume = 2000)
        settle()

        // Then
        assertThat(events).isEmpty()
        assertThat(requests.date).isNull()
    }

    @Test
    fun `given a held back card, when a glass is removed, then the card should not come`() = runReviewTest {
        // Given
        records.log(firstDayOnTarget, volume = 2000)
        records.log(today, volume = 2000)
        val extraGlass = records.log(today)
        viewModel.holdBack(ReviewHold.Prompt)
        viewModel.loadMoments()
        settle()
        viewModel.holdBack(null)

        // When
        records.removeGlass(extraGlass, clock.now())
        settle()

        // Then
        assertThat(events).isEmpty()
    }

    @Test
    fun `given the app left before the glass has filled, when coming back, then the card should come`() =
        runReviewTest {
            // Given
            openTodayAfterOneDayOnTarget()
            records.log(today, volume = 2000)
            runCurrent()

            // When
            viewModel.pause()
            settle()
            val whileAway = events.toList()
            viewModel.loadMoments()
            settle()

            // Then
            assertThat(whileAway).isEmpty()
            assertThat(events).containsExactly(ReviewEvent.CardReady)
        }

    @Test
    fun `given the app left while the store answers, then it should not be reported as an error`() = runReviewTest {
        // Given
        openTodayAfterOneDayOnTarget()
        store.answer = { delay(10.seconds) }
        records.log(today, volume = 2000)
        settle()

        // When
        viewModel.pause()
        settle()

        // Then
        assertThat(events).isEmpty()
        assertThat(logger.nonFatals).isEmpty()
    }

    @Test
    fun `given a store out of reach, when adding glasses, then should try again and report it once`() = runReviewTest {
        // Given
        val offline = IOException("offline")
        store.answer = { throw offline }
        openTodayAfterOneDayOnTarget()

        // When
        records.log(today, volume = 2000)
        settle()
        records.log(today)
        settle()
        val whileOffline = events.toList()
        store.answer = {}
        records.log(today)
        settle()

        // Then
        assertThat(whileOffline).isEmpty()
        assertThat(logger.nonFatals).containsExactly(RecordingAppLogger.NonFatal(offline, "review.prepare"))
        assertThat(events).containsExactly(ReviewEvent.CardReady)
    }

    @Test
    fun `given a never opened screen, when pausing, then nothing should happen`() = runReviewTest {
        // When
        viewModel.pause()

        // Then
        assertThat(events).isEmpty()
    }

    @Test
    fun `given the goal reached the day before, when a glass fills it, then should send rating_due as requested`() =
        runReviewTest {
            // Given
            openTodayAfterOneDayOnTarget()

            // When
            records.log(today, volume = 2000)
            settle()

            // Then
            assertThat(analytics.events).containsExactly(
                AnalyticsEvent.RatingDue(
                    rule = AnalyticsEvent.RatingDue.Rule.GoalReached,
                    trigger = AnalyticsEvent.RatingDue.Trigger.GlassAdded,
                    outcome = AnalyticsEvent.RatingDue.Outcome.Requested,
                ),
            )
        }

    @Test
    fun `given the goal reached and a glass today, when opening the app, then should send rating_due at opening`() =
        runReviewTest {
            // Given
            records.log(firstDayOnTarget, volume = 2000)
            records.log(today, volume = 2000)

            // When
            viewModel.loadMoments()
            settle()

            // Then
            assertThat(analytics.events).containsExactly(
                AnalyticsEvent.RatingDue(
                    rule = AnalyticsEvent.RatingDue.Rule.GoalReached,
                    trigger = AnalyticsEvent.RatingDue.Trigger.TodayOpened,
                    outcome = AnalyticsEvent.RatingDue.Outcome.Requested,
                ),
            )
        }

    @Test
    fun `given Today holds the card back, when a glass fills the goal, then should send rating_due as blocked`() =
        runReviewTest {
            // Given
            openTodayAfterOneDayOnTarget()
            viewModel.holdBack(ReviewHold.Advice)

            // When
            records.log(today, volume = 2000)
            settle()

            // Then
            assertThat(analytics.events).containsExactly(
                AnalyticsEvent.RatingDue(
                    rule = AnalyticsEvent.RatingDue.Rule.GoalReached,
                    trigger = AnalyticsEvent.RatingDue.Trigger.GlassAdded,
                    outcome = AnalyticsEvent.RatingDue.Outcome.BlockedByAdvice,
                ),
            )
        }

    @Test
    fun `given the store out of reach, when a glass fills the goal, then should send rating_due as unavailable`() =
        runReviewTest {
            // Given
            store.answer = { throw IOException("offline") }
            openTodayAfterOneDayOnTarget()

            // When
            records.log(today, volume = 2000)
            settle()

            // Then
            assertThat(analytics.events).containsExactly(
                AnalyticsEvent.RatingDue(
                    rule = AnalyticsEvent.RatingDue.Rule.GoalReached,
                    trigger = AnalyticsEvent.RatingDue.Trigger.GlassAdded,
                    outcome = AnalyticsEvent.RatingDue.Outcome.StoreUnavailable,
                ),
            )
        }
}
