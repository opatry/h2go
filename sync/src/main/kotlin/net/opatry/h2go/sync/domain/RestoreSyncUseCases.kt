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

import kotlinx.coroutines.flow.Flow

/** The outcome of connecting this device to an account, from the onboarding step. */
sealed interface ConnectSyncResult {
    /** The account held synced data: it is restored and the recap is due. */
    data object Restored : ConnectSyncResult

    /** The account held nothing yet: sync is on, and this device's data will be sent to it. */
    data object NothingToRestore : ConnectSyncResult

    data class SignInFailed(val exception: SyncException) : ConnectSyncResult

    /** Signed in, but the first sync failed: the account stays connected and its changes are sent later. */
    data class SyncFailed(val exception: SyncException) : ConnectSyncResult
}

/** Signs in, then syncs once. The recap is marked only when the account held data to restore. */
class ConnectSyncUseCase(
    private val signIn: SignInToSyncUseCase,
    private val syncNow: SyncNowUseCase,
    private val localStore: SyncLocalStore,
) {
    suspend operator fun invoke(googleIdToken: String): ConnectSyncResult =
        when (val signedIn = signIn(googleIdToken)) {
            // Onboarding starts on a device with no account bound, so a different one is not expected.
            SignInResult.DifferentAccount -> ConnectSyncResult.SignInFailed(SyncException.Unavailable())
            is SignInResult.Failed -> ConnectSyncResult.SignInFailed(signedIn.exception)
            SignInResult.SignedIn -> when (val synced = syncNow()) {
                is SyncResult.Failed -> ConnectSyncResult.SyncFailed(synced.exception)
                is SyncResult.Synced -> if (synced.hasRemoteData) {
                    localStore.setRestoreRecapPending(true)
                    ConnectSyncResult.Restored
                } else {
                    ConnectSyncResult.NothingToRestore
                }
            }
        }
}

class ObserveRestoreRecapUseCase(
    private val localStore: SyncLocalStore,
) {
    operator fun invoke(): Flow<Boolean> = localStore.observeRestoreRecapPending()
}

class DismissRestoreRecapUseCase(
    private val localStore: SyncLocalStore,
) {
    suspend operator fun invoke() = localStore.setRestoreRecapPending(false)
}
