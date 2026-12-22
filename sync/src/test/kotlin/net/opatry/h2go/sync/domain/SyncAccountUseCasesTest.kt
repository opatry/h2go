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

class SyncAccountUseCasesTest {
    private val date = LocalDate(2026, 12, 21)
    private val remote = FakeSyncRemote()
    private val accounts = FakeSyncAccounts()
    private val store = FakeSyncLocalStore()
    private val preferences = UserPreferences(
        dailyTarget = 2000,
        glassVolume = 250,
        volumeUnit = VolumeUnit.Milliliter,
        areNotificationsEnabled = false,
        notificationsFrequency = 2.hours,
    )

    private val signIn = SignInToSyncUseCase(accounts, store)
    private val deleteSyncedData = DeleteSyncedDataUseCase(remote, accounts, store)

    private fun dayWithGlass() = SyncedDay(
        date,
        2000,
        VolumeUnit.Milliliter,
        Instant.fromEpochMilliseconds(1),
        listOf(
            SyncedGlass(
                id = "a",
                volume = 250,
                unit = VolumeUnit.Milliliter,
                loggedAt = Instant.fromEpochMilliseconds(1),
                isRemoved = false,
                updatedAt = Instant.fromEpochMilliseconds(1),
            ),
        ),
    )

    @Test
    fun `given a first sign-in, when signing in, then should be signed in`() = runTest {
        // When
        val result = signIn("token")

        // Then
        assertThat(result).isEqualTo(SignInResult.SignedIn)
        assertThat(accounts.currentAccount()?.id).isEqualTo("user")
    }

    @Test
    fun `given the same account as last time, when signing in, then should be signed in`() = runTest {
        // Given
        SyncNowUseCase(remote, store, accounts, Clock.System).invoke()

        // When
        val result = signIn("token")

        // Then
        assertThat(result).isEqualTo(SignInResult.SignedIn)
    }

    @Test
    fun `given a sign-in failing, when signing in, then should report it and stay signed out`() = runTest {
        // Given
        accounts.signInFailure = IllegalStateException("cancelled")

        // When
        val result = signIn("token")

        // Then
        assertThat(result).isInstanceOf(SignInResult.Failed::class.java)
        assertThat(accounts.currentAccount()).isNull()
    }

    @Test
    fun `given another account than last synced, when signing in, then should sign out and ask`() = runTest {
        // Given
        store.switchAccount("someone-else")

        // When
        val result = signIn("token")

        // Then
        assertThat(result).isEqualTo(SignInResult.DifferentAccount)
        assertThat(accounts.currentAccount()).isNull()
    }

    @Test
    fun `given another account confirmed, when signing in, then should be signed in`() = runTest {
        // Given
        store.switchAccount("someone-else")

        // When
        val result = signIn("token", confirmAccountChange = true)

        // Then
        assertThat(result).isEqualTo(SignInResult.SignedIn)
    }

    @Test
    fun `given a deletion, when deleting the synced data, then the remote data and the account are gone`() = runTest {
        // Given
        accounts.signedIn()
        remote.push(SyncBatch(days = listOf(dayWithGlass())))

        // When
        val result = deleteSyncedData()

        // Then
        assertThat(result).isEqualTo(DeleteSyncedDataResult.Deleted)
        assertThat(remote.days).isEmpty()
        assertThat(accounts.currentAccount()).isNull()
    }

    @Test
    fun `given a deletion, when done, then the data on the device stays pending for a later account`() = runTest {
        // Given
        accounts.signedIn()
        store.changeSettings(SyncedSettings(preferences, Instant.fromEpochMilliseconds(1)))
        store.days[date] = dayWithGlass()

        // When
        deleteSyncedData()

        // Then
        assertThat(store.days[date]?.glasses).hasSize(1)
        assertThat(store.state().accountId).isNull()
        assertThat(store.pendingDates).containsExactly(date)
    }

    @Test
    fun `given no account signed in, when deleting, then should fail without touching the remote`() = runTest {
        // When
        val result = deleteSyncedData()

        // Then
        assertThat(result).isInstanceOf(DeleteSyncedDataResult.Failed::class.java)
    }

    @Test
    fun `given the remote failing during deletion, when deleting, then should report it`() = runTest {
        // Given
        accounts.signedIn()
        remote.failure = IllegalStateException("offline")

        // When
        val result = deleteSyncedData()

        // Then
        assertThat(result).isInstanceOf(DeleteSyncedDataResult.Failed::class.java)
        assertThat(accounts.currentAccount()).isNotNull()
    }

    @Test
    fun `given a signed-in account, when observing the status, then should show it and the last sync`() = runTest {
        // Given
        accounts.signedIn()
        store.saveState(SyncState(lastSyncedAt = Instant.fromEpochMilliseconds(5)))

        // When
        val status = ObserveSyncStatusUseCase(accounts, store)().first()

        // Then
        assertThat(status.account?.id).isEqualTo("user")
        assertThat(status.lastSyncedAt).isEqualTo(Instant.fromEpochMilliseconds(5))
    }

    @Test
    fun `given a sign-out, when signing out, then should be signed out and keep the data`() = runTest {
        // Given
        accounts.signedIn()

        // When
        SignOutOfSyncUseCase(accounts)()

        // Then
        assertThat(accounts.currentAccount()).isNull()
    }

    @Test
    fun `given a sign-in giving no account, when signing in, then should fail as unavailable`() = runTest {
        // Given
        accounts.signInGivesNoAccount = true

        // When
        val result = signIn("token")

        // Then
        assertThat(result).isInstanceOf(SignInResult.Failed::class.java)
        assertThat((result as SignInResult.Failed).exception).isInstanceOf(SyncException.Unavailable::class.java)
    }
}
