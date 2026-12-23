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

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import net.opatry.h2go.preference.domain.VolumeUnit
import net.opatry.h2go.sync.domain.ConnectSyncUseCase
import net.opatry.h2go.sync.domain.ObserveSyncStatusUseCase
import net.opatry.h2go.sync.domain.SignInToSyncUseCase
import net.opatry.h2go.sync.domain.SignOutOfSyncUseCase
import net.opatry.h2go.sync.domain.SyncException
import net.opatry.h2go.sync.domain.SyncNowUseCase
import net.opatry.h2go.sync.domain.SyncedDay
import net.opatry.h2go.sync.fake.FakeSyncAccounts
import net.opatry.h2go.sync.fake.FakeSyncLocalStore
import net.opatry.h2go.sync.fake.FakeSyncRemote
import net.opatry.test.util.MainDispatcherExtension
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.ExtendWith
import kotlin.time.Clock
import kotlin.time.Instant

@OptIn(ExperimentalCoroutinesApi::class)
@ExtendWith(MainDispatcherExtension::class)
class SyncSignInViewModelTest {

    private val date = LocalDate(2026, 12, 21)
    private val remote = FakeSyncRemote()
    private val accounts = FakeSyncAccounts()
    private val device = FakeSyncLocalStore()

    private fun viewModel() = SyncSignInViewModel(
        connectSync = ConnectSyncUseCase(
            signIn = SignInToSyncUseCase(accounts, device),
            syncNow = SyncNowUseCase(remote, device, accounts, Clock.System),
            localStore = device,
        ),
        signOutOfSync = SignOutOfSyncUseCase(accounts),
        observeSyncStatus = ObserveSyncStatusUseCase(accounts, device),
    )

