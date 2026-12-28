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

package net.opatry.h2go.tracking.data

import androidx.room.Room
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import kotlinx.coroutines.test.runTest
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test

class RoomAnalyticsMarksTest {
    private lateinit var db: TrackingTestDatabase
    private lateinit var marks: RoomAnalyticsMarks

    @BeforeEach
    fun setUp() {
        db = Room.inMemoryDatabaseBuilder<TrackingTestDatabase>()
            .setDriver(BundledSQLiteDriver())
            .build()
        marks = RoomAnalyticsMarks(db.analyticsMarkDao())
    }

    @AfterEach
    fun tearDown() {
        db.close()
    }

    @Test
    fun `given nothing written, when reading a key, then there is no value`() = runTest {
        // Given

        // When
        val value = marks.read("day_summary")

        // Then
        assertThat(value).isNull()
    }

    @Test
    fun `given a value written, when reading its key, then the value is read back`() = runTest {
        // Given
        marks.write("day_summary", "2026-12-20")

        // When
        val value = marks.read("day_summary")

        // Then
        assertThat(value).isEqualTo("2026-12-20")
    }

    @Test
    fun `given a value written twice, when reading its key, then the last value is kept`() = runTest {
        // Given
        marks.write("day_summary", "2026-12-20")

        // When
        marks.write("day_summary", "2026-12-21")

        // Then
        assertThat(marks.read("day_summary")).isEqualTo("2026-12-21")
    }
}
