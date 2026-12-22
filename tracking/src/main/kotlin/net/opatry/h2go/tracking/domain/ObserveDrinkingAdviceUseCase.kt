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

import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.flow
import kotlinx.datetime.LocalDate
import net.opatry.h2go.preference.domain.UserPreferencesRepository
import net.opatry.h2go.preference.domain.VolumeUnit
import net.opatry.h2go.preference.domain.convert
import kotlin.time.Clock
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant

/** Advice for [date], checked each minute: the limit rises with time, not only when a glass is logged. */
class ObserveDrinkingAdviceUseCase(
    private val clock: Clock,
    private val timeZoneProvider: TimeZoneProvider,
    private val observeDayUseCase: ObserveDayUseCase,
    private val userPreferencesRepository: UserPreferencesRepository,
) {
    operator fun invoke(date: LocalDate): Flow<DrinkingAdvice?> = combine(
        observeDayUseCase(date),
        userPreferencesRepository.getUserPreferences().filterNotNull(),
        everyMinute(),
    ) { day, preferences, now ->
        drinkingAdvice(
            consumedMl = day.unit.convert(day.consumedVolume, to = VolumeUnit.Milliliter),
            now = now,
            zone = timeZoneProvider.current(),
            window = preferences.reminderWindow,
            goalMl = preferences.volumeUnit.convert(preferences.dailyTarget, to = VolumeUnit.Milliliter),
        )
    }

    private fun everyMinute(): Flow<Instant> = flow {
        while (true) {
            emit(clock.now())
            delay(1.minutes)
        }
    }
}
