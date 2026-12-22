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

package net.opatry.h2go.tracking.data

import androidx.room.Room
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.minus
import net.opatry.h2go.preference.domain.VolumeUnit
import net.opatry.h2go.tracking.domain.DailyRecord
import net.opatry.h2go.tracking.domain.DailyRecordRepository
import net.opatry.h2go.tracking.domain.Glass
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import kotlin.time.Clock
import kotlin.time.Instant

class DailyRecordRepositoryTest {
    private lateinit var db: TrackingTestDatabase
    private lateinit var repository: DailyRecordRepository

    private val today = LocalDate(2026, 12, 21)
    private val yesterday = LocalDate(2026, 12, 20)
    private val later = Instant.fromEpochMilliseconds(9_000)

    private fun aGlass(id: String, loggedAt: Long = 1_000) =
        Glass(id, volume = 250, VolumeUnit.Milliliter, Instant.fromEpochMilliseconds(loggedAt))

    private suspend fun addGlass(date: LocalDate, glass: Glass) =
        repository.addGlass(date, target = 2000, VolumeUnit.Milliliter, glass)

    @BeforeEach
    fun setup() {
        db = Room.inMemoryDatabaseBuilder<TrackingTestDatabase>()
            .setDriver(BundledSQLiteDriver())
            .build()
        repository = DailyRecordRepositoryImpl(db.dailyRecordDao(), DailyRecordMapper(), Clock.System)
    }

    @AfterEach
    fun teardown() = db.close()

    @Test
    fun `given nothing logged, when observing a day, then should have no record`() = runTest {
        // When
        val record = repository.observeRecord(today).first()

        // Then
        assertThat(record).isNull()
    }

    @Test
    fun `given glasses on two days, when observing one day, then should only have its glasses`() = runTest {
        // Given
        addGlass(yesterday, aGlass("a"))
        addGlass(today, aGlass("b"))

        // When
        val record = repository.observeRecord(today).first()

        // Then
        assertThat(record?.glasses).containsExactly(aGlass("b"))
    }

    @Test
    fun `given three glasses, when removing the second, then should keep the order of the others`() = runTest {
        // Given
        val glasses = listOf(aGlass("a", loggedAt = 1), aGlass("b", loggedAt = 2), aGlass("c", loggedAt = 3))
        glasses.forEach { addGlass(today, it) }

        // When
        val isRemoved = repository.removeGlass("b", later)

        // Then
        assertThat(isRemoved).isTrue()
        assertThat(repository.observeRecord(today).first()?.glasses).containsExactly(glasses[0], glasses[2])
    }

    @Test
    fun `given an unknown glass, when removing it, then should report that nothing was removed`() = runTest {
        // When
        val isRemoved = repository.removeGlass("unknown", later)

        // Then
        assertThat(isRemoved).isFalse()
    }

    @Test
    fun `given days inside and outside a range, when observing it, then should keep those in date order`() = runTest {
        // Given
        addGlass(today, aGlass("c"))
        addGlass(yesterday, aGlass("b"))
        addGlass(yesterday.minus(1, DateTimeUnit.DAY), aGlass("a"))

        // When
        val records = repository.observeRecords(yesterday, today).first()

        // Then
        assertThat(records.map(DailyRecord::date)).containsExactly(yesterday, today)
        assertThat(records.first().glasses).containsExactly(aGlass("b"))
    }

    @Test
    fun `given days logged over time, when observing the first record date, then should be the oldest one`() = runTest {
        // Given
        addGlass(today, aGlass("b"))
        addGlass(yesterday, aGlass("a"))

        // When
        val firstDate = repository.observeFirstRecordDate().first()

        // Then
        assertThat(firstDate).isEqualTo(yesterday)
    }

    @Test
    fun `given nothing logged, when observing the first record date, then should be null`() = runTest {
        // When
        val firstDate = repository.observeFirstRecordDate().first()

        // Then
        assertThat(firstDate).isNull()
    }

    @Test
    fun `given two days, when updating the target of one, then should leave the other unchanged`() = runTest {
        // Given
        addGlass(yesterday, aGlass("a"))
        addGlass(today, aGlass("b"))

        // When
        repository.updateTarget(today, target = 64, VolumeUnit.Oz)

        // Then
        val todayRecord = repository.observeRecord(today).first()
        val yesterdayRecord = repository.observeRecord(yesterday).first()
        assertThat(todayRecord?.target).isEqualTo(64)
        assertThat(todayRecord?.unit).isEqualTo(VolumeUnit.Oz)
        assertThat(yesterdayRecord?.target).isEqualTo(2000)
        assertThat(yesterdayRecord?.unit).isEqualTo(VolumeUnit.Milliliter)
    }

    @Test
    fun `given nothing logged, when updating the target, then should not create a record`() = runTest {
        // When
        repository.updateTarget(today, target = 64, VolumeUnit.Oz)

        // Then
        assertThat(repository.observeRecord(today).first()).isNull()
    }
}
