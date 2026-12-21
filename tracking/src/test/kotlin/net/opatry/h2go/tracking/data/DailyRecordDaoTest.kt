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
import androidx.room.useReaderConnection
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import net.opatry.h2go.tracking.data.entity.DailyRecordEntity
import net.opatry.h2go.tracking.data.entity.DailyRecordRow
import net.opatry.h2go.tracking.data.entity.GlassEntity
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test

class DailyRecordDaoTest {
    private lateinit var db: TrackingTestDatabase
    private lateinit var dao: DailyRecordDao

    private val record = DailyRecordEntity(date = "2026-12-21", target = 2000, unit = "Milliliter")
    private val glass = GlassEntity(
        id = "a",
        date = "2026-12-21",
        volume = 250,
        unit = "Milliliter",
        loggedAt = 1_000,
        isRemoved = false,
        updatedAt = 1_000,
    )

    private suspend fun readRemovedGlassUpdates(): List<Pair<String, Long>> = db.useReaderConnection { connection ->
        connection.usePrepared("SELECT id, updatedAt FROM glass WHERE isRemoved = 1") { statement ->
            buildList {
                while (statement.step()) add(statement.getText(0) to statement.getLong(1))
            }
        }
    }

    @BeforeEach
    fun setup() {
        db = Room.inMemoryDatabaseBuilder<TrackingTestDatabase>()
            .setDriver(BundledSQLiteDriver())
            .build()
        dao = db.dailyRecordDao()
    }

    @AfterEach
    fun teardown() = db.close()

    @Test
    fun `given glasses logged out of order, when reading the day, then should sort them by time`() = runTest {
        // Given
        dao.addGlass(record, glass.copy(id = "late", loggedAt = 3_000))
        dao.addGlass(record, glass.copy(id = "early", loggedAt = 1_000))

        // When
        val rows = dao.getRecord(record.date).first()

        // Then
        assertThat(rows.map { it.glass?.id }).containsExactly("early", "late")
    }

    @Test
    fun `given no record, when adding a glass, then should create the record with the glass`() = runTest {
        // When
        dao.addGlass(record, glass)

        // Then
        assertThat(dao.getRecord(record.date).first()).containsExactly(DailyRecordRow(record, glass))
    }

    @Test
    fun `given a record, when adding a glass with another target, then should keep the first target`() = runTest {
        // Given
        dao.addGlass(record, glass)

        // When
        dao.addGlass(record.copy(target = 3000, unit = "Oz"), glass.copy(id = "b"))

        // Then
        val stored = dao.getRecord(record.date).first()
        assertThat(stored.map { it.record }).containsOnly(record)
        assertThat(stored.map { it.glass?.id }).containsExactly("a", "b")
    }

    @Test
    fun `given a glass, when removing it, then should keep a trace of the removal`() = runTest {
        // Given
        dao.addGlass(record, glass)

        // When
        val changed = dao.setGlassRemoved("a", isRemoved = true, updatedAt = 2_000)

        // Then
        assertThat(changed).isEqualTo(1)
        assertThat(dao.getRecord(record.date).first()).containsExactly(DailyRecordRow(record, glass = null))
        assertThat(readRemovedGlassUpdates()).containsExactly("a" to 2_000L)
    }

    @Test
    fun `given a removed glass, when removing it again, then should change nothing`() = runTest {
        // Given
        dao.addGlass(record, glass)
        dao.setGlassRemoved("a", isRemoved = true, updatedAt = 2_000)

        // When
        val changed = dao.setGlassRemoved("a", isRemoved = true, updatedAt = 3_000)

        // Then
        assertThat(changed).isZero()
        assertThat(readRemovedGlassUpdates()).containsExactly("a" to 2_000L)
    }
}
