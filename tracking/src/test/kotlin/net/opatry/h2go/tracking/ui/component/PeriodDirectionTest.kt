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

package net.opatry.h2go.tracking.ui.component

import kotlinx.datetime.LocalDate
import net.opatry.h2go.tracking.presentation.HistoryRangeOption
import net.opatry.h2go.tracking.presentation.previewHistoryState
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test

class PeriodDirectionTest {
    private val week = previewHistoryState(HistoryRangeOption.Week)
    private val nextWeek = week.copy(periodStart = LocalDate(2026, 12, 21))

    @Test
    fun `given two weeks, when moving between them, then should follow the time`() {
        assertThat(periodDirection(from = week, to = nextWeek)).isEqualTo(PeriodDirection.Next)
        assertThat(periodDirection(from = nextWeek, to = week)).isEqualTo(PeriodDirection.Previous)
    }

    @Test
    fun `given another range or the same period, when showing it, then should have no direction`() {
        val month = previewHistoryState(HistoryRangeOption.Month)

        assertThat(periodDirection(from = week, to = month)).isEqualTo(PeriodDirection.None)
        assertThat(periodDirection(from = week, to = week.copy(bars = emptyList()))).isEqualTo(PeriodDirection.None)
    }
}
