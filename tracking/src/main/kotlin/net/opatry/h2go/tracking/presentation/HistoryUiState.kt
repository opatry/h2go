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

package net.opatry.h2go.tracking.presentation

import kotlinx.datetime.LocalDate

sealed interface HistoryUiState {
    data object Idle : HistoryUiState

    /** Volumes are all in the same unit, ounces when [isOunce] and milliliters otherwise. */
    data class Ready(
        val range: HistoryRangeOption,
        val periodStart: LocalDate,
        val periodEnd: LocalDate,
        val isOunce: Boolean,
        val bars: List<HistoryBar>,
        /** Average over the days that have data, null when none. */
        val dailyAverage: Int?,
        val daysOnTarget: Int,
        val canGoPrevious: Boolean,
        val canGoNext: Boolean,
        val selectedBar: HistoryBar?,
    ) : HistoryUiState {
        // A day with no glass, even with a record, draws no bar: it does not make the period one with data.
        val hasData: Boolean get() = bars.any { it.consumedVolume ?: 0 > 0 }
    }
}

enum class HistoryRangeOption { Week, Month, Year }

/** One bar of the chart. Null values mean no data for that day, or for that month in the year view. */
data class HistoryBar(
    val date: LocalDate,
    val consumedVolume: Int?,
    val target: Int?,
)
