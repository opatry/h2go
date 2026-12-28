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

import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import net.opatry.h2go.diagnostics.AnalyticsEvent.DaySummary
import net.opatry.h2go.preference.domain.VolumeUnit
import net.opatry.h2go.tracking.fake.FakeAnalyticsMarks
import net.opatry.h2go.tracking.fake.FakeClock
import net.opatry.h2go.tracking.fake.FakeDailyRecordRepository
import net.opatry.test.util.RecordingAnalytics
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.CsvSource
import kotlin.time.Instant

class SendDaySummaryUseCaseTest {
    private val clock = FakeClock(Instant.parse("2026-12-21T10:00:00Z"))
    private val analytics = RecordingAnalytics()
    private val marks = FakeAnalyticsMarks()

    @Test
    fun `given no glass ever logged, when running, then should send nothing`() = runTest {
        // Given
        val useCase = useCaseWith(FakeDailyRecordRepository())

        // When
        val isSent = useCase()

        // Then
        assertThat(isSent).isFalse()
        assertThat(analytics.events).isEmpty()
    }

    @Test
    fun `given glasses logged today only, when running, then should send nothing yet`() = runTest {
        // Given
        val useCase = useCaseWith(FakeDailyRecordRepository(recordOn("2026-12-21", glasses = 8)))

        // When
        val isSent = useCase()

        // Then
        assertThat(isSent).isFalse()
        assertThat(analytics.events).isEmpty()
    }

    @Test
    fun `given a finished day with glasses, when running, then should send its summary once`() = runTest {
        // Given
        val useCase = useCaseWith(FakeDailyRecordRepository(recordOn("2026-12-20", glasses = 8)))

        // When
        val firstRun = useCase()
        val secondRun = useCase()

        // Then
        assertThat(firstRun).isTrue()
        assertThat(secondRun).isFalse()
        assertThat(analytics.events).containsExactly(
            DaySummary(goal = DaySummary.Goal.Reached, activeDays = DaySummary.ActiveDays.OneOrTwo),
        )
    }

    @Test
    fun `given a finished day with glasses, when running, then should count the active days of its week`() =
        runTest {
            // Given
            val useCase = useCaseWith(
                FakeDailyRecordRepository(
                    recordOn("2026-12-13", glasses = 8), // outside the 7 days ending on the 20th
                    recordOn("2026-12-15", glasses = 1),
                    recordOn("2026-12-18", glasses = 1),
                    recordOn("2026-12-20", glasses = 4),
                ),
            )

            // When
            useCase()

            // Then
            assertThat(analytics.events).containsExactly(
                DaySummary(goal = DaySummary.Goal.From50To99, activeDays = DaySummary.ActiveDays.ThreeToFive),
            )
        }

    @Test
    fun `given the last summarized day, when running again with a later day, then should send only that later day`() =
        runTest {
            // Given
            val records = FakeDailyRecordRepository(recordOn("2026-12-20", glasses = 8))
            val useCase = useCaseWith(records)
            useCase()
            records.addGlass(LocalDate.parse("2026-12-21"), 2000, VolumeUnit.Milliliter, glassOf(250))
            clock.now = Instant.parse("2026-12-22T10:00:00Z")

            // When
            val isSent = useCase()

            // Then
            assertThat(isSent).isTrue()
            assertThat(analytics.events).hasSize(2)
        }

    @ParameterizedTest
    @CsvSource(
        "999, Under50",
        "1000, From50To99",
        "1999, From50To99",
        "2000, Reached",
        "2500, Reached",
    )
    fun `given a day with a volume, when summarizing it, then should give the share of the target reached`(
        volume: Int,
        goal: DaySummary.Goal,
    ) {
        // Given
        val day = DailyRecord(
            date = LocalDate.parse("2026-12-20"),
            target = 2000,
            unit = VolumeUnit.Milliliter,
            glasses = listOf(glassOf(volume)),
        )

        // When
        val summary = daySummaryOf(day, activeDays = 1)

        // Then
        assertThat(summary.goal).isEqualTo(goal)
    }

    @ParameterizedTest
    @CsvSource("1, OneOrTwo", "2, OneOrTwo", "3, ThreeToFive", "5, ThreeToFive", "6, SixOrSeven", "7, SixOrSeven")
    fun `given a number of active days, when summarizing a day, then should give its range`(
        activeDays: Int,
        range: DaySummary.ActiveDays,
    ) {
        // Given
        val day = recordOn("2026-12-20", glasses = 8)

        // When
        val summary = daySummaryOf(day, activeDays)

        // Then
        assertThat(summary.activeDays).isEqualTo(range)
    }

    private fun useCaseWith(records: FakeDailyRecordRepository) = SendDaySummaryUseCase(
        dailyRecordRepository = records,
        marks = marks,
        analytics = analytics,
        clock = clock,
        timeZoneProvider = TimeZoneProvider { TimeZone.UTC },
    )

    private fun recordOn(date: String, glasses: Int) = DailyRecord(
        date = LocalDate.parse(date),
        target = 2000,
        unit = VolumeUnit.Milliliter,
        glasses = List(glasses) { glassOf(250) },
    )

    private fun glassOf(volume: Int) = Glass(
        id = "glass-$volume",
        volume = volume,
        unit = VolumeUnit.Milliliter,
        loggedAt = clock.now,
    )
}
