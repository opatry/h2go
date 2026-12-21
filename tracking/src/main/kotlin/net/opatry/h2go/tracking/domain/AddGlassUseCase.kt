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

import kotlinx.coroutines.flow.first
import kotlinx.datetime.LocalDate
import net.opatry.h2go.preference.domain.UserPreferencesRepository
import java.util.UUID
import kotlin.time.Clock

/** Logs a glass of the configured volume. Does nothing until preferences are set. */
class AddGlassUseCase(
    private val dailyRecordRepository: DailyRecordRepository,
    private val userPreferencesRepository: UserPreferencesRepository,
    private val clock: Clock,
) {
    suspend operator fun invoke(date: LocalDate) {
        val preferences = userPreferencesRepository.getUserPreferences().first() ?: return
        dailyRecordRepository.addGlass(
            date = date,
            target = preferences.dailyTarget,
            unit = preferences.volumeUnit,
            glass = Glass(
                id = UUID.randomUUID().toString(),
                volume = preferences.glassVolume,
                unit = preferences.volumeUnit,
                loggedAt = clock.now(),
            ),
        )
    }
}
