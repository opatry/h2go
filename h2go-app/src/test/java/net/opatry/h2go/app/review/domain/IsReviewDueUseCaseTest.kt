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

import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import net.opatry.h2go.app.review.FakeDailyRecordRepository
import net.opatry.h2go.app.review.FakeReviewRequests
import net.opatry.h2go.diagnostics.AnalyticsEvent
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.CsvSource
import kotlin.time.Instant

class IsReviewDueUseCaseTest {
    private val today = december(21)
    private val records = FakeDailyRecordRepository()
    private val requests = FakeReviewRequests()
    private val isReviewDue = IsReviewDueUseCase(records, requests)

    private fun december(day: Int) = LocalDate(2026, 12, day)

    @Test
    fun `given nothing logged, when checking, then should not be due`() = runTest {
        // When
        val isDue = isReviewDue(today) != null

        // Then
        assertThat(isDue).isFalse()
    }

    @Test
    fun `given the only glass removed, when checking, then should not be due`() = runTest {
        // Given
        val glass = records.log(today)
        records.removeGlass(glass, Instant.fromEpochMilliseconds(0))

        // When
        val isDue = isReviewDue(today) != null

        // Then
        assertThat(isDue).isFalse()
    }

    @Test
    fun `given the goal reached for the first day, when checking, then should not be due`() = runTest {
        // Given
        records.log(december(20))
        records.log(today, volume = 2000)

        // When
        val isDue = isReviewDue(today) != null

        // Then
        assertThat(isDue).isFalse()
    }

    @Test
    fun `given the goal reached for the second day, when checking, then should be due`() = runTest {
        // Given
        records.log(december(10), today, volume = 2000)

        // When
        val isDue = isReviewDue(today) != null

        // Then
        assertThat(isDue).isTrue()
    }

    @Test
    fun `given two days on target but not today yet, when checking, then should not be due`() = runTest {
        // Given
        records.log(december(10), december(11), volume = 2000)
        records.log(today)

        // When
        val isDue = isReviewDue(today) != null

        // Then
        assertThat(isDue).isFalse()
    }

    @ParameterizedTest
    @CsvSource("4, false", "5, true")
    fun `given days of use without reaching the goal, when checking, then should be due from the fifth`(
        dayCount: Int,
        expected: Boolean,
    ) = runTest {
        // Given
        repeat(dayCount) { records.log(december(today.day - it)) }

        // When
        val isDue = isReviewDue(today) != null

        // Then
        assertThat(isDue).isEqualTo(expected)
    }

    @ParameterizedTest
    @CsvSource("2026-11-22, false", "2026-11-21, true")
    fun `given an earlier request, when checking, then should be due again after 30 days`(
        lastRequest: String,
        expected: Boolean,
    ) = runTest {
        // Given
        requests.date = LocalDate.parse(lastRequest)
        records.log(december(10), today, volume = 2000)

        // When
        val isDue = isReviewDue(today) != null

        // Then
        assertThat(isDue).isEqualTo(expected)
    }

    @Test
    fun `given a goal reached from the widget the day before, when opening the app, then should be due`() = runTest {
        // Given
        records.log(december(10), december(20), volume = 2000)

        // When
        val isDue = isReviewDue(today) != null

        // Then
        assertThat(isDue).isTrue()
    }

    @Test
    fun `given 30 days passed since the request but no glass yet, when checking, then should wait for one`() = runTest {
        // Given
        requests.date = LocalDate(2026, 11, 21)
        records.log(december(10), december(20), volume = 2000)

        // When
        val isDue = isReviewDue(today) != null

        // Then
        assertThat(isDue).isFalse()
    }

    @Test
    fun `given the goal reached for the second day, when checking, then the rule should be the goal`() = runTest {
        // Given
        records.log(december(10), today, volume = 2000)

        // When
        val rule = isReviewDue(today)

        // Then
        assertThat(rule).isEqualTo(AnalyticsEvent.RatingDue.Rule.GoalReached)
    }

    @Test
    fun `given five days of use without the goal, when checking, then the rule should be the days of use`() = runTest {
        // Given
        repeat(5) { records.log(december(today.day - it)) }

        // When
        val rule = isReviewDue(today)

        // Then
        assertThat(rule).isEqualTo(AnalyticsEvent.RatingDue.Rule.DaysOfUse)
    }
}
