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

import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import net.opatry.h2go.preference.domain.VolumeUnit
import net.opatry.h2go.tracking.fake.FakeDailyRecordRepository
import net.opatry.h2go.tracking.fake.FakeUserPreferencesRepository
import net.opatry.h2go.tracking.fake.aUserPreferences
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import kotlin.time.Instant

class ObserveHistoryUseCaseTest {
    private val today = LocalDate(2026, 12, 21)
    private val glassAt = Instant.parse("2026-12-21T10:00:00Z")
    private val december14thWeek = periodOf(HistoryRange.Week, LocalDate(2026, 12, 14), DayOfWeek.MONDAY)

    private fun glass(id: String, volume: Int = 250, unit: VolumeUnit = VolumeUnit.Milliliter) =
        Glass(id = id, volume = volume, unit = unit, loggedAt = glassAt)

    private fun useCase(
        vararg records: DailyRecord,
        volumeUnit: VolumeUnit = VolumeUnit.Milliliter,
        firstDayOfWeek: DayOfWeek = DayOfWeek.MONDAY,
    ) = ObserveHistoryUseCase(
        dailyRecordRepository = FakeDailyRecordRepository(*records),
        userPreferencesRepository = FakeUserPreferencesRepository(aUserPreferences(volumeUnit = volumeUnit)),
        firstDayOfWeek = firstDayOfWeek,
    )

    @Test
    fun `given a week, when the period is computed from the first day, then should start on the locale's first day`() {
        // Given
        val sunday = LocalDate(2026, 12, 20)

        // When
        val monday = periodOf(HistoryRange.Week, sunday, DayOfWeek.MONDAY)
        val sundayFirst = periodOf(HistoryRange.Week, sunday, DayOfWeek.SUNDAY)

        // Then
        assertThat(monday.start).isEqualTo(LocalDate(2026, 12, 14))
        assertThat(monday.end).isEqualTo(LocalDate(2026, 12, 20))
        assertThat(sundayFirst.start).isEqualTo(sunday)
        assertThat(sundayFirst.end).isEqualTo(LocalDate(2026, 12, 26))
    }

    @Test
    fun `given a week across the year end, when going to the next and previous week, then should cross the boundary`() {
        // Given
        val week = periodOf(HistoryRange.Week, LocalDate(2027, 1, 1), DayOfWeek.MONDAY)

        // When
        val previous = week.previous()
        val next = week.next()

        // Then
        assertThat(week.start).isEqualTo(LocalDate(2026, 12, 28))
        assertThat(previous.start).isEqualTo(LocalDate(2026, 12, 21))
        assertThat(next.start).isEqualTo(LocalDate(2027, 1, 4))
    }

    @Test
    fun `given February of a leap year, when computing the month, then should end on the 29th`() {
        // Given
        val february = periodOf(HistoryRange.Month, LocalDate(2028, 2, 10), DayOfWeek.MONDAY)

        // Then
        assertThat(february.start).isEqualTo(LocalDate(2028, 2, 1))
        assertThat(february.end).isEqualTo(LocalDate(2028, 2, 29))
    }

    @Test
    fun `given December, when going to the next month, then should go to January of the next year`() {
        // Given
        val december = periodOf(HistoryRange.Month, LocalDate(2026, 12, 21), DayOfWeek.MONDAY)

        // When
        val january = december.next()

        // Then
        assertThat(january.start).isEqualTo(LocalDate(2027, 1, 1))
        assertThat(january.end).isEqualTo(LocalDate(2027, 1, 31))
    }

    @Test
    fun `given a day at zero and a day without data, when observing the week, then should tell them apart`() = runTest {
        // Given
        val useCase = useCase(
            DailyRecord(
                LocalDate(2026, 12, 14),
                target = 2000,
                unit = VolumeUnit.Milliliter,
                glasses = listOf(glass("a"))
            ),
            DailyRecord(LocalDate(2026, 12, 16), target = 2000, unit = VolumeUnit.Milliliter),
        )

        // When
        val history = useCase(december14thWeek, today).first()

        // Then
        assertThat(history.entries).hasSize(7)
        assertThat(history.entries[0].consumedVolume).isEqualTo(250)
        assertThat(history.entries[1].consumedVolume).isNull()
        assertThat(history.entries[2].consumedVolume).isEqualTo(0)
        assertThat(history.entries[2].target).isEqualTo(2000)
    }

