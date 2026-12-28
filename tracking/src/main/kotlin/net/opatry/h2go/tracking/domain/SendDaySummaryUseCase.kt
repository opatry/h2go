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

package net.opatry.h2go.tracking.domain

import kotlinx.coroutines.flow.first
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.minus
import net.opatry.h2go.diagnostics.Analytics
import net.opatry.h2go.diagnostics.AnalyticsEvent.DaySummary
import net.opatry.h2go.diagnostics.AnalyticsMarkKeys
import net.opatry.h2go.diagnostics.AnalyticsMarks
import kotlin.time.Clock

/**
 * Sends [DaySummary] for the last finished day with a glass logged, once: the next time the app, the widget or a
 * reminder runs. A day edited later is not sent again.
 */
class SendDaySummaryUseCase(
    private val dailyRecordRepository: DailyRecordRepository,
    private val marks: AnalyticsMarks,
    private val analytics: Analytics,
    private val clock: Clock,
    private val timeZoneProvider: TimeZoneProvider,
) {
    suspend operator fun invoke(): Boolean {
        val (day, activeDays) = unsentDayWithActiveDays() ?: return false
        analytics.send(daySummaryOf(day, activeDays))
        marks.write(AnalyticsMarkKeys.DAY_SUMMARY, day.date.toString())
        return true
    }

    private suspend fun unsentDayWithActiveDays(): Pair<DailyRecord, Int>? {
        val today = clock.currentDate(timeZoneProvider)
        val lastSent = marks.read(AnalyticsMarkKeys.DAY_SUMMARY)?.let(LocalDate::parse)
        val from = today.minus(LOOKBACK_DAYS + ACTIVE_WINDOW_DAYS - 1, DateTimeUnit.DAY)
        val records = dailyRecordRepository.observeRecords(from, today.minus(1, DateTimeUnit.DAY)).first()
        val day = records.lastOrNull { it.glasses.isNotEmpty() }
            ?.takeIf { lastSent == null || it.date > lastSent }
            ?: return null

        val windowStart = day.date.minus(ACTIVE_WINDOW_DAYS - 1, DateTimeUnit.DAY)
        val activeDays = records.count { it.date >= windowStart && it.glasses.isNotEmpty() }
        return day to activeDays
    }

    private companion object {
        const val ACTIVE_WINDOW_DAYS = 7

        /** How far back a finished day is looked for: a day with a glass logged is found within a year. */
        const val LOOKBACK_DAYS = 366
    }
}

/** The share of the target reached on [day], and the [activeDays] of the 7 days ending on it, as ranges. */
internal fun daySummaryOf(day: DailyRecord, activeDays: Int): DaySummary {
    val consumed = day.consumedVolumeIn(day.unit)
    val target = day.targetIn(day.unit)
    val goal = when {
        consumed >= target -> DaySummary.Goal.Reached
        consumed * HALF >= target -> DaySummary.Goal.From50To99
        else -> DaySummary.Goal.Under50
    }
    val activeRange = when {
        activeDays <= MAX_ONE_OR_TWO -> DaySummary.ActiveDays.OneOrTwo
        activeDays <= MAX_THREE_TO_FIVE -> DaySummary.ActiveDays.ThreeToFive
        else -> DaySummary.ActiveDays.SixOrSeven
    }
    return DaySummary(goal = goal, activeDays = activeRange)
}

private const val HALF = 2
private const val MAX_ONE_OR_TWO = 2
private const val MAX_THREE_TO_FIVE = 5
