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

package net.opatry.h2go.app.dev.data

import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.minus
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test

class FakeHistoryTest {
    private val today = LocalDate(2026, 12, 21)

    @Test
    fun `given the same day, when generating twice, then should give the same history`() {
        // Given
        val first = FakeHistory.generate(today, TimeZone.UTC)

        // When
        val second = FakeHistory.generate(today, TimeZone.UTC)

        // Then
        assertThat(second).isEqualTo(first)
    }

    @Test
    fun `given today, when generating, then should start six months back and stop at today`() {
        // When
        val glasses = FakeHistory.generate(today, TimeZone.UTC).glasses

        // Then
        val first = today.minus(FakeHistory.MONTHS, DateTimeUnit.MONTH)
        assertThat(glasses.map { it.date }).allSatisfy { date ->
            assertThat(date).isBetween(first, today)
        }
        assertThat(glasses.map { it.date }).contains(first, today)
    }

    @Test
    fun `given six months, when generating, then should leave some days without any glass`() {
        // When
        val days = FakeHistory.generate(today, TimeZone.UTC).glasses.map { it.date }.toSet()

        // Then
        val first = today.minus(FakeHistory.MONTHS, DateTimeUnit.MONTH)
        assertThat(days.size).isLessThan(daysBetween(first, today) + 1)
    }

    @Test
    fun `given generated glasses, when reading them, then should give each one its own id and the target volume`() {
        // When
        val glasses = FakeHistory.generate(today, TimeZone.UTC).glasses

        // Then
        assertThat(glasses.map { it.glass.id }).doesNotHaveDuplicates()
        assertThat(glasses).allSatisfy { assertThat(it.glass.volume).isEqualTo(250) }
    }

    private fun daysBetween(from: LocalDate, to: LocalDate): Int = (to.toEpochDays() - from.toEpochDays()).toInt()
}
