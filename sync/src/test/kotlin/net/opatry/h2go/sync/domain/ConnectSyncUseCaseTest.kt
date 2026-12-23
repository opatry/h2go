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
import net.opatry.h2go.preference.domain.VolumeUnit
import net.opatry.h2go.sync.fake.FakeSyncAccounts
import net.opatry.h2go.sync.fake.FakeSyncLocalStore
import net.opatry.h2go.sync.fake.FakeSyncRemote
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import kotlin.time.Clock
import kotlin.time.Instant

class ConnectSyncUseCaseTest {

    private val date = LocalDate(2026, 12, 21)
    private val remote = FakeSyncRemote()
    private val accounts = FakeSyncAccounts()
    private val device = FakeSyncLocalStore()

    private fun connect() = ConnectSyncUseCase(
        signIn = SignInToSyncUseCase(accounts, device),
        syncNow = SyncNowUseCase(remote, device, accounts, Clock.System),
        localStore = device,
    )

    @Test
    fun `given sign-in fails, when connecting, then sign-in failed and no recap is due`() = runTest {
        // Given
        accounts.signInFailure = SyncException.Unavailable()

        // When
        val result = connect()("token")

        // Then
        assertThat(result).isInstanceOf(ConnectSyncResult.SignInFailed::class.java)
        assertThat(device.observeRestoreRecapPending().first()).isFalse()
    }

    @Test
    fun `given the device last synced with another account, when connecting, then sign-in failed`() = runTest {
        // Given
        device.switchAccount("another user")

        // When
        val result = connect()("token")

        // Then
        assertThat(result).isInstanceOf(ConnectSyncResult.SignInFailed::class.java)
        assertThat(accounts.currentAccount()).isNull()
    }

    @Test
    fun `given the account holds nothing, when connecting, then nothing is restored and no recap is due`() = runTest {
        // When
        val result = connect()("token")

        // Then
        assertThat(result).isEqualTo(ConnectSyncResult.NothingToRestore)
        assertThat(device.observeRestoreRecapPending().first()).isFalse()
    }

    @Test
    fun `given the account holds a day, when connecting, then it is restored and the recap is due`() = runTest {
        // Given: another device already synced a day with the same account
        val otherDevice = FakeSyncLocalStore()
        val day = SyncedDay(date, 2000, VolumeUnit.Milliliter, Instant.fromEpochMilliseconds(1), emptyList())
        otherDevice.changeDay(day)
        SyncNowUseCase(remote, otherDevice, FakeSyncAccounts().signedIn(), Clock.System).invoke()

        // When
        val result = connect()("token")

        // Then
        assertThat(result).isEqualTo(ConnectSyncResult.Restored)
        assertThat(device.days).containsKey(date)
        assertThat(device.observeRestoreRecapPending().first()).isTrue()
    }

    @Test
    fun `given the first sync fails, when connecting, then sync failed and no recap is due`() = runTest {
        // Given
        remote.failure = SyncException.Unavailable()

        // When
        val result = connect()("token")

        // Then
        assertThat(result).isInstanceOf(ConnectSyncResult.SyncFailed::class.java)
        assertThat(device.observeRestoreRecapPending().first()).isFalse()
    }
}