    @Test
    fun `given days with and without data, when observing, then should count only days with data`() = runTest {
        // Given
        val useCase = useCase(
            DailyRecord(
                LocalDate(2026, 12, 14),
                target = 500,
                unit = VolumeUnit.Milliliter,
                glasses = listOf(glass("a", 500), glass("b", 250))
            ),
            DailyRecord(
                LocalDate(2026, 12, 15),
                target = 500,
                unit = VolumeUnit.Milliliter,
                glasses = listOf(glass("c", 250))
            ),
        )

        // When
        val history = useCase(december14thWeek, today).first()

        // Then
        assertThat(history.dailyAverage).isEqualTo(500)
        assertThat(history.daysOnTarget).isEqualTo(1)
    }

    @Test
    fun `given no record at all, when observing, then should have no average and no way back`() = runTest {
        // Given
        val useCase = useCase()

        // When
        val history = useCase(periodOf(HistoryRange.Week, today, DayOfWeek.MONDAY), today).first()

        // Then
        assertThat(history.dailyAverage).isNull()
        assertThat(history.canGoPrevious).isFalse()
        assertThat(history.canGoNext).isFalse()
    }

    @Test
    fun `given a week without any record, when observing, then should give every day the current target`() = runTest {
        // Given
        val useCase = useCase()

        // When
        val history = useCase(december14thWeek, today).first()

        // Then
        assertThat(history.entries).allSatisfy { assertThat(it.target).isEqualTo(2000) }
    }

    @Test
    fun `given a past day with its own target, when observing, then should keep that target`() = runTest {
        // Given
        val useCase = useCase(
            DailyRecord(LocalDate(2026, 12, 14), target = 1500, unit = VolumeUnit.Milliliter),
        )

        // When
        val history = useCase(periodOf(HistoryRange.Week, LocalDate(2026, 12, 14), DayOfWeek.MONDAY), today).first()

        // Then
        assertThat(history.entries.first().target).isEqualTo(1500)
    }

    @Test
    fun `given glasses in ounces, when observing in milliliters, then should convert them`() = runTest {
        // Given
        val useCase = useCase(
            DailyRecord(
                LocalDate(2026, 12, 14),
                target = 64,
                unit = VolumeUnit.Oz,
                glasses = listOf(glass("a", 8, VolumeUnit.Oz))
            ),
            volumeUnit = VolumeUnit.Milliliter,
        )

        // When
        val history = useCase(periodOf(HistoryRange.Week, LocalDate(2026, 12, 14), DayOfWeek.MONDAY), today).first()

        // Then
        assertThat(history.entries.first().consumedVolume).isEqualTo(237)
        assertThat(history.entries.first().target).isEqualTo(1893)
        assertThat(history.daysOnTarget).isEqualTo(0)
    }

    @Test
    fun `given a first logged day in the previous week, when observing this week, then should go back`() = runTest {
        // Given
        val useCase = useCase(
            DailyRecord(
                LocalDate(2026, 12, 10),
                target = 2000,
                unit = VolumeUnit.Milliliter,
                glasses = listOf(glass("a"))
            ),
        )

        // When
        val history = useCase(periodOf(HistoryRange.Week, today, DayOfWeek.MONDAY), today).first()

        // Then
        assertThat(history.canGoPrevious).isTrue()
        assertThat(history.canGoNext).isFalse()
    }

    @Test
    fun `given the first logged day in the current week, when observing it, then should not go back`() = runTest {
        // Given
        val useCase = useCase(
            DailyRecord(
                LocalDate(2026, 12, 22),
                target = 2000,
                unit = VolumeUnit.Milliliter,
                glasses = listOf(glass("a"))
            ),
        )

        // When
        val history = useCase(periodOf(HistoryRange.Week, today, DayOfWeek.MONDAY), today).first()

        // Then
        assertThat(history.canGoPrevious).isFalse()
    }

    @Test
    fun `given a year, when observing it, then should give one monthly daily average per month`() = runTest {
        // Given
        val useCase = useCase(
            DailyRecord(
                LocalDate(2026, 3, 1),
                target = 2000,
                unit = VolumeUnit.Milliliter,
                glasses = listOf(glass("a", 1000))
            ),
            DailyRecord(
                LocalDate(2026, 3, 2),
                target = 2000,
                unit = VolumeUnit.Milliliter,
                glasses = listOf(glass("b", 2000))
            ),
        )

        // When
        val history = useCase(periodOf(HistoryRange.Year, today, DayOfWeek.MONDAY), today).first()

        // Then
        assertThat(history.entries).hasSize(12)
        assertThat(history.entries[2].date).isEqualTo(LocalDate(2026, 3, 1))
        assertThat(history.entries[2].consumedVolume).isEqualTo(1500)
        assertThat(history.entries[2].target).isEqualTo(2000)
        assertThat(history.entries[3].consumedVolume).isNull()
    }
}
