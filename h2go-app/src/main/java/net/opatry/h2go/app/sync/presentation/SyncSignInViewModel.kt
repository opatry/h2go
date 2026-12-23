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
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import net.opatry.h2go.sync.domain.ConnectSyncResult
import net.opatry.h2go.sync.domain.ConnectSyncUseCase
import net.opatry.h2go.sync.domain.ObserveSyncStatusUseCase
import net.opatry.h2go.sync.domain.SignOutOfSyncUseCase
import net.opatry.h2go.sync.domain.SyncException

/** The optional sign-in of the onboarding, a sheet opened from Welcome or from the preferences step. */
class SyncSignInViewModel(
    private val connectSync: ConnectSyncUseCase,
    private val signOutOfSync: SignOutOfSyncUseCase,
    private val observeSyncStatus: ObserveSyncStatusUseCase,
) : ViewModel() {

    private val _uiState = MutableStateFlow<SyncSignInUiState>(SyncSignInUiState.Loading)
    val uiState: StateFlow<SyncSignInUiState> = _uiState.asStateFlow()

    private val _events = MutableSharedFlow<SyncSignInEvent>(extraBufferCapacity = 1)
    val events: SharedFlow<SyncSignInEvent> = _events.asSharedFlow()

    private var signInJob: Job? = null

    /** Tells whether an account is connected already, from an earlier step. */
    fun loadSignIn() {
        viewModelScope.launch {
            val isSignedIn = observeSyncStatus().first().account != null
            _uiState.update { state ->
                when {
                    state != SyncSignInUiState.Loading -> state
                    isSignedIn -> SyncSignInUiState.BackupOn
                    else -> SyncSignInUiState.SignedOut
                }
            }
        }
    }

    /** Signs in with the token from [requestIdToken]. Cancelling the account picker just leaves the sheet as it was. */
    fun signIn(requestIdToken: suspend () -> String?) {
        if (signInJob?.isActive == true) return
        signInJob = viewModelScope.launch {
            try {
                val token = requestIdToken()
                if (token == null) {
                    _uiState.value = SyncSignInUiState.SignedOut
                } else {
                    signInWith(token)
                }
            } catch (@Suppress("SwallowedException") exception: SyncException.NoAccountAvailable) {
                _uiState.value = SyncSignInUiState.Failed(SyncSignInFailure.NoAccount)
            } catch (@Suppress("SwallowedException") exception: SyncException) {
                _uiState.value = SyncSignInUiState.Failed(SyncSignInFailure.SignIn)
            }
        }
    }

    /**
     * Ends the sheet. Once connected, the onboarding moves on. Otherwise the sign-in is given up, even halfway: the
     * device is left signed out, so nothing syncs that the user has not seen succeed.
     */
    fun close() {
        viewModelScope.launch {
            when (_uiState.value) {
                SyncSignInUiState.Restored -> {
                    _events.emit(SyncSignInEvent.DataRestored)
                }
                SyncSignInUiState.BackupOn -> {
                    _events.emit(SyncSignInEvent.BackupTurnedOn)
                }
                SyncSignInUiState.Loading,
                SyncSignInUiState.SignedOut,
                SyncSignInUiState.Busy,
                is SyncSignInUiState.Failed,
                -> {
                    signInJob?.cancelAndJoin()
                    signOutOfSync()
                    _uiState.value = SyncSignInUiState.SignedOut
                }
            }
        }
    }

    private suspend fun signInWith(token: String) {
        _uiState.value = SyncSignInUiState.Busy
        _uiState.value = when (val result = connectSync(token)) {
            ConnectSyncResult.Restored -> SyncSignInUiState.Restored
            ConnectSyncResult.NothingToRestore -> SyncSignInUiState.BackupOn
            is ConnectSyncResult.SignInFailed -> SyncSignInUiState.Failed(SyncSignInFailure.SignIn)
            is ConnectSyncResult.SyncFailed -> SyncSignInUiState.Failed(
                if (result.exception is SyncException.QuotaReached) {
                    SyncSignInFailure.QuotaReached
                } else {
                    SyncSignInFailure.Sync
                },
            )
        }
    }
}

sealed interface SyncSignInUiState {
    /** Whether an account is connected is not known yet. */
    data object Loading : SyncSignInUiState

    data object SignedOut : SyncSignInUiState

    /** Signing in and syncing. */
    data object Busy : SyncSignInUiState

    data class Failed(val failure: SyncSignInFailure) : SyncSignInUiState

    /** Signed in, and the data of the account is on this device: the sheet has nothing more to ask. */
    data object Restored : SyncSignInUiState

    /** Signed in to an account with no data yet. */
    data object BackupOn : SyncSignInUiState
}

enum class SyncSignInFailure {
    SignIn,
    NoAccount,
    QuotaReached,
    Sync,
}

/** What the sheet ended with, once closed. Giving up is no event: the step behind the sheet just stays. */
sealed interface SyncSignInEvent {
    data object DataRestored : SyncSignInEvent
    data object BackupTurnedOn : SyncSignInEvent
}
