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
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import net.opatry.h2go.preference.domain.VolumeUnit
import net.opatry.h2go.tracking.fake.FakeClock
import net.opatry.h2go.tracking.fake.FakeDailyRecordRepository
import net.opatry.h2go.tracking.fake.FakeUserPreferencesRepository
import net.opatry.h2go.tracking.fake.aUserPreferences
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import kotlin.time.Instant

class ObserveTodayProgressUseCaseTest {
    private val today = LocalDate(2026, 12, 21)
    private val clock = FakeClock(Instant.parse("2026-12-21T10:00:00Z"))

    private fun useCase(
        preferences: FakeUserPreferencesRepository,
        records: FakeDailyRecordRepository = FakeDailyRecordRepository(),
    ) = ObserveTodayProgressUseCase(
        observeCurrentDateUseCase = ObserveCurrentDateUseCase(clock) { TimeZone.UTC },
        observeDayUseCase = ObserveDayUseCase(records, preferences),
        userPreferencesRepository = preferences,
    )

    @Test
    fun `given no preferences yet, when observing today, then should have no progress`() = runTest {
        // Given
        val useCase = useCase(FakeUserPreferencesRepository(initialPreferences = null))

        // When
        val progress = useCase().first()

        // Then
        assertThat(progress).isNull()
    }

    @Test
    fun `given preferences and a glass today, when observing today, then should show today's progress`() = runTest {
        // Given
        val preferences = FakeUserPreferencesRepository(aUserPreferences(dailyTarget = 2000, glassVolume = 250))
        val records = FakeDailyRecordRepository(
            DailyRecord(
                date = today,
                target = 2000,
                unit = VolumeUnit.Milliliter,
                glasses = listOf(Glass("a", 250, VolumeUnit.Milliliter, clock.now)),
            ),
        )

        // When
        val progress = useCase(preferences, records)().first()

        // Then
        assertThat(progress?.date).isEqualTo(today)
        assertThat(progress?.consumedVolume).isEqualTo(250)
        assertThat(progress?.target).isEqualTo(2000)
    }
}
