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

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import net.opatry.h2go.preference.domain.VolumeUnit
import net.opatry.h2go.sync.domain.ConnectSyncUseCase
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
    fun `given the account picker is cancelled, when signing in, then the step is idle and nothing happens`() =
        runTest {
            // Given
            val viewModel = viewModel()
            val events = collectEventsOf(viewModel)

            // When
            viewModel.signIn { null }
            advanceUntilIdle()

            // Then
            assertThat(viewModel.uiState.value).isEqualTo(SyncSignInUiState.Idle)
            assertThat(events).isEmpty()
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
    fun `given the account holds data, when signing in, then the connected state shows and the recap is due`() =
        runTest {
            // Given
            givenAccountHoldsADay()
            val viewModel = viewModel()

            // When
            viewModel.signIn { "token" }
            advanceUntilIdle()

            // Then
            assertThat(viewModel.uiState.value).isEqualTo(SyncSignInUiState.Connected(restored = true))
            assertThat(device.observeRestoreRecapPending().first()).isTrue()
        }

    @Test
    fun `given connected with data, when continuing, then Today follows`() = runTest {
        // Given
        givenAccountHoldsADay()
        val viewModel = viewModel()
        viewModel.signIn { "token" }
        advanceUntilIdle()
        val events = collectEventsOf(viewModel)

        // When
        viewModel.continueAfterSignIn()
        advanceUntilIdle()

        // Then
        assertThat(events).containsExactly(SyncSignInEvent.NavigateToToday)
    }

    @Test
    fun `given the account holds nothing, when signing in, then the connected state shows without the recap`() =
        runTest {
            // Given
            val viewModel = viewModel()

            // When
            viewModel.signIn { "token" }
            advanceUntilIdle()

            // Then
            assertThat(viewModel.uiState.value).isEqualTo(SyncSignInUiState.Connected(restored = false))
            assertThat(device.observeRestoreRecapPending().first()).isFalse()
        }

    @Test
    fun `given connected without data, when continuing, then Preferences follows`() = runTest {
        // Given
        val viewModel = viewModel()
        viewModel.signIn { "token" }
        advanceUntilIdle()
        val events = collectEventsOf(viewModel)

        // When
        viewModel.continueAfterSignIn()
        advanceUntilIdle()

        // Then
        assertThat(events).containsExactly(SyncSignInEvent.NavigateToPreferences)
    }

    @Test
    fun `given the first sync fails, when signing in, then the sync failure is shown`() = runTest {
        // Given
        remote.failure = SyncException.Unavailable()
        val viewModel = viewModel()

        // When
        viewModel.signIn { "token" }
        advanceUntilIdle()

        // Then
        assertThat(viewModel.uiState.value).isEqualTo(SyncSignInUiState.Failed(SyncSignInFailure.Sync))
    }

    @Test
    fun `given not connected, when continuing after sign-in, then nothing follows`() = runTest {
        // Given
        val viewModel = viewModel()
        val events = collectEventsOf(viewModel)

        // When
        viewModel.continueAfterSignIn()
        advanceUntilIdle()

        // Then
        assertThat(events).isEmpty()
    }

    @Test
    fun `given the user skips, when skipping, then Preferences opens over the sign-in without signing in`() = runTest {
        // Given
        val viewModel = viewModel()
        val events = collectEventsOf(viewModel)

        // When
        viewModel.skip()
        advanceUntilIdle()

        // Then
        assertThat(events).containsExactly(SyncSignInEvent.SkipToPreferences)
        assertThat(accounts.currentAccount()).isNull()
    }

    @Test
    fun `given the sync failed, when continuing without sync, then the device signs out and Preferences follows`() =
        runTest {
            // Given
            remote.failure = SyncException.Unavailable()
            val viewModel = viewModel()
            viewModel.signIn { "token" }
            advanceUntilIdle()
            val events = collectEventsOf(viewModel)

            // When
            viewModel.continueWithoutSync()
            advanceUntilIdle()

            // Then
            assertThat(events).containsExactly(SyncSignInEvent.NavigateToPreferences)
            assertThat(accounts.currentAccount()).isNull()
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
}
