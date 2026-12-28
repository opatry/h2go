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

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import net.opatry.h2go.diagnostics.Analytics
import net.opatry.h2go.diagnostics.AnalyticsEvent
import net.opatry.h2go.diagnostics.AppLogger
import net.opatry.h2go.sync.domain.DeleteSyncedDataResult
import net.opatry.h2go.sync.domain.DeleteSyncedDataUseCase
import net.opatry.h2go.sync.domain.ObserveSyncStatusUseCase
import net.opatry.h2go.sync.domain.SignInResult
import net.opatry.h2go.sync.domain.SignInToSyncUseCase
import net.opatry.h2go.sync.domain.SignOutOfSyncUseCase
import net.opatry.h2go.sync.domain.SyncException
import net.opatry.h2go.sync.domain.SyncNowUseCase
import net.opatry.h2go.sync.domain.SyncResult
import kotlin.time.Instant

/** What the sync section shows. A failure stays until the next action, so it is state and not a one-shot event. */
sealed interface SyncSettingsUiState {
    data object Idle : SyncSettingsUiState

    data class Ready(
        /** The email, or the id when there is none, of the signed-in account; null when signed out. */
        val signedInAs: String?,
        val lastSyncedAt: Instant?,
        val pendingCount: Int = 0,
        val isBusy: Boolean = false,
        /** A sync is running: the refresh icon turns, and another sync is not started. */
        val isSyncing: Boolean = false,
        val isAccountChangePending: Boolean = false,
        val failure: SyncSettingsFailure? = null,
    ) : SyncSettingsUiState {
        /** What the status row tells. */
        val indicator: SyncIndicator
            get() = when {
                signedInAs == null -> SyncIndicator.NotConnected
                failure == SyncSettingsFailure.Offline -> SyncIndicator.Offline
                failure?.isFromSync == true -> SyncIndicator.Failed
                pendingCount > 0 -> SyncIndicator.NeedsSync
                else -> SyncIndicator.UpToDate
            }
    }
}

enum class SyncIndicator {
    NotConnected,
    UpToDate,
    NeedsSync,
    Offline,
    Failed,
}

enum class SyncSettingsFailure(val isFromSync: Boolean = false) {
    SignIn,
    NoAccount,
    Offline(isFromSync = true),
    AccessLost(isFromSync = true),
    QuotaReached(isFromSync = true),
    Sync(isFromSync = true),
    Delete,
}

private fun SyncException.toSyncFailure(): SyncSettingsFailure = when (this) {
    is SyncException.Offline -> SyncSettingsFailure.Offline

    is SyncException.AccessLost,
    is SyncException.NotSignedIn,
    -> SyncSettingsFailure.AccessLost

    is SyncException.QuotaReached -> SyncSettingsFailure.QuotaReached

    is SyncException.FormatTooRecent,
    is SyncException.NoAccountAvailable,
    is SyncException.Unavailable,
    -> SyncSettingsFailure.Sync
}

