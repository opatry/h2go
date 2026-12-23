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
import kotlinx.coroutines.flow.combine
import kotlin.time.Instant

/** The outcome of a sign-in to sync. */
sealed interface SignInResult {
    data object SignedIn : SignInResult

    /**
     * The device last synced with another account. Nothing is merged yet: the user is signed out again and must
     * confirm the change, since this device's data would then be sent to the new account.
     */
    data object DifferentAccount : SignInResult

    data class Failed(val exception: SyncException) : SignInResult
}

/** Signs in to sync. Sync is on while an account is signed in. */
class SignInToSyncUseCase(
    private val accounts: SyncAccounts,
    private val localStore: SyncLocalStore,
) {
    suspend operator fun invoke(googleIdToken: String, confirmAccountChange: Boolean = false): SignInResult = try {
        val previous = localStore.state().accountId
        accounts.signIn(googleIdToken)
        val current = accounts.currentAccount() ?: throw SyncException.Unavailable()
        if (previous != null && previous != current.id && !confirmAccountChange) {
            accounts.signOut()
            SignInResult.DifferentAccount
        } else {
            SignInResult.SignedIn
        }
    } catch (exception: SyncException) {
        SignInResult.Failed(exception)
    }
}

/** Turns sync off. The data stays on the device and in the account. */
class SignOutOfSyncUseCase(
    private val accounts: SyncAccounts,
) {
    suspend operator fun invoke() = accounts.signOut()
}

sealed interface DeleteSyncedDataResult {
    data object Deleted : DeleteSyncedDataResult

    /** The remote data is gone but the account is not: the user must sign in again to finish the deletion. */
    data class Failed(val exception: SyncException) : DeleteSyncedDataResult
}

/**
 * Deletes the data of the account on the remote, then the account. The data on this device is kept, and sync is
 * off afterwards. Another device then finds no account, so it never sends its data again by itself.
 */
class DeleteSyncedDataUseCase(
    private val remote: SyncRemote,
    private val accounts: SyncAccounts,
    private val localStore: SyncLocalStore,
) {
    suspend operator fun invoke(): DeleteSyncedDataResult = try {
        if (accounts.currentAccount() == null) throw SyncException.NotSignedIn()
        remote.deleteAll()
        accounts.deleteAccount()
        localStore.switchAccount(null)
        DeleteSyncedDataResult.Deleted
    } catch (exception: SyncException) {
        DeleteSyncedDataResult.Failed(exception)
    }
}

data class SyncStatus(
    val account: SyncAccount?,
    val lastSyncedAt: Instant?,
    /** Records, glasses or settings waiting to be pushed. */
    val pendingCount: Int = 0,
)

class ObserveSyncStatusUseCase(
    private val accounts: SyncAccounts,
    private val localStore: SyncLocalStore,
) {
    operator fun invoke(): Flow<SyncStatus> =
        combine(accounts.observeAccount(), localStore.observeLastSyncedAt(), localStore.observePendingCount()) {
                account, lastSyncedAt, pendingCount ->
            SyncStatus(account, lastSyncedAt, pendingCount)
        }
}
