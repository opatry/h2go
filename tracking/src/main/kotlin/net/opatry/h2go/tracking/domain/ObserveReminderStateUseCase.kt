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
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import net.opatry.h2go.preference.domain.UserPreferences
import net.opatry.h2go.preference.domain.UserPreferencesRepository
import kotlin.time.Instant

/** Reminder state of today, from the current preferences and today's glasses. Null when reminders are off. */
class ObserveReminderStateUseCase(
    private val observeCurrentDateUseCase: ObserveCurrentDateUseCase,
    private val dailyRecordRepository: DailyRecordRepository,
    private val userPreferencesRepository: UserPreferencesRepository,
    private val reminderLog: ReminderLog,
) {
    operator fun invoke(): Flow<ReminderState?> =
        userPreferencesRepository.getUserPreferences().flatMapLatest { preferences ->
            if (preferences == null || !preferences.areNotificationsEnabled) {
                flowOf(null)
            } else {
                observeCurrentDateUseCase().flatMapLatest { today ->
                    combine(
                        dailyRecordRepository.observeRecord(today),
                        reminderLog.observeLastReminderAt(),
                    ) { record, lastReminderAt ->
                        record.toReminderState(preferences, lastReminderAt)
                    }
                }
            }
        }

    private fun DailyRecord?.toReminderState(preferences: UserPreferences, lastReminderAt: Instant?) = ReminderState(
        lastGlassAt = this?.glasses?.maxOfOrNull { it.loggedAt },
        lastReminderAt = lastReminderAt,
        goalReached = this != null && consumedVolumeIn(preferences.volumeUnit) >= targetIn(preferences.volumeUnit),
        frequency = preferences.notificationsFrequency,
        window = preferences.reminderWindow,
    )
}
