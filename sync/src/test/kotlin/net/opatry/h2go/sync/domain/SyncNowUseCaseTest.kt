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

import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import net.opatry.h2go.preference.domain.UserPreferences
import net.opatry.h2go.preference.domain.VolumeUnit
import net.opatry.h2go.sync.fake.FakeSyncAccounts
import net.opatry.h2go.sync.fake.FakeSyncLocalStore
import net.opatry.h2go.sync.fake.FakeSyncRemote
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import kotlin.time.Clock
import kotlin.time.Duration.Companion.hours
import kotlin.time.Instant

class SyncNowUseCaseTest {
    private val date = LocalDate(2026, 12, 21)
    private val remote = FakeSyncRemote()
    private val phone = FakeSyncLocalStore()
    private val tablet = FakeSyncLocalStore()
    private val phoneAccounts = FakeSyncAccounts().signedIn()
    private val tabletAccounts = FakeSyncAccounts().signedIn()
    private val preferences = UserPreferences(
        dailyTarget = 2000,
        glassVolume = 250,
        volumeUnit = VolumeUnit.Milliliter,
        areNotificationsEnabled = false,
        notificationsFrequency = 2.hours,
    )

    private fun timeAt(millis: Long) = Instant.fromEpochMilliseconds(millis)

    private fun glassOf(id: String, loggedAt: Long = 1, isRemoved: Boolean = false) = SyncedGlass(
        id = id,
        volume = 250,
        unit = VolumeUnit.Milliliter,
        loggedAt = timeAt(loggedAt),
        isRemoved = isRemoved,
        updatedAt = timeAt(loggedAt),
    )

    private fun dayWith(vararg glasses: SyncedGlass) =
        SyncedDay(date, 2000, VolumeUnit.Milliliter, timeAt(1), glasses.toList())

    private suspend fun sync(store: FakeSyncLocalStore, accounts: FakeSyncAccounts) =
        SyncNowUseCase(remote, store, accounts, Clock.System).invoke()

    @Test
    fun `given glasses logged offline on two devices, when both sync, then both have them all`() = runTest {
        // Given
        phone.changeDay(dayWith(glassOf("a", loggedAt = 1)))
        tablet.changeDay(dayWith(glassOf("b", loggedAt = 2)))

        // When
        sync(phone, phoneAccounts)
        sync(tablet, tabletAccounts)
        sync(phone, phoneAccounts)

        // Then
        val expected = listOf("a", "b")
        assertThat(phone.days[date]?.glasses?.map(SyncedGlass::id)).containsExactlyElementsOf(expected)
        assertThat(tablet.days[date]?.glasses?.map(SyncedGlass::id)).containsExactlyElementsOf(expected)
    }

    @Test
    fun `given a glass removed on one device, when the other syncs later, then it stays removed`() = runTest {
        // Given
        phone.changeDay(dayWith(glassOf("a")))
        sync(phone, phoneAccounts)
        sync(tablet, tabletAccounts)
        phone.changeDay(dayWith(glassOf("a", isRemoved = true)))
        sync(phone, phoneAccounts)

        // When
        val result = sync(tablet, tabletAccounts)

        // Then
        assertThat(result).isEqualTo(SyncResult.Synced(hasRemoteData = true))
        assertThat(tablet.days[date]?.glasses?.single()?.isRemoved).isTrue()
    }

    @Test
    fun `given a device synced before, when another pushes a late glass, then it receives it`() = runTest {
        // Given
        sync(tablet, tabletAccounts)
        phone.changeDay(dayWith(glassOf("late")))
        sync(phone, phoneAccounts)

        // When
        sync(tablet, tabletAccounts)

        // Then
        assertThat(tablet.days[date]?.glasses?.map(SyncedGlass::id)).containsExactly("late")
    }

    @Test
    fun `given changes already received, when the remote returns them again, then nothing is written`() = runTest {
        // Given
        remote.overlap = 10
        phone.changeDay(dayWith(glassOf("a")))
        phone.changeSettings(SyncedSettings(preferences, timeAt(1)))
        sync(phone, phoneAccounts)
        sync(tablet, tabletAccounts)
        val savesBefore = tablet.saves

        // When
        val result = sync(tablet, tabletAccounts)

        // Then
        assertThat(result).isEqualTo(SyncResult.Synced(hasRemoteData = true))
        assertThat(tablet.saves).isEqualTo(savesBefore)
        assertThat(tablet.days[date]?.glasses?.map(SyncedGlass::id)).containsExactly("a")
    }

