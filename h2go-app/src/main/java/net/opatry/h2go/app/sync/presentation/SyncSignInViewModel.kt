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
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import net.opatry.h2go.sync.domain.ConnectSyncResult
import net.opatry.h2go.sync.domain.ConnectSyncUseCase
import net.opatry.h2go.sync.domain.SignOutOfSyncUseCase
import net.opatry.h2go.sync.domain.SyncException

/** The onboarding step offering sign-in, with the restore of synced data when the account holds some. */
class SyncSignInViewModel(
    private val connectSync: ConnectSyncUseCase,
    private val signOutOfSync: SignOutOfSyncUseCase,
) : ViewModel() {

    private val _uiState = MutableStateFlow<SyncSignInUiState>(SyncSignInUiState.Idle)
    val uiState: StateFlow<SyncSignInUiState> = _uiState.asStateFlow()

    private val _events = MutableSharedFlow<SyncSignInEvent>(extraBufferCapacity = 1)
    val events: SharedFlow<SyncSignInEvent> = _events.asSharedFlow()

    /** Signs in with the token from [requestIdToken]. Cancelling the account picker just leaves the step as it was. */
    fun signIn(requestIdToken: suspend () -> String?) {
        viewModelScope.launch {
            try {
                val token = requestIdToken()
                if (token == null) {
                    _uiState.value = SyncSignInUiState.Idle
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

    /** Skips sync for now: nothing is signed in, and Preferences follows. */
    fun skip() {
        viewModelScope.launch {
            _events.emit(SyncSignInEvent.NavigateToPreferences)
        }
    }

    /** Gives up on sync after a failure: the device signs out, and Preferences follows. */
    fun continueWithoutSync() {
        viewModelScope.launch {
            signOutOfSync()
            _events.emit(SyncSignInEvent.NavigateToPreferences)
        }
    }

    private suspend fun signInWith(token: String) {
        _uiState.value = SyncSignInUiState.Busy
        when (connectSync(token)) {
            ConnectSyncResult.Restored -> {
                finish(SyncSignInEvent.NavigateToToday)
            }
            ConnectSyncResult.NothingToRestore -> {
                finish(SyncSignInEvent.NavigateToPreferences)
            }
            is ConnectSyncResult.SignInFailed -> {
                _uiState.value = SyncSignInUiState.Failed(SyncSignInFailure.SignIn)
            }
            is ConnectSyncResult.SyncFailed -> {
                _uiState.value = SyncSignInUiState.Failed(SyncSignInFailure.Sync)
            }
        }
    }

    private suspend fun finish(event: SyncSignInEvent) {
        _uiState.value = SyncSignInUiState.Idle
        _events.emit(event)
    }
}

sealed interface SyncSignInUiState {
    data object Idle : SyncSignInUiState

    /** Signing in and syncing: the actions wait. */
    data object Busy : SyncSignInUiState

    data class Failed(val failure: SyncSignInFailure) : SyncSignInUiState
}

enum class SyncSignInFailure {
    SignIn,
    NoAccount,
    Sync,
}

/** One-shot navigation out of the step. */
sealed interface SyncSignInEvent {
    data object NavigateToPreferences : SyncSignInEvent
    data object NavigateToToday : SyncSignInEvent
}
