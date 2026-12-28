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
import net.opatry.h2go.preference.domain.ReminderWindow
import net.opatry.h2go.preference.domain.VolumeUnit
import net.opatry.h2go.tracking.fake.FakeClock
import net.opatry.h2go.tracking.fake.FakeDailyRecordRepository
import net.opatry.h2go.tracking.fake.FakeReminderLog
import net.opatry.h2go.tracking.fake.FakeUserPreferencesRepository
import net.opatry.h2go.tracking.fake.aUserPreferences
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import kotlin.time.Duration.Companion.hours
import kotlin.time.Instant

class ObserveReminderStateUseCaseTest {
    private val today = LocalDate(2026, 12, 21)
    private val clock = FakeClock(Instant.parse("2026-12-21T10:00:00Z"))

    private fun useCase(
        preferences: FakeUserPreferencesRepository,
        records: FakeDailyRecordRepository,
        reminderLog: FakeReminderLog = FakeReminderLog(),
    ) = ObserveReminderStateUseCase(
        observeCurrentDateUseCase = ObserveCurrentDateUseCase(clock) { TimeZone.UTC },
        dailyRecordRepository = records,
        userPreferencesRepository = preferences,
        reminderLog = reminderLog,
    )

    @Test
    fun `given reminders turned off, when observing, then there is no reminder state`() = runTest {
        // Given
        val preferences = FakeUserPreferencesRepository(aUserPreferences())
        val useCase = useCase(preferences, FakeDailyRecordRepository())

        // When
        val state = useCase().first()

        // Then
        assertThat(state).isNull()
    }

    @Test
    fun `given reminders on and nothing logged today, when observing, then no glass and goal not reached`() = runTest {
        // Given
        val preferences = FakeUserPreferencesRepository(
            aUserPreferences(volumeUnit = VolumeUnit.Milliliter).copy(
                areNotificationsEnabled = true,
                notificationsFrequency = 3.hours,
                reminderWindow = ReminderWindow(startHour = 9, endHour = 20),
            )
        )
        val useCase = useCase(preferences, FakeDailyRecordRepository())

        // When
        val state = useCase().first()

        // Then
        assertThat(state).isEqualTo(
            ReminderState(
                lastGlassAt = null,
                goalReached = false,
                frequency = 3.hours,
                window = ReminderWindow(startHour = 9, endHour = 20),
            )
        )
    }

    @Test
    fun `given glasses reaching the target, when observing, then the goal is reached`() = runTest {
        // Given
        val preferences = FakeUserPreferencesRepository(
            aUserPreferences(dailyTarget = 500, glassVolume = 250).copy(
                areNotificationsEnabled = true,
            )
        )
        val records = FakeDailyRecordRepository()
        val glassAt = Instant.parse("2026-12-21T09:15:00Z")
        records.addGlass(today, 500, VolumeUnit.Milliliter, Glass("a", 250, VolumeUnit.Milliliter, glassAt))
        records.addGlass(
            today,
            500,
            VolumeUnit.Milliliter,
            Glass("b", 250, VolumeUnit.Milliliter, Instant.parse("2026-12-21T09:45:00Z"))
        )
        val useCase = useCase(preferences, records)

        // When
        val state = useCase().first()

        // Then
        assertThat(state?.goalReached).isTrue()
        assertThat(state?.lastGlassAt).isEqualTo(Instant.parse("2026-12-21T09:45:00Z"))
    }

    @Test
    fun `given no preferences saved, when observing, then there is no reminder state`() = runTest {
        // Given
        val useCase = useCase(FakeUserPreferencesRepository(initialPreferences = null), FakeDailyRecordRepository())

        // When
        val state = useCase().first()

        // Then
        assertThat(state).isNull()
    }

    @Test
    fun `given glasses logged today below the target, when observing, then the latest glass is kept`() = runTest {
        // Given
        val preferences = FakeUserPreferencesRepository(
            aUserPreferences(dailyTarget = 2000, glassVolume = 250).copy(areNotificationsEnabled = true)
        )
        val records = FakeDailyRecordRepository()
        records.addGlass(
            today,
            2000,
            VolumeUnit.Milliliter,
            Glass("a", 250, VolumeUnit.Milliliter, Instant.parse("2026-12-21T08:00:00Z"))
        )
        records.addGlass(
            today,
            2000,
            VolumeUnit.Milliliter,
            Glass("b", 250, VolumeUnit.Milliliter, Instant.parse("2026-12-21T09:30:00Z"))
        )
        val useCase = useCase(preferences, records)

        // When
        val state = useCase().first()

        // Then
        assertThat(state?.goalReached).isFalse()
        assertThat(state?.lastGlassAt).isEqualTo(Instant.parse("2026-12-21T09:30:00Z"))
    }

    @Test
    fun `given the only glass of today removed, when observing, then there is no last glass`() = runTest {
        // Given
        val preferences = FakeUserPreferencesRepository(
            aUserPreferences(dailyTarget = 2000, glassVolume = 250).copy(areNotificationsEnabled = true)
        )
        val records = FakeDailyRecordRepository()
        records.addGlass(
            today,
            2000,
            VolumeUnit.Milliliter,
            Glass("a", 250, VolumeUnit.Milliliter, Instant.parse("2026-12-21T08:00:00Z")),
        )
        records.removeGlass("a", Instant.parse("2026-12-21T08:05:00Z"))
        val useCase = useCase(preferences, records)

        // When
        val state = useCase().first()

        // Then
        assertThat(state?.lastGlassAt).isNull()
        assertThat(state?.goalReached).isFalse()
    }

    @Test
    fun `given a reminder logged, when observing, then the state has its time`() = runTest {
        // Given
        val preferences = FakeUserPreferencesRepository(aUserPreferences().copy(areNotificationsEnabled = true))
        val reminderAt = Instant.parse("2026-12-21T09:29:00Z")
        val useCase = useCase(preferences, FakeDailyRecordRepository(), FakeReminderLog(reminderAt))

        // When
        val state = useCase().first()

        // Then
        assertThat(state?.lastReminderAt).isEqualTo(reminderAt)
    }

    @Test
    fun `given the reminder log cleared, when observing, then the state has no reminder time`() = runTest {
        // Given
        val preferences = FakeUserPreferencesRepository(aUserPreferences().copy(areNotificationsEnabled = true))
        val reminderLog = FakeReminderLog(Instant.parse("2026-12-21T09:29:00Z"))
        val useCase = useCase(preferences, FakeDailyRecordRepository(), reminderLog)
        reminderLog.clear()

        // When
        val state = useCase().first()

        // Then
        assertThat(state?.lastReminderAt).isNull()
    }
}