    @Test
    fun `given a push that fails, then the glass stays pending and the local data is kept`() = runTest {
        // Given
        phone.changeDay(dayWith(glassOf("a")))
        remote.failure = IllegalStateException("offline")

        // When
        val result = sync(phone, phoneAccounts)

        // Then
        assertThat(result).isInstanceOf(SyncResult.Failed::class.java)
        assertThat(phone.days[date]?.glasses?.map(SyncedGlass::id)).containsExactly("a")
        assertThat(phone.pendingDates).containsExactly(date)
    }

    @Test
    fun `given a failed sync, when the network is back, then the pending glass is pushed`() = runTest {
        // Given
        phone.changeDay(dayWith(glassOf("a")))
        remote.failure = IllegalStateException("offline")
        sync(phone, phoneAccounts)
        remote.failure = null

        // When
        val result = sync(phone, phoneAccounts)

        // Then
        assertThat(result).isEqualTo(SyncResult.Synced(hasRemoteData = true))
        assertThat(remote.days[date]?.glasses?.map(SyncedGlass::id)).containsExactly("a")
        assertThat(phone.pendingDates).isEmpty()
    }

    @Test
    fun `given no account signed in, when syncing, then local data is untouched`() = runTest {
        // Given
        phone.changeDay(dayWith(glassOf("a")))
        phoneAccounts.signOut()

        // When
        val result = sync(phone, phoneAccounts)

        // Then
        assertThat(result).isInstanceOf(SyncResult.Failed::class.java)
        assertThat((result as SyncResult.Failed).exception).isInstanceOf(SyncException.NotSignedIn::class.java)
        assertThat(phone.pendingDates).containsExactly(date)
    }

    @Test
    fun `given data of a newer format, when syncing, then it is refused and local data is kept`() = runTest {
        // Given
        phone.changeDay(dayWith(glassOf("a")))
        remote.remoteFormatVersion = 2

        // When
        val result = sync(phone, phoneAccounts)

        // Then
        assertThat(result).isInstanceOf(SyncResult.Failed::class.java)
        assertThat((result as SyncResult.Failed).exception).isInstanceOf(SyncException.FormatTooRecent::class.java)
        assertThat(phone.days[date]?.glasses?.map(SyncedGlass::id)).containsExactly("a")
    }

    @Test
    fun `given settings changed first on the phone, when the tablet syncs, then the later ones win`() = runTest {
        // Given
        phone.changeSettings(SyncedSettings(preferences.copy(dailyTarget = 1500), timeAt(1)))
        sync(phone, phoneAccounts)
        tablet.changeSettings(SyncedSettings(preferences.copy(dailyTarget = 3000), timeAt(9)))

        // When
        sync(tablet, tabletAccounts)
        sync(phone, phoneAccounts)

        // Then
        assertThat(phone.settings?.preferences?.dailyTarget).isEqualTo(3000)
        assertThat(tablet.settings?.preferences?.dailyTarget).isEqualTo(3000)
    }

    @Test
    fun `given an older offline settings change, when it syncs after a newer one, then it is kept out`() = runTest {
        // Given
        tablet.changeSettings(SyncedSettings(preferences.copy(dailyTarget = 3000), timeAt(9)))
        sync(tablet, tabletAccounts)
        phone.changeSettings(SyncedSettings(preferences.copy(dailyTarget = 1500), timeAt(2)))

        // When
        sync(phone, phoneAccounts)

        // Then
        assertThat(remote.settings?.preferences?.dailyTarget).isEqualTo(3000)
        assertThat(phone.settings?.preferences?.dailyTarget).isEqualTo(3000)
    }

    @Test
    fun `given a sync, when it succeeds, then the last sync time is recorded`() = runTest {
        // When
        sync(phone, phoneAccounts)

        // Then
        assertThat(phone.observeLastSyncedAt().first()).isNotNull()
    }
}