    private fun TestScope.collectEventsOf(viewModel: SyncSignInViewModel): MutableList<SyncSignInEvent> {
        val events = mutableListOf<SyncSignInEvent>()
        // A shared flow drops the events nobody collects yet, so collect from before the first action.
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.events.collect { events += it }
        }
        return events
    }

    private suspend fun givenAccountHoldsADay() {
        val otherDevice = FakeSyncLocalStore()
        val day = SyncedDay(date, 2000, VolumeUnit.Milliliter, Instant.fromEpochMilliseconds(1), emptyList())
        otherDevice.changeDay(day)
        SyncNowUseCase(remote, otherDevice, FakeSyncAccounts().signedIn(), Clock.System).invoke()
    }

    @Test
    fun `given no account connected, when loading, then the sheet offers to sign in`() = runTest {
        // Given
        val viewModel = viewModel()

        // When
        viewModel.loadSignIn()
        advanceUntilIdle()

        // Then
        assertThat(viewModel.uiState.value).isEqualTo(SyncSignInUiState.SignedOut)
    }

    @Test
    fun `given an account connected in an earlier step, when loading, then the backup is on`() = runTest {
        // Given
        accounts.signedIn()
        val viewModel = viewModel()

        // When
        viewModel.loadSignIn()
        advanceUntilIdle()

        // Then
        assertThat(viewModel.uiState.value).isEqualTo(SyncSignInUiState.BackupOn)
    }

    @Test
    fun `given a failed sign-in, when loading again, then the failure stays`() = runTest {
        // Given
        remote.failure = SyncException.Unavailable()
        val viewModel = viewModel()
        viewModel.signIn { "token" }
        advanceUntilIdle()

        // When
        viewModel.loadSignIn()
        advanceUntilIdle()

        // Then
        assertThat(viewModel.uiState.value).isEqualTo(SyncSignInUiState.Failed(SyncSignInFailure.Sync))
    }

    @Test
    fun `given the account picker is cancelled, when signing in, then the sheet still offers to sign in`() = runTest {
        // Given
        val viewModel = viewModel()
        val events = collectEventsOf(viewModel)

        // When
        viewModel.signIn { null }
        advanceUntilIdle()

        // Then
        assertThat(viewModel.uiState.value).isEqualTo(SyncSignInUiState.SignedOut)
        assertThat(events).isEmpty()
    }

    @Test
    fun `given a sign-in is running, when signing in again, then the second picker never opens`() = runTest {
        // Given
        val viewModel = viewModel()
        viewModel.signIn { awaitCancellation() }
        advanceUntilIdle()

        // When
        viewModel.signIn { error("A second account picker opened") }
        advanceUntilIdle()

        // Then
        assertThat(viewModel.uiState.value).isEqualTo(SyncSignInUiState.Loading)
    }

    @Test
    fun `given sign-in fails, when signing in, then the sign-in failure is shown`() = runTest {
        // Given
        accounts.signInFailure = SyncException.Unavailable()
        val viewModel = viewModel()

        // When
        viewModel.signIn { "token" }
        advanceUntilIdle()

        // Then
        assertThat(viewModel.uiState.value).isEqualTo(SyncSignInUiState.Failed(SyncSignInFailure.SignIn))
    }

    @Test
    fun `given the quota is reached, when signing in, then the quota failure is shown`() = runTest {
        // Given
        remote.failure = SyncException.QuotaReached()
        val viewModel = viewModel()

        // When
        viewModel.signIn { "token" }
        advanceUntilIdle()

        // Then
        assertThat(viewModel.uiState.value).isEqualTo(SyncSignInUiState.Failed(SyncSignInFailure.QuotaReached))
    }

    @Test
    fun `given the sync failed, when signing in again, then it can succeed`() = runTest {
        // Given
        remote.failure = SyncException.Unavailable()
        val viewModel = viewModel()
        viewModel.signIn { "token" }
        advanceUntilIdle()
        remote.failure = null

        // When
        viewModel.signIn { "token" }
        advanceUntilIdle()

        // Then
        assertThat(viewModel.uiState.value).isEqualTo(SyncSignInUiState.BackupOn)
    }

    @Test
    fun `given no account on the device, when signing in, then the no-account failure is shown`() = runTest {
        // Given
        val viewModel = viewModel()

        // When
        viewModel.signIn { throw SyncException.NoAccountAvailable() }
        advanceUntilIdle()

        // Then
        assertThat(viewModel.uiState.value).isEqualTo(SyncSignInUiState.Failed(SyncSignInFailure.NoAccount))
    }

    @Test
    fun `given the account picker fails, when signing in, then the sign-in failure is shown`() = runTest {
        // Given
        val viewModel = viewModel()

        // When
        viewModel.signIn { throw SyncException.Unavailable() }
        advanceUntilIdle()

        // Then
        assertThat(viewModel.uiState.value).isEqualTo(SyncSignInUiState.Failed(SyncSignInFailure.SignIn))
    }

    @Test
    fun `given the account holds data, when signing in then closing, then the data is restored and the recap is due`() =
        runTest {
            // Given
            givenAccountHoldsADay()
            val viewModel = viewModel()
            val events = collectEventsOf(viewModel)

            // When
            viewModel.signIn { "token" }
            advanceUntilIdle()
            val connected = viewModel.uiState.value
            viewModel.close()
            advanceUntilIdle()

            // Then
            assertThat(connected).isEqualTo(SyncSignInUiState.Restored)
            assertThat(device.observeRestoreRecapPending().first()).isTrue()
            assertThat(accounts.currentAccount()).isNotNull()
            assertThat(events).containsExactly(SyncSignInEvent.DataRestored)
        }

    @Test
    fun `given the account holds nothing, when signing in then closing, then the backup is on without the recap`() =
        runTest {
            // Given
            val viewModel = viewModel()
            val events = collectEventsOf(viewModel)

            // When
            viewModel.signIn { "token" }
            advanceUntilIdle()
            viewModel.close()
            advanceUntilIdle()

            // Then
            assertThat(viewModel.uiState.value).isEqualTo(SyncSignInUiState.BackupOn)
            assertThat(device.observeRestoreRecapPending().first()).isFalse()
            assertThat(accounts.currentAccount()).isNotNull()
            assertThat(events).containsExactly(SyncSignInEvent.BackupTurnedOn)
        }

    @Test
    fun `given nothing was tried, when closing, then nobody is signed in and nothing follows`() = runTest {
        // Given
        val viewModel = viewModel()
        val events = collectEventsOf(viewModel)

        // When
        viewModel.close()
        advanceUntilIdle()

        // Then
        assertThat(viewModel.uiState.value).isEqualTo(SyncSignInUiState.SignedOut)
        assertThat(accounts.currentAccount()).isNull()
        assertThat(events).isEmpty()
    }

    @Test
    fun `given the sync failed, when closing, then the device signs out and nothing follows`() = runTest {
        // Given
        remote.failure = SyncException.Unavailable()
        val viewModel = viewModel()
        val events = collectEventsOf(viewModel)
        viewModel.signIn { "token" }
        advanceUntilIdle()

        // When
        viewModel.close()
        advanceUntilIdle()

        // Then
        assertThat(viewModel.uiState.value).isEqualTo(SyncSignInUiState.SignedOut)
        assertThat(accounts.currentAccount()).isNull()
        assertThat(events).isEmpty()
    }

    @Test
    fun `given a sign-in is running, when closing, then it is given up`() = runTest {
        // Given
        val picker = CompletableDeferred<String?>()
        val viewModel = viewModel()
        viewModel.signIn { picker.await() }
        advanceUntilIdle()

        // When
        viewModel.close()
        advanceUntilIdle()
        picker.complete("token")
        advanceUntilIdle()

        // Then
        assertThat(viewModel.uiState.value).isEqualTo(SyncSignInUiState.SignedOut)
        assertThat(accounts.currentAccount()).isNull()
    }
}
