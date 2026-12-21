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

package net.opatry.h2go.tracking.ui.component

import kotlinx.datetime.LocalDate
import net.opatry.h2go.tracking.presentation.HistoryBar
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test

class TargetRunsTest {

    @Test
    fun `given days sharing a target, when grouping, then should give one run across them`() {
        // Given
        val bars = listOf(bar(1, target = 2000), bar(2, target = 2000), bar(3, target = 2000))

        // When
        val runs = targetRuns(bars)

        // Then
        assertThat(runs).containsExactly(TargetRun(first = 0, last = 2, target = 2000))
    }

    @Test
    fun `given the target changes from one day to the next, when grouping, then should start a new run`() {
        // Given
        val bars = listOf(bar(1, target = 2000), bar(2, target = 2000), bar(3, target = 2500))

        // When
        val runs = targetRuns(bars)

        // Then
        assertThat(runs).containsExactly(
            TargetRun(first = 0, last = 1, target = 2000),
            TargetRun(first = 2, last = 2, target = 2500),
        )
    }

    @Test
    fun `given a day without target, when grouping, then should break the run around it`() {
        // Given
        val bars = listOf(bar(1, target = 2000), bar(2, target = null), bar(3, target = 2000))

        // When
        val runs = targetRuns(bars)

        // Then
        assertThat(runs).containsExactly(
            TargetRun(first = 0, last = 0, target = 2000),
            TargetRun(first = 2, last = 2, target = 2000),
        )
    }

    private fun bar(day: Int, target: Int?) = HistoryBar(
        date = LocalDate(2026, 12, day),
        consumedVolume = null,
        target = target,
    )
}
