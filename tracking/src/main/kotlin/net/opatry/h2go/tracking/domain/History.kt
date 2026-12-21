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

package net.opatry.h2go.tracking.domain

import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlinx.datetime.isoDayNumber
import kotlinx.datetime.minus
import kotlinx.datetime.plus
import net.opatry.h2go.preference.domain.VolumeUnit

private const val DAYS_PER_WEEK = 7

enum class HistoryRange { Week, Month, Year }

/** A week, a month or a year, from [start] to [end] both included. [start] is its first day. */
data class HistoryPeriod(val range: HistoryRange, val start: LocalDate) {
    val end: LocalDate = when (range) {
        HistoryRange.Week -> start.plus(DAYS_PER_WEEK - 1, DateTimeUnit.DAY)
        HistoryRange.Month -> start.plus(1, DateTimeUnit.MONTH).minus(1, DateTimeUnit.DAY)
        HistoryRange.Year -> start.plus(1, DateTimeUnit.YEAR).minus(1, DateTimeUnit.DAY)
    }
}

/** The period right before this one. */
fun HistoryPeriod.previous(): HistoryPeriod = shifted(-1)

/** The period right after this one. */
fun HistoryPeriod.next(): HistoryPeriod = shifted(1)

private fun HistoryPeriod.shifted(steps: Int): HistoryPeriod {
    val start = when (range) {
        HistoryRange.Week -> start.plus(steps * DAYS_PER_WEEK, DateTimeUnit.DAY)
        HistoryRange.Month -> start.plus(steps, DateTimeUnit.MONTH)
        HistoryRange.Year -> start.plus(steps, DateTimeUnit.YEAR)
    }
    return HistoryPeriod(range, start)
}

/** The period of [range] that contains [date]. Weeks start on [firstDayOfWeek]. */
fun periodOf(range: HistoryRange, date: LocalDate, firstDayOfWeek: DayOfWeek): HistoryPeriod {
    val start = when (range) {
        HistoryRange.Week -> {
            val daysSinceFirstDay = (date.dayOfWeek.isoDayNumber - firstDayOfWeek.isoDayNumber + DAYS_PER_WEEK) %
                DAYS_PER_WEEK
            date.minus(daysSinceFirstDay, DateTimeUnit.DAY)
        }
        HistoryRange.Month -> {
            LocalDate(date.year, date.month, 1)
        }
        HistoryRange.Year -> {
            LocalDate(date.year, 1, 1)
        }
    }
    return HistoryPeriod(range, start)
}

/**
 * One bar of the chart: a day, or for [HistoryRange.Year] the first day of a month holding the daily average of
 * that month. Null values mean no data, which is not the same as zero.
 */
data class HistoryEntry(
    val date: LocalDate,
    val consumedVolume: Int?,
    val target: Int?,
)

/**
 * A period of history, in the [unit] the user reads now. [dailyAverage] and [daysOnTarget] only count days
 * that have data. Navigation stops at the first logged day and at today.
 */
data class History(
    val period: HistoryPeriod,
    val unit: VolumeUnit,
    val entries: List<HistoryEntry>,
    val dailyAverage: Int?,
    val daysOnTarget: Int,
    val canGoPrevious: Boolean,
    val canGoNext: Boolean,
)
