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

package net.opatry.h2go.app.sync.presentation

import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import kotlin.time.Instant

class SyncAgeTest {

    private val zone = TimeZone.UTC
    private val now = Instant.parse("2026-12-23T12:00:00Z")

    @Test
    fun `given never synced, when computing the age, then should be never`() {
        // Given
        val lastSyncedAt = null

        // When
        val age = SyncAge.between(lastSyncedAt, now, zone)

        // Then
        assertThat(age).isEqualTo(SyncAge.Never)
    }

    @Test
    fun `given synced 30 seconds ago, when computing the age, then should be just now`() {
        // Given
        val lastSyncedAt = Instant.parse("2026-12-23T11:59:30Z")

        // When
        val age = SyncAge.between(lastSyncedAt, now, zone)

        // Then
        assertThat(age).isEqualTo(SyncAge.JustNow)
    }

    @Test
    fun `given synced in the future, when computing the age, then should be just now`() {
        // Given
        val lastSyncedAt = Instant.parse("2026-12-23T12:05:00Z")

        // When
        val age = SyncAge.between(lastSyncedAt, now, zone)

        // Then
        assertThat(age).isEqualTo(SyncAge.JustNow)
    }

    @Test
    fun `given synced 5 minutes ago, when computing the age, then should be 5 minutes`() {
        // Given
        val lastSyncedAt = Instant.parse("2026-12-23T11:55:00Z")

        // When
        val age = SyncAge.between(lastSyncedAt, now, zone)

        // Then
        assertThat(age).isEqualTo(SyncAge.Minutes(5))
    }

    @Test
    fun `given synced 3 hours ago on the same day, when computing the age, then should be 3 hours`() {
        // Given
        val lastSyncedAt = Instant.parse("2026-12-23T09:00:00Z")

        // When
        val age = SyncAge.between(lastSyncedAt, now, zone)

        // Then
        assertThat(age).isEqualTo(SyncAge.Hours(3))
    }

    @Test
    fun `given synced the evening before, when computing the age, then should be yesterday`() {
        // Given
        val lastSyncedAt = Instant.parse("2026-12-22T23:00:00Z")

        // When
        val age = SyncAge.between(lastSyncedAt, now, zone)

        // Then
        assertThat(age).isEqualTo(SyncAge.Yesterday)
    }

    @Test
    fun `given synced 3 days ago, when computing the age, then should be 3 days`() {
        // Given
        val lastSyncedAt = Instant.parse("2026-12-20T10:00:00Z")

        // When
        val age = SyncAge.between(lastSyncedAt, now, zone)

        // Then
        assertThat(age).isEqualTo(SyncAge.Days(3))
    }

    @Test
    fun `given synced 7 days ago, when computing the age, then should still be days`() {
        // Given
        val lastSyncedAt = Instant.parse("2026-12-16T10:00:00Z")

        // When
        val age = SyncAge.between(lastSyncedAt, now, zone)

        // Then
        assertThat(age).isEqualTo(SyncAge.Days(7))
    }

    @Test
    fun `given synced more than a week ago, when computing the age, then should be the date`() {
        // Given
        val lastSyncedAt = Instant.parse("2026-12-10T10:00:00Z")

        // When
        val age = SyncAge.between(lastSyncedAt, now, zone)

        // Then
        assertThat(age).isEqualTo(SyncAge.Date(LocalDate(2026, 12, 10)))
    }
}
