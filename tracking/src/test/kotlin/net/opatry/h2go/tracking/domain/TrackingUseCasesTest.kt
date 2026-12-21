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
import net.opatry.h2go.preference.domain.withVolumeUnit
import net.opatry.h2go.tracking.fake.FakeClock
import net.opatry.h2go.tracking.fake.FakeDailyRecordRepository
import net.opatry.h2go.tracking.fake.FakeUserPreferencesRepository
import net.opatry.h2go.tracking.fake.aUserPreferences
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.CsvSource
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant

/** The use cases together, on the same storage, as the app runs them. */
class TrackingUseCasesTest {
    private val yesterday = LocalDate(2026, 12, 20)
    private val today = LocalDate(2026, 12, 21)
    private val clock = FakeClock(Instant.parse("2026-12-21T10:00:00Z"))
    private val preferences = FakeUserPreferencesRepository()
    private val records = FakeDailyRecordRepository()

    private val observeDay = ObserveDayUseCase(records, preferences)
    private val addGlass = AddGlassUseCase(records, preferences, clock)
    private val removeGlass = RemoveGlassUseCase(records, clock)
    private val restoreGlass = RestoreGlassUseCase(records, clock)
    private val applyPreferences = ApplyPreferencesUseCase(preferences, records, clock) { TimeZone.UTC }

    private suspend fun progress(date: LocalDate = today) = observeDay(date).first()

    private suspend fun addGlasses(count: Int, date: LocalDate = today) = repeat(count) {
        addGlass(date)
        clock.now += 1.minutes
    }

    @Test
    fun `given nothing logged, when observing today, then should show the target of the preferences`() = runTest {
        // When
        val progress = progress()

        // Then
        assertThat(progress).isEqualTo(
            DayProgress(
                date = today,
                unit = VolumeUnit.Milliliter,
                target = 2000,
                consumedVolume = 0,
                glasses = emptyList(),
                emptyGlassCount = 8,
                glassVolume = 250,
            )
        )
    }

    @Test
    fun `given nothing logged, when adding a glass, then should fill one empty glass`() = runTest {
        // When
        addGlasses(1)

        // Then
        val progress = progress()
        assertThat(progress.consumedVolume).isEqualTo(250)
        assertThat(progress.glasses.map { it.volume }).containsExactly(250)
        assertThat(progress.emptyGlassCount).isEqualTo(7)
    }

    @Test
    fun `given the target reached, when adding a glass, then should go past the target`() = runTest {
        // Given
        addGlasses(8)

        // When
        addGlasses(1)

        // Then
        val progress = progress()
        assertThat(progress.consumedVolume).isEqualTo(2250)
        assertThat(progress.glasses).hasSize(9)
        assertThat(progress.emptyGlassCount).isZero()
    }

    @ParameterizedTest(name = "given {0} glasses of 300 ml, then should have {1} empty glasses up to 2000 ml")
    @CsvSource("0,7", "1,6", "6,1", "7,0")
    fun `given a target that is not a multiple of the glass, then should have a last glass going over it`(
        glassCount: Int,
        expectedEmptyGlasses: Int,
    ) = runTest {
        // Given
        preferences.updateUserPreferences(aUserPreferences(dailyTarget = 2000, glassVolume = 300))

        // When
        addGlasses(glassCount)

        // Then
        assertThat(progress().emptyGlassCount).isEqualTo(expectedEmptyGlasses)
    }

    @Test
    fun `given logged glasses, when changing the glass volume, then should only change the next glasses`() = runTest {
        // Given
        addGlasses(1)

        // When
        applyPreferences(aUserPreferences(glassVolume = 500))
        addGlasses(1)

        // Then
        assertThat(progress().glasses.map { it.volume }).containsExactly(250, 500)
    }

    @Test
    fun `given an empty day, when removing a glass, then should do nothing`() = runTest {
        // When
        val removed = removeGlass(today)

        // Then
        assertThat(removed).isNull()
        assertThat(progress().consumedVolume).isZero()
    }

    @Test
    fun `given glasses, when removing without choosing one, then should remove the last one`() = runTest {
        // Given
        addGlasses(3)
        val glasses = progress().glasses

        // When
        val removed = removeGlass(today)

        // Then
        assertThat(removed).isEqualTo(glasses.last().id)
        assertThat(progress().glasses).isEqualTo(glasses.dropLast(1))
    }

    @Test
    fun `given a glass removed from the middle, when restoring it, then should be back at its place`() = runTest {
        // Given
        addGlasses(3)
        val glasses = progress().glasses
        val removed = removeGlass(today, glasses[1].id)
        assertThat(progress().glasses).containsExactly(glasses[0], glasses[2])

        // When
        restoreGlass(checkNotNull(removed))

        // Then
        assertThat(progress().glasses).isEqualTo(glasses)
    }

    @Test
    fun `given a glass of another day, when removing it from today, then should do nothing`() = runTest {
        // Given
        addGlasses(1, yesterday)
        val glass = progress(yesterday).glasses.single()

        // When
        val removed = removeGlass(today, glass.id)

        // Then
        assertThat(removed).isNull()
        assertThat(progress(yesterday).glasses).containsExactly(glass)
    }

    @Test
    fun `given a glass removed elsewhere meanwhile, when removing it, then should have nothing to undo`() = runTest {
        // Given
        addGlasses(1)
        val outdatedRecords = object : DailyRecordRepository by records {
            override suspend fun removeGlass(glassId: String, removedAt: Instant): Boolean {
                records.removeGlass(glassId, removedAt)
                return records.removeGlass(glassId, removedAt)
            }
        }

        // When
        val removed = RemoveGlassUseCase(outdatedRecords, clock)(today)

        // Then
        assertThat(removed).isNull()
        assertThat(progress().glasses).isEmpty()
    }

    @Test
    fun `given two days logged, when changing the target, then should apply to today only`() = runTest {
        // Given
        addGlasses(1, yesterday)
        addGlasses(1, today)

        // When
        applyPreferences(aUserPreferences(dailyTarget = 3000))

        // Then
        assertThat(progress(today).target).isEqualTo(3000)
        assertThat(progress(yesterday).target).isEqualTo(2000)
    }

    @Test
    fun `given a full day in milliliters, when switching to ounces, then should still be full`() = runTest {
        // Given
        addGlasses(8)

        // When
        applyPreferences(aUserPreferences().withVolumeUnit(VolumeUnit.Oz))

        // Then
        val progress = progress()
        assertThat(progress.unit).isEqualTo(VolumeUnit.Oz)
        assertThat(progress.target).isEqualTo(68)
        assertThat(progress.consumedVolume).isEqualTo(68)
        assertThat(progress.emptyGlassCount).isZero()
    }

    @Test
    fun `given no preferences yet, when adding a glass, then should not log it`() = runTest {
        // Given
        val addGlass = AddGlassUseCase(records, FakeUserPreferencesRepository(initialPreferences = null), clock)

        // When
        addGlass(today)

        // Then
        assertThat(records.observeRecord(today).first()).isNull()
    }
}
