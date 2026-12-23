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
import kotlinx.datetime.LocalDate
import net.opatry.h2go.preference.domain.UserPreferencesRepository

private const val DAYS_BEFORE_SUGGESTION = 3

/**
 * Decides, after a glass was added on [today], whether to offer the home screen widget. It answers true only once:
 * the offer counts as made from then on.
 */
class SuggestWidgetUseCase(
    private val widget: HomeScreenWidget,
    private val dailyRecordRepository: DailyRecordRepository,
    private val userPreferencesRepository: UserPreferencesRepository,
) {
    suspend operator fun invoke(today: LocalDate): Boolean {
        val preferences = userPreferencesRepository.getUserPreferences().first()
        if (preferences == null || preferences.isWidgetSuggestionDone || !widget.isPinningSupported()) return false
        // Someone who has placed it knows about it, even if they remove it later.
        val isPlaced = widget.isPlaced()
        val isDone = isPlaced || isGoodMoment(today)
        if (isDone) userPreferencesRepository.updateUserPreferences(preferences.copy(isWidgetSuggestionDone = true))
        return isDone && !isPlaced
    }

    private suspend fun isGoodMoment(today: LocalDate): Boolean {
        val firstDate = dailyRecordRepository.observeFirstRecordDate().first() ?: return false
        val records = dailyRecordRepository.observeRecords(firstDate, today).first()
        // The glass that reaches the target has its own moment: the offer waits for a later one.
        val reachesTarget = records.any { it.date == today && it.isTargetJustReached() }
        return !reachesTarget && records.count { it.glasses.isNotEmpty() } >= DAYS_BEFORE_SUGGESTION
    }

    private fun DailyRecord.isTargetJustReached(): Boolean {
        val last = glasses.lastOrNull() ?: return false
        val total = glasses.sumOf { it.volume }
        return total >= target && total - last.volume < target
    }
}
