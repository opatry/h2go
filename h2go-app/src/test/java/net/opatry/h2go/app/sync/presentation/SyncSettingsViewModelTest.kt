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
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import net.opatry.h2go.diagnostics.AnalyticsEvent
import net.opatry.h2go.preference.domain.VolumeUnit
import net.opatry.h2go.sync.domain.DeleteSyncedDataUseCase
import net.opatry.h2go.sync.domain.ObserveSyncStatusUseCase
import net.opatry.h2go.sync.domain.SignInToSyncUseCase
import net.opatry.h2go.sync.domain.SignOutOfSyncUseCase
import net.opatry.h2go.sync.domain.SyncException
import net.opatry.h2go.sync.domain.SyncNowUseCase
import net.opatry.h2go.sync.domain.SyncedDay
import net.opatry.h2go.sync.domain.SyncedGlass
import net.opatry.h2go.sync.fake.FakeSyncAccounts
import net.opatry.h2go.sync.fake.FakeSyncLocalStore
import net.opatry.h2go.sync.fake.FakeSyncRemote
import net.opatry.test.util.MainDispatcherExtension
import net.opatry.test.util.RecordingAnalytics
import net.opatry.test.util.RecordingAppLogger
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.ExtendWith
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.Arguments
import org.junit.jupiter.params.provider.MethodSource
import kotlin.time.Clock
import kotlin.time.Instant

@OptIn(ExperimentalCoroutinesApi::class)
@ExtendWith(MainDispatcherExtension::class)
class SyncSettingsViewModelTest {
    private val remote = FakeSyncRemote()
    private val accounts = FakeSyncAccounts()
    private val store = FakeSyncLocalStore()
    private val logger = RecordingAppLogger()

    private val analytics = RecordingAnalytics()

    @Test
    fun `given the account picker cancelled, when signing in, then should report cancelled`() = runTest {
        // Given
        val viewModel = viewModel()

        // When
        viewModel.signIn(requestIdToken = { null })
        advanceUntilIdle()

        // Then
        assertThat(analytics.events).containsExactly(
            AnalyticsEvent.SyncSignInResult(AnalyticsEvent.SyncSignInResult.Result.Cancelled),
        )
    }

    private fun viewModel() = SyncSettingsViewModel(
        observeSyncStatus = ObserveSyncStatusUseCase(accounts, store),
        signInToSync = SignInToSyncUseCase(accounts, store),
        signOutOfSync = SignOutOfSyncUseCase(accounts),
        deleteSynced = DeleteSyncedDataUseCase(remote, accounts, store),
        runSync = SyncNowUseCase(remote, store, accounts, Clock.System),
        analytics = analytics,
        logger = logger,
    )

    private val pickedToken: suspend () -> String? = { "token" }
    private val cancelledPick: suspend () -> String? = { null }

    @Test
    fun `given a signed-in account, when loading the status, then should show the account`() = runTest {
        // Given
        accounts.signedIn()
        val viewModel = viewModel()

        // When
        viewModel.loadSyncStatus()
        advanceUntilIdle()
        advanceUntilIdle()

        // Then
        assertThat((viewModel.uiState.value as SyncSettingsUiState.Ready).signedInAs).isEqualTo("user@example.com")
    }

    @Test
    fun `given the user picks an account, when signing in, then should be signed in and synced`() = runTest {
        // Given
        store.changeDay(
            SyncedDay(
                date = LocalDate(2026, 12, 21),
                target = 2000,
                unit = VolumeUnit.Milliliter,
                targetUpdatedAt = Instant.fromEpochMilliseconds(1),
                glasses = listOf(
                    SyncedGlass(
                        id = "a",
                        volume = 250,
                        unit = VolumeUnit.Milliliter,
                        loggedAt = Instant.fromEpochMilliseconds(1),
                        isRemoved = false,
                        updatedAt = Instant.fromEpochMilliseconds(1),
                    ),
                ),
            ),
        )
        val viewModel = viewModel()
        viewModel.loadSyncStatus()
        advanceUntilIdle()

        // When
        viewModel.signIn(pickedToken)
        advanceUntilIdle()

        // Then
        val state = viewModel.uiState.value as SyncSettingsUiState.Ready
        assertThat(state.signedInAs).isEqualTo("user@example.com")
        assertThat(state.isBusy).isFalse()
        assertThat(remote.days).hasSize(1)
    }

    @Test
    fun `given the user cancels the picker, when signing in, then nothing changes`() = runTest {
        // Given
        val viewModel = viewModel()
        viewModel.loadSyncStatus()
        advanceUntilIdle()

        // When
        viewModel.signIn(cancelledPick)
        advanceUntilIdle()

        // Then
        val state = viewModel.uiState.value as SyncSettingsUiState.Ready
        assertThat(state.signedInAs).isNull()
        assertThat(state.isBusy).isFalse()
        assertThat(state.failure).isNull()
    }

