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
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import kotlin.time.Instant

class RoomReminderLogTest {
    private lateinit var db: TrackingTestDatabase
    private lateinit var reminderLog: RoomReminderLog

    @BeforeEach
    fun setUp() {
        db = Room.inMemoryDatabaseBuilder<TrackingTestDatabase>()
            .setDriver(BundledSQLiteDriver())
            .build()
        reminderLog = RoomReminderLog(db.reminderLogDao())
    }

    @AfterEach
    fun tearDown() {
        db.close()
    }

    @Test
    fun `given nothing recorded, when observing, then there is no reminder time`() = runTest {
        // Given

        // When
        val lastReminderAt = reminderLog.observeLastReminderAt().first()

        // Then
        assertThat(lastReminderAt).isNull()
    }

    @Test
    fun `given a reminder recorded, when observing, then its time is read back`() = runTest {
        // Given
        val at = Instant.parse("2026-12-21T09:29:00Z")

        // When
        reminderLog.record(at)
        val lastReminderAt = reminderLog.observeLastReminderAt().first()

        // Then
        assertThat(lastReminderAt).isEqualTo(at)
    }

    @Test
    fun `given a later reminder recorded, when observing, then the latest time replaces the earlier one`() = runTest {
        // Given
        reminderLog.record(Instant.parse("2026-12-21T09:29:00Z"))

        // When
        reminderLog.record(Instant.parse("2026-12-21T11:29:00Z"))
        val lastReminderAt = reminderLog.observeLastReminderAt().first()

        // Then
        assertThat(lastReminderAt).isEqualTo(Instant.parse("2026-12-21T11:29:00Z"))
    }

    @Test
    fun `given a reminder recorded, when cleared, then there is no reminder time`() = runTest {
        // Given
        reminderLog.record(Instant.parse("2026-12-21T09:29:00Z"))

        // When
        reminderLog.clear()
        val lastReminderAt = reminderLog.observeLastReminderAt().first()

        // Then
        assertThat(lastReminderAt).isNull()
    }
}
