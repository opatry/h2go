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
import kotlinx.coroutines.test.runTest
import net.opatry.h2go.tracking.data.entity.DailyRecordEntity
import net.opatry.h2go.tracking.data.entity.GlassEntity
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test

class DailyRecordSyncDaoTest {
    private lateinit var db: TrackingTestDatabase
    private lateinit var dao: DailyRecordDao
    private lateinit var syncDao: DailyRecordSyncDao

    private val day = "2026-12-21"

    private fun glass(id: String, updatedAt: Long = 1_000, isRemoved: Boolean = false) = GlassEntity(
        id = id,
        date = day,
        volume = 250,
        unit = "Milliliter",
        loggedAt = 1_000,
        isRemoved = isRemoved,
        updatedAt = updatedAt,
    )

    @BeforeEach
    fun setup() {
        db = Room.inMemoryDatabaseBuilder<TrackingTestDatabase>()
            .setDriver(BundledSQLiteDriver())
            .build()
        dao = db.dailyRecordDao()
        syncDao = db.dailyRecordSyncDao()
    }

    @AfterEach
    fun teardown() = db.close()

    @Test
    fun `given a glass added, when reading the pending days, then should have the day with its glass`() = runTest {
        // Given
        dao.addGlass(DailyRecordEntity(day, 2000, "Milliliter", updatedAt = 1_000), glass("a"))

        // When
        val pending = syncDao.getPendingRecords()

        // Then
        assertThat(pending).containsExactly(DailyRecordEntity(day, 2000, "Milliliter", updatedAt = 1_000))
        assertThat(syncDao.getGlassesOf(listOf(day)).single().pendingSync).isTrue()
    }

    @Test
    fun `given a day pushed, when reading the pending days, then should have none`() = runTest {
        // Given
        dao.addGlass(DailyRecordEntity(day, 2000, "Milliliter", updatedAt = 1_000), glass("a"))

        // When
        syncDao.markRecordPushed(day, updatedAt = 1_000)
        syncDao.markGlassPushed("a", updatedAt = 1_000)

        // Then
        assertThat(syncDao.getPendingRecords()).isEmpty()
    }

    @Test
    fun `given a target changed after the day was read, when marking it pushed, then should stay pending`() = runTest {
        // Given
        dao.addGlass(DailyRecordEntity(day, 2000, "Milliliter", updatedAt = 1_000), glass("a"))
        dao.updateTarget(day, 2500, "Milliliter", updatedAt = 2_000)

        // When
        syncDao.markRecordPushed(day, updatedAt = 1_000)

        // Then
        assertThat(syncDao.getPendingRecords()).hasSize(1)
    }

    @Test
    fun `given a glass removed, when reading the glasses of the day, then should keep it as a tombstone`() = runTest {
        // Given
        dao.addGlass(DailyRecordEntity(day, 2000, "Milliliter", updatedAt = 1_000), glass("a"))
        dao.setGlassRemoved("a", isRemoved = true, updatedAt = 2_000)

        // When
        val glasses = syncDao.getGlassesOf(listOf(day))

        // Then
        assertThat(glasses).containsExactly(glass("a", updatedAt = 2_000, isRemoved = true).copy(pendingSync = true))
    }

    @Test
    fun `given a remote day, when saving it, then should write it as not pending`() = runTest {
        // When
        syncDao.upsertFromRemote(
            records = listOf(DailyRecordEntity(day, 1500, "Milliliter", updatedAt = 3_000, pendingSync = false)),
            glasses = listOf(glass("remote").copy(pendingSync = false)),
        )

        // Then
        assertThat(syncDao.getPendingRecords()).isEmpty()
        assertThat(syncDao.getRecords(listOf(day))).containsExactly(
            DailyRecordEntity(day, 1500, "Milliliter", updatedAt = 3_000, pendingSync = false),
        )
        assertThat(syncDao.getGlassesOf(listOf(day))).containsExactly(glass("remote").copy(pendingSync = false))
    }

    @Test
    fun `given a remote glass of a known day, when saving it, then should replace the local version`() = runTest {
        // Given
        dao.addGlass(DailyRecordEntity(day, 2000, "Milliliter", updatedAt = 1_000), glass("a"))
        syncDao.markGlassPushed("a", updatedAt = 1_000)

        // When
        syncDao.upsertFromRemote(
            records = listOf(DailyRecordEntity(day, 2000, "Milliliter", updatedAt = 1_000, pendingSync = false)),
            glasses = listOf(glass("a", updatedAt = 4_000, isRemoved = true).copy(pendingSync = false)),
        )

        // Then
        assertThat(syncDao.getGlassesOf(listOf(day)).single().isRemoved).isTrue()
    }
}
