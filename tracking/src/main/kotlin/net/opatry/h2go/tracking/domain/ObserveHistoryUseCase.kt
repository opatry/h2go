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

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlinx.datetime.Month
import kotlinx.datetime.plus
import net.opatry.h2go.preference.domain.UserPreferences
import net.opatry.h2go.preference.domain.UserPreferencesRepository
import kotlin.math.roundToInt

/** History of a period. [firstDayOfWeek] is the one of the user's locale. */
class ObserveHistoryUseCase(
    private val dailyRecordRepository: DailyRecordRepository,
    private val userPreferencesRepository: UserPreferencesRepository,
    private val firstDayOfWeek: DayOfWeek,
) {
    fun periodOf(range: HistoryRange, date: LocalDate): HistoryPeriod =
        periodOf(range, date, firstDayOfWeek)

    operator fun invoke(period: HistoryPeriod, today: LocalDate): Flow<History> = combine(
        dailyRecordRepository.observeRecords(period.start, period.end),
        dailyRecordRepository.observeFirstRecordDate(),
        userPreferencesRepository.getUserPreferences().filterNotNull(),
    ) { records, firstDate, preferences ->
        val unit = preferences.volumeUnit
        History(
            period = period,
            unit = unit,
            entries = when (period.range) {
                HistoryRange.Year -> yearEntries(period.start.year, records, preferences)
                HistoryRange.Week, HistoryRange.Month -> dayEntries(period, records, preferences)
            },
            dailyAverage = records.map { it.consumedVolumeIn(unit) }.averageOrNull(),
            daysOnTarget = records.count { it.consumedVolumeIn(unit) >= it.targetIn(unit) },
            canGoPrevious = firstDate != null && period.start > firstDate,
            canGoNext = period.next().start <= today,
        )
    }

    // A day without a record has no consumption, but still has a target: the one the preferences set today.
    private fun dayEntries(
        period: HistoryPeriod,
        records: List<DailyRecord>,
        preferences: UserPreferences,
    ): List<HistoryEntry> {
        val unit = preferences.volumeUnit
        val recordsByDate = records.associateBy(DailyRecord::date)
        return generateSequence(period.start) { it.plus(1, DateTimeUnit.DAY) }
            .takeWhile { it <= period.end }
            .map { date ->
                val record = recordsByDate[date]
                HistoryEntry(
                    date = date,
                    consumedVolume = record?.consumedVolumeIn(unit),
                    target = record?.targetIn(unit) ?: preferredTargetOn(date, preferences),
                )
            }
            .toList()
    }

    private fun yearEntries(year: Int, records: List<DailyRecord>, preferences: UserPreferences): List<HistoryEntry> {
        val unit = preferences.volumeUnit
        return Month.entries.map { month ->
            val monthStart = LocalDate(year, month, 1)
            val monthRecords = records.filter { it.date.year == year && it.date.month == month }
            HistoryEntry(
                date = monthStart,
                consumedVolume = monthRecords.map { it.consumedVolumeIn(unit) }.averageOrNull(),
                target = monthRecords.map { it.targetIn(unit) }.averageOrNull()
                    ?: preferredTargetOn(monthStart, preferences),
            )
        }
    }

    private fun preferredTargetOn(date: LocalDate, preferences: UserPreferences): Int =
        DailyRecord(date, preferences.dailyTarget, preferences.volumeUnit).targetIn(preferences.volumeUnit)

    private fun List<Int>.averageOrNull(): Int? = if (isEmpty()) null else average().roundToInt()
}