    @Test
    fun `given a device synced with another account, when signing in, then should ask before switching`() = runTest {
        // Given
        store.switchAccount("someone-else")
        val viewModel = viewModel()
        viewModel.loadSyncStatus()
        advanceUntilIdle()

        // When
        viewModel.signIn(pickedToken)
        advanceUntilIdle()

        // Then
        val state = viewModel.uiState.value as SyncSettingsUiState.Ready
        assertThat(state.isAccountChangePending).isTrue()
        assertThat(state.signedInAs).isNull()
    }

    @Test
    fun `given the switch confirmed, when signing in, then should be signed in`() = runTest {
        // Given
        store.switchAccount("someone-else")
        val viewModel = viewModel()
        viewModel.loadSyncStatus()
        advanceUntilIdle()
        viewModel.signIn(pickedToken)
        advanceUntilIdle()

        // When
        viewModel.signIn(pickedToken, confirmAccountChange = true)
        advanceUntilIdle()

        // Then
        val state = viewModel.uiState.value as SyncSettingsUiState.Ready
        assertThat(state.signedInAs).isEqualTo("user@example.com")
        assertThat(state.isAccountChangePending).isFalse()
    }

    @Test
    fun `given the switch dismissed, when dismissing it, then the question is closed`() = runTest {
        // Given
        store.switchAccount("someone-else")
        val viewModel = viewModel()
        viewModel.loadSyncStatus()
        advanceUntilIdle()
        viewModel.signIn(pickedToken)
        advanceUntilIdle()

        // When
        viewModel.dismissAccountChange()

        // Then
        assertThat((viewModel.uiState.value as SyncSettingsUiState.Ready).isAccountChangePending).isFalse()
    }

    @Test
    fun `given the sign-in fails, when signing in, then should report a sign-in failure`() = runTest {
        // Given
        accounts.signInFailure = IllegalStateException("offline")
        val viewModel = viewModel()
        viewModel.loadSyncStatus()
        advanceUntilIdle()

        // When
        viewModel.signIn(pickedToken)
        advanceUntilIdle()

        // Then
        assertThat((viewModel.uiState.value as SyncSettingsUiState.Ready).failure).isEqualTo(SyncSettingsFailure.SignIn)
        assertThat(logger.nonFatals).hasSize(1)
    }

    @Test
    fun `given the sync fails, when syncing now, then should report a sync failure`() = runTest {
        // Given
        accounts.signedIn()
        remote.failure = IllegalStateException("offline")
        val viewModel = viewModel()
        viewModel.loadSyncStatus()
        advanceUntilIdle()

        // When
        viewModel.syncNow()
        advanceUntilIdle()

        // Then
        assertThat((viewModel.uiState.value as SyncSettingsUiState.Ready).failure).isEqualTo(SyncSettingsFailure.Sync)
    }

    @Test
    fun `given a sync succeeds, when syncing now, then should report no failure`() = runTest {
        // Given
        accounts.signedIn()
        val viewModel = viewModel()
        viewModel.loadSyncStatus()
        advanceUntilIdle()

        // When
        viewModel.syncNow()
        advanceUntilIdle()

        // Then
        val state = viewModel.uiState.value as SyncSettingsUiState.Ready
        assertThat(state.failure).isNull()
        assertThat(state.isBusy).isFalse()
    }

    @Test
    fun `given a sync is running, when syncing again, then no second sync starts`() = runTest {
        // Given
        accounts.signedIn()
        val viewModel = viewModel()
        viewModel.loadSyncStatus()
        advanceUntilIdle()

        // When
        viewModel.syncNow()
        viewModel.syncNow()
        advanceUntilIdle()

        // Then
        assertThat(remote.pulls).isEqualTo(1)
        assertThat((viewModel.uiState.value as SyncSettingsUiState.Ready).isSyncing).isFalse()
    }

    @Test
    fun `given the synced data deleted, when deleting, then should be signed out without failure`() = runTest {
        // Given
        accounts.signedIn()
        val viewModel = viewModel()
        viewModel.loadSyncStatus()
        advanceUntilIdle()

        // When
        viewModel.deleteSyncedData()
        advanceUntilIdle()

        // Then
        val state = viewModel.uiState.value as SyncSettingsUiState.Ready
        assertThat(state.signedInAs).isNull()
        assertThat(state.failure).isNull()
    }

    @Test
    fun `given the remote refuses the deletion, when deleting, then should keep the account and report it`() = runTest {
        // Given
        accounts.signedIn()
        remote.failure = IllegalStateException("offline")
        val viewModel = viewModel()
        viewModel.loadSyncStatus()
        advanceUntilIdle()

        // When
        viewModel.deleteSyncedData()
        advanceUntilIdle()

        // Then
        val state = viewModel.uiState.value as SyncSettingsUiState.Ready
        assertThat(state.signedInAs).isEqualTo("user@example.com")
        assertThat(state.failure).isEqualTo(SyncSettingsFailure.Delete)
    }

