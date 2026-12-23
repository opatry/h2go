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
import kotlinx.datetime.LocalDate
import kotlin.time.Instant

/** The remote store, behind an interface: the Firestore adapter lives in the app. Its data belongs to one account. */
interface SyncRemote {
    /** Sends [batch]. The remote merges it with what it holds: a change is never overwritten by an older one. */
    suspend fun push(batch: SyncBatch)

    /**
     * Returns what changed on the remote after [cursor], and possibly some changes from shortly before, already received
     * or not. The cursor only moves forward.
     */
    suspend fun pull(cursor: Long): PullResult

    /** Deletes every day and the settings of the signed-in account on the remote. */
    suspend fun deleteAll()
}

/** What sync keeps on this device besides the days and settings. */
data class SyncState(
    /** The account the cursor belongs to, or null when no account was synced yet. */
    val accountId: String? = null,
    /** The server cursor of the last pull, 0 before the first one. */
    val cursor: Long = 0,
    val lastSyncedAt: Instant? = null,
)

/** The local store, the Room database of the app: it keeps what changed since the last push. */
@Suppress(
    "TooManyFunctions",
    "ComplexInterface"
) // the store is the whole local side of sync: one method per port operation
interface SyncLocalStore {
    /** The days and settings changed on this device and not pushed yet. */
    suspend fun pendingBatch(): SyncBatch

    /** The local state of [dates], and of the settings when [withSettings] is true. */
    suspend fun currentBatch(dates: Set<LocalDate>, withSettings: Boolean): SyncBatch

    /**
     * Marks [batch] as pushed. A change made after the batch was read keeps its pending mark, since its times differ.
     */
    suspend fun markPushed(batch: SyncBatch)

    /** Writes the merged state received from the remote. Nothing written here is pending. */
    suspend fun save(batch: SyncBatch)

    suspend fun state(): SyncState

    suspend fun saveState(state: SyncState)

    /**
     * Syncs from now on with [accountId], or with none (null) once its data is deleted. The cursor is reset and every
     * local row becomes pending, so that all of this device's data is sent to the account.
     */
    suspend fun switchAccount(accountId: String?)

    fun observeLastSyncedAt(): Flow<Instant?>

    /** How many records, glasses and settings wait to be pushed: a sync is due when it is above zero. */
    fun observePendingCount(): Flow<Int>

    /** Whether the last sign-in restored synced data, so that Today shows a one-time recap of it. */
    suspend fun setRestoreRecapPending(pending: Boolean)

    fun observeRestoreRecapPending(): Flow<Boolean>
}

/** The sign-in of the user, with Google. The Firebase adapter lives in the app. */
interface SyncAccounts {
    fun observeAccount(): Flow<SyncAccount?>

    fun currentAccount(): SyncAccount?

    /** Signs in with a Google ID token. Throws [SyncException.Unavailable] when the account cannot be used. */
    suspend fun signIn(googleIdToken: String)

    suspend fun signOut()

    /** Deletes the account. Throws [SyncException.Unavailable] when it cannot be done, such as a sign-in too old. */
    suspend fun deleteAccount()
}

/** A sync that could not complete. The local data is left as it was, and the pending changes are sent next time. */
sealed class SyncException(message: String, cause: Throwable? = null) : Exception(message, cause) {

    /** No account is signed in, so nothing can be synced. */
    class NotSignedIn : SyncException("No account is signed in")

    /** The remote holds data written by a newer app: this version must not read or overwrite it. */
    class FormatTooRecent(val remoteVersion: Int) :
        SyncException("The synced data was written by a newer version of the format: $remoteVersion")

    /** The device has no account to sign in with. */
    class NoAccountAvailable(cause: Throwable? = null) : SyncException("No account is available on this device", cause)

    /** The device cannot reach the remote. */
    class Offline(cause: Throwable? = null) : SyncException("The remote cannot be reached", cause)

    /** The remote no longer accepts the account: only a new sign-in can help. */
    class AccessLost(cause: Throwable? = null) : SyncException("The account has no access to the remote", cause)

    /** The remote takes no more requests for now. */
    class QuotaReached(cause: Throwable? = null) : SyncException("The quota of the remote is reached", cause)

    /** The remote failed for any other reason. */
    class Unavailable(cause: Throwable? = null) : SyncException("The remote could not be used", cause)
}
