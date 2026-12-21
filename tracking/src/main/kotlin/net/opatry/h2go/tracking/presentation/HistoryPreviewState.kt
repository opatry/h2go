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

package net.opatry.h2go.tracking.presentation

import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.plus

private const val PREVIEW_TARGET = 2000

@Suppress("MagicNumber")
private val PreviewVolumes = listOf(1500, 2000, 2250, 750, 1750, 2000, 1000)

@Suppress("MagicNumber") // the size of each period
internal fun previewHistoryState(
    range: HistoryRangeOption,
    hasData: Boolean = true,
    isSelected: Boolean = false,
): HistoryUiState.Ready {
    val start = when (range) {
        HistoryRangeOption.Week -> LocalDate(year = 2026, month = 12, day = 14)
        HistoryRangeOption.Month -> LocalDate(year = 2026, month = 12, day = 1)
        HistoryRangeOption.Year -> LocalDate(year = 2026, month = 1, day = 1)
    }
    val dates = when (range) {
        HistoryRangeOption.Week -> List(7) { start.plus(it, DateTimeUnit.DAY) }
        HistoryRangeOption.Month -> List(31) { start.plus(it, DateTimeUnit.DAY) }
        HistoryRangeOption.Year -> List(12) { start.plus(it, DateTimeUnit.MONTH) }
    }
    val bars = dates.mapIndexed { index, date ->
        HistoryBar(
            date = date,
            consumedVolume = PreviewVolumes[index % PreviewVolumes.size].takeIf { hasData },
            target = PREVIEW_TARGET,
        )
    }
    return HistoryUiState.Ready(
        range = range,
        periodStart = start,
        periodEnd = dates.last(),
        isOunce = false,
        bars = bars,
        dailyAverage = PreviewVolumes.average().toInt().takeIf { hasData },
        daysOnTarget = bars.count { it.consumedVolume == PREVIEW_TARGET },
        canGoPrevious = true,
        canGoNext = false,
        selectedBar = bars[1].takeIf { isSelected },
    )
}