    @Test
    fun `given no account on the device, when signing in, then should report that an account is needed`() = runTest {
        // Given
        val viewModel = viewModel()
        viewModel.loadSyncStatus()
        advanceUntilIdle()

        // When
        viewModel.signIn({ throw SyncException.NoAccountAvailable() })
        advanceUntilIdle()

        // Then
        assertThat((viewModel.uiState.value as SyncSettingsUiState.Ready).failure)
            .isEqualTo(SyncSettingsFailure.NoAccount)
    }

    @Test
    fun `given the account picker fails, when signing in, then should report the sign-in failure`() = runTest {
        // Given
        val viewModel = viewModel()
        viewModel.loadSyncStatus()
        advanceUntilIdle()

        // When
        viewModel.signIn({ throw SyncException.Unavailable() })
        advanceUntilIdle()

        // Then
        assertThat((viewModel.uiState.value as SyncSettingsUiState.Ready).failure)
            .isEqualTo(SyncSettingsFailure.SignIn)
    }

    @Test
    fun `given signed in and up to date, when loading the status, then should show up to date`() = runTest {
        // Given
        accounts.signedIn()
        val viewModel = viewModel()

        // When
        viewModel.loadSyncStatus()
        advanceUntilIdle()

        // Then
        assertThat((viewModel.uiState.value as SyncSettingsUiState.Ready).indicator)
            .isEqualTo(SyncIndicator.UpToDate)
    }

    @Test
    fun `given signed out, when loading the status, then should show not connected`() = runTest {
        // Given
        val viewModel = viewModel()

        // When
        viewModel.loadSyncStatus()
        advanceUntilIdle()

        // Then
        assertThat((viewModel.uiState.value as SyncSettingsUiState.Ready).indicator)
            .isEqualTo(SyncIndicator.NotConnected)
    }

    @Test
    fun `given changes waiting to be pushed, when loading the status, then should show needs sync`() = runTest {
        // Given
        accounts.signedIn()
        store.changeDay(
            SyncedDay(
                LocalDate(2026, 12, 21),
                2000,
                VolumeUnit.Milliliter,
                Instant.fromEpochMilliseconds(1),
                emptyList()
            ),
        )
        val viewModel = viewModel()

        // When
        viewModel.loadSyncStatus()
        advanceUntilIdle()

        // Then
        assertThat((viewModel.uiState.value as SyncSettingsUiState.Ready).indicator)
            .isEqualTo(SyncIndicator.NeedsSync)
    }

    @ParameterizedTest
    @MethodSource("syncFailures")
    fun `given a cause of failure, when syncing now, then should tell it`(
        exception: SyncException,
        failure: SyncSettingsFailure,
        indicator: SyncIndicator,
    ) = runTest {
        // Given
        accounts.signedIn()
        remote.failure = exception
        val viewModel = viewModel()
        viewModel.loadSyncStatus()
        advanceUntilIdle()

        // When
        viewModel.syncNow()
        advanceUntilIdle()

        // Then
        val state = viewModel.uiState.value as SyncSettingsUiState.Ready
        assertThat(state.failure).isEqualTo(failure)
        assertThat(state.indicator).isEqualTo(indicator)
    }

    @Test
    fun `given a sync failed, when another one works in the background, then the failure is gone`() = runTest {
        // Given
        accounts.signedIn()
        remote.failure = SyncException.Offline()
        val viewModel = viewModel()
        viewModel.loadSyncStatus()
        advanceUntilIdle()
        viewModel.syncNow()
        advanceUntilIdle()

        // When
        store.saveState(store.state().copy(lastSyncedAt = Instant.fromEpochMilliseconds(5)))
        advanceUntilIdle()

        // Then
        assertThat((viewModel.uiState.value as SyncSettingsUiState.Ready).failure).isNull()
    }

    @Test
    fun `given a deletion failed, when a sync works in the background, then the failure stays`() = runTest {
        // Given
        accounts.signedIn()
        remote.failure = SyncException.Unavailable()
        val viewModel = viewModel()
        viewModel.loadSyncStatus()
        advanceUntilIdle()
        viewModel.deleteSyncedData()
        advanceUntilIdle()

        // When
        store.saveState(store.state().copy(lastSyncedAt = Instant.fromEpochMilliseconds(5)))
        advanceUntilIdle()

        // Then
        val state = viewModel.uiState.value as SyncSettingsUiState.Ready
        assertThat(state.failure).isEqualTo(SyncSettingsFailure.Delete)
        assertThat(state.indicator).isEqualTo(SyncIndicator.UpToDate)
    }

    companion object {
        @JvmStatic
        fun syncFailures() = listOf(
            Arguments.of(SyncException.Offline(), SyncSettingsFailure.Offline, SyncIndicator.Offline),
            Arguments.of(SyncException.AccessLost(), SyncSettingsFailure.AccessLost, SyncIndicator.Failed),
            Arguments.of(SyncException.QuotaReached(), SyncSettingsFailure.QuotaReached, SyncIndicator.Failed),
            Arguments.of(SyncException.Unavailable(), SyncSettingsFailure.Sync, SyncIndicator.Failed),
            Arguments.of(SyncException.FormatTooRecent(2), SyncSettingsFailure.Sync, SyncIndicator.Failed),
        )
    }
}