@Suppress("LongParameterList") // one use case per action of the section, plus analytics and logging
class SyncSettingsViewModel(
    private val observeSyncStatus: ObserveSyncStatusUseCase,
    private val signInToSync: SignInToSyncUseCase,
    private val signOutOfSync: SignOutOfSyncUseCase,
    private val deleteSynced: DeleteSyncedDataUseCase,
    private val runSync: SyncNowUseCase,
    private val analytics: Analytics,
    private val logger: AppLogger,
) : ViewModel() {

    private val _uiState = MutableStateFlow<SyncSettingsUiState>(SyncSettingsUiState.Idle)
    val uiState: StateFlow<SyncSettingsUiState> = _uiState.asStateFlow()

    private var observeJob: Job? = null

    /** Starts following the sync status. Calling it again while following does nothing. */
    fun loadSyncStatus() {
        if (observeJob != null) return
        observeJob = viewModelScope.launch {
            observeSyncStatus().collect { status ->
                val wasSignedIn = (_uiState.value as? SyncSettingsUiState.Ready)?.signedInAs != null
                if (wasSignedIn != (status.account != null)) {
                    logger.event("sync_account_state", mapOf("signed_in" to (status.account != null).toString()))
                }
                _uiState.update { state ->
                    val current = state as? SyncSettingsUiState.Ready
                    // A sync that worked since, in the background for example, answers the failure of an earlier one.
                    val hasSyncedSince = status.lastSyncedAt != current?.lastSyncedAt
                    SyncSettingsUiState.Ready(
                        signedInAs = status.account?.let { it.email ?: it.id },
                        lastSyncedAt = status.lastSyncedAt,
                        pendingCount = status.pendingCount,
                        isBusy = current?.isBusy ?: false,
                        isSyncing = current?.isSyncing ?: false,
                        isAccountChangePending = current?.isAccountChangePending ?: false,
                        failure = current?.failure?.takeUnless { it.isFromSync && hasSyncedSince },
                    )
                }
            }
        }
    }

    /**
     * Signs in with the account [requestIdToken] picks, which returns null when the user cancels. When this device
     * last synced with another account, nothing is sent until the user confirms with [confirmAccountChange].
     */
    fun signIn(requestIdToken: suspend () -> String?, confirmAccountChange: Boolean = false) {
        viewModelScope.launch {
            logger.event("sync_sign_in_requested")
            try {
                val idToken = requestIdToken()
                if (idToken == null) {
                    logger.event("sync_sign_in_cancelled")
                    reportSignInResult(AnalyticsEvent.SyncSignInResult.Result.Cancelled)
                } else {
                    signInWith(idToken, confirmAccountChange)
                }
            } catch (exception: SyncException.NoAccountAvailable) {
                logger.nonFatal(exception, "sync sign-in")
                reportSignInResult(AnalyticsEvent.SyncSignInResult.Result.Failed)
                updateReady { it.copy(failure = SyncSettingsFailure.NoAccount) }
            } catch (exception: SyncException) {
                logger.nonFatal(exception, "sync sign-in")
                reportSignInResult(AnalyticsEvent.SyncSignInResult.Result.Failed)
                updateReady { it.copy(failure = SyncSettingsFailure.SignIn) }
            }
        }
    }

    private suspend fun signInWith(idToken: String, confirmAccountChange: Boolean) {
        updateReady { it.copy(isBusy = true, failure = null) }
        when (val result = signInToSync(idToken, confirmAccountChange)) {
            SignInResult.SignedIn -> {
                logger.event("sync_sign_in_result", mapOf("result" to "signed_in"))
                reportSignInResult(AnalyticsEvent.SyncSignInResult.Result.SignedIn)
                updateReady { it.copy(isBusy = false, isAccountChangePending = false, isSyncing = true) }
                syncAndReport()
            }

            SignInResult.DifferentAccount -> {
                logger.event("sync_sign_in_result", mapOf("result" to "different_account"))
                reportSignInResult(AnalyticsEvent.SyncSignInResult.Result.DifferentAccount)
                updateReady { it.copy(isBusy = false, isAccountChangePending = true) }
            }

            is SignInResult.Failed -> {
                logger.nonFatal(result.exception, "sync sign-in")
                reportSignInResult(AnalyticsEvent.SyncSignInResult.Result.Failed)
                updateReady { it.copy(isBusy = false, failure = SyncSettingsFailure.SignIn) }
            }
        }
    }

    private fun reportSignInResult(result: AnalyticsEvent.SyncSignInResult.Result) {
        analytics.send(AnalyticsEvent.SyncSignInResult(result))
    }

    fun dismissAccountChange() {
        updateReady { it.copy(isAccountChangePending = false) }
    }

    fun signOut() {
        viewModelScope.launch { signOutOfSync() }
    }

    /** Starts a sync now, unless one is already running. */
    fun syncNow() {
        if ((_uiState.value as? SyncSettingsUiState.Ready)?.isSyncing == true) return
        updateReady { it.copy(isBusy = true, isSyncing = true, failure = null) }
        viewModelScope.launch { syncAndReport() }
    }

    fun deleteSyncedData() {
        viewModelScope.launch {
            updateReady { it.copy(isBusy = true, failure = null) }
            when (val result = deleteSynced()) {
                DeleteSyncedDataResult.Deleted -> {
                    updateReady { it.copy(isBusy = false) }
                }

                is DeleteSyncedDataResult.Failed -> {
                    logger.nonFatal(result.exception, "sync delete")
                    updateReady { it.copy(isBusy = false, failure = SyncSettingsFailure.Delete) }
                }
            }
        }
    }

    private suspend fun syncAndReport() {
        when (val result = runSync()) {
            is SyncResult.Synced -> {
                updateReady { it.copy(isBusy = false, isSyncing = false) }
            }

            is SyncResult.Failed -> {
                logger.nonFatal(result.exception, "sync now")
                updateReady { it.copy(isBusy = false, isSyncing = false, failure = result.exception.toSyncFailure()) }
            }
        }
    }

    private fun updateReady(transform: (SyncSettingsUiState.Ready) -> SyncSettingsUiState.Ready) {
        _uiState.update { state -> if (state is SyncSettingsUiState.Ready) transform(state) else state }
    }
}
