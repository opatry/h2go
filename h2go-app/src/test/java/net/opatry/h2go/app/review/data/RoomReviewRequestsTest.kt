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

package net.opatry.h2go.app.review.data

import androidx.room.Room
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import net.opatry.h2go.app.data.H2GoDatabase
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Test

class RoomReviewRequestsTest {
    private val db = Room.inMemoryDatabaseBuilder<H2GoDatabase>().setDriver(BundledSQLiteDriver()).build()
    private val requests = RoomReviewRequests(db.reviewStateDao())

    @AfterEach
    fun teardown() = db.close()

    @Test
    fun `given no request, when reading the last date, then should be null`() = runTest {
        // When
        val date = requests.lastDate()

        // Then
        assertThat(date).isNull()
    }

    @Test
    fun `given two requests, when reading the last date, then should be the one of the second`() = runTest {
        // Given
        requests.record(LocalDate(2026, 11, 21))
        requests.record(LocalDate(2026, 12, 21))

        // When
        val date = requests.lastDate()

        // Then
        assertThat(date).isEqualTo(LocalDate(2026, 12, 21))
    }
}
