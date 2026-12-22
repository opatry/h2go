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

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.currentTime
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import kotlin.time.Clock
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant

@OptIn(ExperimentalCoroutinesApi::class)
class ObserveCurrentDateUseCaseTest {

    private fun TestScope.observeDatesFrom(start: String, timeZone: TimeZone): List<LocalDate> {
        val clock = object : Clock {
            override fun now(): Instant = Instant.parse(start) + currentTime.milliseconds
        }
        val dates = mutableListOf<LocalDate>()
        backgroundScope.launch {
            ObserveCurrentDateUseCase(clock) { timeZone }().toList(dates)
        }
        runCurrent()
        return dates
    }

    @Test
    fun `given 5 minutes to midnight, when midnight passes, then should move to the new day`() = runTest {
        // Given
        val dates = observeDatesFrom("2026-12-21T23:55:00Z", TimeZone.UTC)

        // When
        advanceTimeBy(4.minutes)
        val beforeMidnight = dates.toList()
        advanceTimeBy(2.minutes)

        // Then
        assertThat(beforeMidnight).containsExactly(LocalDate(2026, 12, 21))
        assertThat(dates).containsExactly(LocalDate(2026, 12, 21), LocalDate(2026, 12, 22))
    }

    @Test
    fun `given a time zone ahead of UTC, when observing, then should use the date of the user`() = runTest {
        // When
        val dates = observeDatesFrom("2026-12-21T23:55:00Z", TimeZone.of("Europe/Paris"))

        // Then
        assertThat(dates).containsExactly(LocalDate(2026, 12, 22))
    }

    @Test
    fun `given the 25 hour day of a clock change, when it ends, then should change date only once`() = runTest {
        // Given
        val dates = observeDatesFrom("2026-10-24T22:00:00Z", TimeZone.of("Europe/Paris"))

        // When
        advanceTimeBy(24.hours + 30.minutes)
        val duringLastHour = dates.toList()
        advanceTimeBy(1.hours)

        // Then
        assertThat(duringLastHour).containsExactly(LocalDate(2026, 10, 25))
        assertThat(dates).containsExactly(LocalDate(2026, 10, 25), LocalDate(2026, 10, 26))
    }

    @Test
    fun `given the 25 hour day of a clock change, when asking for the next day, then should be 25 hours later`() {
        // Given
        val startOfDay = Instant.parse("2026-10-24T22:00:00Z")

        // When
        val nextDay = nextDayStart(startOfDay, TimeZone.of("Europe/Paris"))

        // Then
        assertThat(nextDay).isEqualTo(startOfDay + 25.hours)
    }
}
