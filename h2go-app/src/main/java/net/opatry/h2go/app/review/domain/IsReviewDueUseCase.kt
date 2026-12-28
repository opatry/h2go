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

package net.opatry.h2go.app.review.domain

import kotlinx.coroutines.flow.first
import kotlinx.datetime.LocalDate
import kotlinx.datetime.daysUntil
import net.opatry.h2go.diagnostics.AnalyticsEvent
import net.opatry.h2go.tracking.domain.DailyRecord
import net.opatry.h2go.tracking.domain.DailyRecordRepository
import net.opatry.h2go.tracking.domain.consumedVolumeIn

private const val MIN_DAYS_ON_TARGET = 2
private const val MIN_DAYS_WITH_GLASS = 5
private const val DAYS_BETWEEN_REQUESTS = 30

/**
 * Decides whether the user knows the app enough to rate it: a goal reached for the second day, or five days of use.
 *
 * It is judged on the last day with a glass, not on today: a widget user is asked when they open the app, even on a
 * later day, while someone who logs in the app is asked after a glass, not before the first one of the day.
 */
class IsReviewDueUseCase(
    private val dailyRecordRepository: DailyRecordRepository,
    private val reviewRequests: ReviewRequests,
) {
    /** The rule that makes the card due, or null when it is not. */
    suspend operator fun invoke(today: LocalDate): AnalyticsEvent.RatingDue.Rule? {
        val days = daysWithGlass(today)
        val lastDay = days.lastOrNull() ?: return null
        val rule = ruleOf(days, lastDay)
        return if (rule != null && isLastRequestFarFrom(lastDay.date)) rule else null
    }

    private suspend fun daysWithGlass(today: LocalDate): List<DailyRecord> {
        val firstDate = dailyRecordRepository.observeFirstRecordDate().first() ?: return emptyList()
        return dailyRecordRepository.observeRecords(firstDate, today).first().filter { it.glasses.isNotEmpty() }
    }

    private fun ruleOf(days: List<DailyRecord>, lastDay: DailyRecord): AnalyticsEvent.RatingDue.Rule? = when {
        lastDay.isOnTarget() && days.count { it.isOnTarget() } >= MIN_DAYS_ON_TARGET ->
            AnalyticsEvent.RatingDue.Rule.GoalReached

        days.size >= MIN_DAYS_WITH_GLASS -> AnalyticsEvent.RatingDue.Rule.DaysOfUse
        else -> null
    }

    private suspend fun isLastRequestFarFrom(date: LocalDate): Boolean {
        val lastRequest = reviewRequests.lastDate()
        return lastRequest == null || lastRequest.daysUntil(date) >= DAYS_BETWEEN_REQUESTS
    }

    private fun DailyRecord.isOnTarget(): Boolean = consumedVolumeIn(unit) >= target
}
