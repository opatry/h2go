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
import kotlinx.datetime.LocalDate
import net.opatry.h2go.preference.domain.UserPreferences
import net.opatry.h2go.preference.domain.UserPreferencesRepository

/** Progress of a day. A day without any glass yet shows the target of the preferences. */
class ObserveDayUseCase(
    private val dailyRecordRepository: DailyRecordRepository,
    private val userPreferencesRepository: UserPreferencesRepository,
) {
    operator fun invoke(date: LocalDate): Flow<DayProgress> = combine(
        dailyRecordRepository.observeRecord(date),
        userPreferencesRepository.getUserPreferences().filterNotNull(),
    ) { record, preferences ->
        val day = record ?: DailyRecord(date, preferences.dailyTarget, preferences.volumeUnit)
        day.toProgress(preferences)
    }

    private fun DailyRecord.toProgress(preferences: UserPreferences): DayProgress {
        val unit = preferences.volumeUnit
        val target = targetIn(unit)
        val consumedVolume = consumedVolumeIn(unit)
        return DayProgress(
            date = date,
            unit = unit,
            target = target,
            consumedVolume = consumedVolume,
            glasses = glasses.map { LoggedGlass(id = it.id, volume = it.volumeIn(unit)) },
            emptyGlassCount = countGlasses(target - consumedVolume, preferences.glassVolume),
            glassVolume = preferences.glassVolume,
        )
    }

    private fun countGlasses(volume: Int, glassVolume: Int): Int =
        if (volume <= 0) 0 else (volume + glassVolume - 1) / glassVolume
}
