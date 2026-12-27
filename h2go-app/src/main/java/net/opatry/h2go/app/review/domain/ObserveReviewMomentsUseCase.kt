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

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.datetime.LocalDate
import net.opatry.h2go.tracking.domain.DailyRecordRepository
import net.opatry.h2go.tracking.domain.ObserveCurrentDateUseCase

/**
 * Emits the date of today when it starts being observed, for the glasses logged from the widget, then each time a
 * glass is added. Removing one is not a moment to ask for anything.
 */
class ObserveReviewMomentsUseCase(
    private val observeCurrentDate: ObserveCurrentDateUseCase,
    private val dailyRecordRepository: DailyRecordRepository,
) {
    @OptIn(ExperimentalCoroutinesApi::class)
    operator fun invoke(): Flow<LocalDate> = observeCurrentDate().flatMapLatest { today ->
        flow {
            var previousCount = -1
            dailyRecordRepository.observeRecord(today)
                .map { it?.glasses.orEmpty().size }
                .collect { count ->
                    if (count > previousCount) emit(today)
                    previousCount = count
                }
        }
    }
}
