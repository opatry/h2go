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

package net.opatry.h2go.sync.domain

import kotlinx.datetime.LocalDate
import net.opatry.h2go.preference.domain.UserPreferences
import net.opatry.h2go.preference.domain.VolumeUnit
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import kotlin.time.Duration.Companion.hours
import kotlin.time.Instant

class SyncMergeTest {
    private val date = LocalDate(2026, 12, 21)
    private val preferences = UserPreferences(
        dailyTarget = 2000,
        glassVolume = 250,
        volumeUnit = VolumeUnit.Milliliter,
        areNotificationsEnabled = false,
        notificationsFrequency = 2.hours,
    )

    private fun timeAt(millis: Long) = Instant.fromEpochMilliseconds(millis)

    private fun glass(id: String, updatedAt: Long = 1, isRemoved: Boolean = false) = SyncedGlass(
        id = id,
        volume = 250,
        unit = VolumeUnit.Milliliter,
        loggedAt = timeAt(1),
        isRemoved = isRemoved,
        updatedAt = timeAt(updatedAt),
    )

    private fun day(
        target: Int = 2000,
        targetUpdatedAt: Long = 1,
        vararg glasses: SyncedGlass,
    ) = SyncedDay(date, target, VolumeUnit.Milliliter, timeAt(targetUpdatedAt), glasses.toList())

    @Test
    fun `given a glass removed on one device, when merged with a version that keeps it, then it stays removed`() {
        // Given
        val removed = glass("a", updatedAt = 5, isRemoved = true)
        val stillThere = glass("a", updatedAt = 1)

        // When
        val merged = SyncMerge.glass(local = removed, remote = stillThere)
        val mergedReverse = SyncMerge.glass(local = stillThere, remote = removed)

        // Then
        assertThat(merged.isRemoved).isTrue()
        assertThat(mergedReverse.isRemoved).isTrue()
        assertThat(merged.updatedAt).isEqualTo(timeAt(5))
    }

    @Test
    fun `given no local version of a glass, when merging, then should take the remote one`() {
        // Given
        val remote = glass("a")

        // When
        val merged = SyncMerge.glass(local = null, remote = remote)

        // Then
        assertThat(merged).isEqualTo(remote)
    }

    @Test
    fun `given glasses logged on two devices, when merging the days, then should keep both`() {
        // Given
        val local = day(glasses = arrayOf(glass("a")))
        val remote = day(glasses = arrayOf(glass("b")))

        // When
        val merged = SyncMerge.day(local = local, remote = remote)

        // Then
        assertThat(merged.glasses.map(SyncedGlass::id)).containsExactly("a", "b")
    }

    @Test
    fun `given the same glass on both devices, when merging the days, then should keep it once`() {
        // Given
        val local = day(glasses = arrayOf(glass("a")))
        val remote = day(glasses = arrayOf(glass("a")))

        // When
        val merged = SyncMerge.day(local = local, remote = remote)

        // Then
        assertThat(merged.glasses).hasSize(1)
    }

    @Test
    fun `given two targets, when merging the days, then should keep the latest one`() {
        // Given
        val older = day(target = 1500, targetUpdatedAt = 1)
        val newer = day(target = 2500, targetUpdatedAt = 9)

        // When
        val fromOlderLocal = SyncMerge.day(local = older, remote = newer)
        val fromNewerLocal = SyncMerge.day(local = newer, remote = older)

        // Then
        assertThat(fromOlderLocal.target).isEqualTo(2500)
        assertThat(fromNewerLocal.target).isEqualTo(2500)
        assertThat(fromOlderLocal.targetUpdatedAt).isEqualTo(timeAt(9))
    }

    @Test
    fun `given no local day, when merging, then should take the remote day`() {
        // Given
        val remote = day(glasses = arrayOf(glass("a")))

        // When
        val merged = SyncMerge.day(local = null, remote = remote)

        // Then
        assertThat(merged).isEqualTo(remote)
    }

    @Test
    fun `given days of other dates, when merging, then should refuse them`() {
        // Given
        val other = day().copy(date = LocalDate(2026, 12, 20))

        // When / Then
        assertThrows { SyncMerge.day(local = day(), remote = other) }
    }

    @Test
    fun `given a glass of another id, when merging the glasses, then should refuse them`() {
        // When / Then
        assertThrows { SyncMerge.glass(local = glass("a"), remote = glass("b")) }
    }

    @Test
    fun `given settings changed later on the remote, when merging, then should take the remote settings`() {
        // Given
        val local = SyncedSettings(preferences, timeAt(1))
        val remote = SyncedSettings(preferences.copy(dailyTarget = 3000), timeAt(2))

        // When
        val merged = SyncMerge.settings(local = local, remote = remote)

        // Then
        assertThat(merged).isEqualTo(remote)
    }

    @Test
    fun `given settings changed later locally, when merging, then should keep the local settings`() {
        // Given
        val local = SyncedSettings(preferences.copy(dailyTarget = 3000), timeAt(9))
        val remote = SyncedSettings(preferences, timeAt(2))

        // When
        val merged = SyncMerge.settings(local = local, remote = remote)

        // Then
        assertThat(merged).isEqualTo(local)
    }

    @Test
    fun `given no local settings, when merging, then should take the remote settings`() {
        // Given
        val remote = SyncedSettings(preferences, timeAt(2))

        // When
        val merged = SyncMerge.settings(local = null, remote = remote)

        // Then
        assertThat(merged).isEqualTo(remote)
    }
}

private fun assertThrows(block: () -> Unit) {
    val thrown = runCatching(block).exceptionOrNull()
    assertThat(thrown).isInstanceOf(IllegalArgumentException::class.java)
}
