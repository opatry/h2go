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

import kotlinx.datetime.LocalDate

/** The remote store, behind an interface: the Firestore adapter lives in the app. */
interface SyncRemote {
    /** Sends [batch]. The remote merges it with what it holds: a change is never overwritten by an older one. */
    suspend fun push(batch: SyncBatch)

    /** Returns what changed on the remote after [cursor]. The cursor only moves forward. */
    suspend fun pull(cursor: Long): PullResult
}

/** The local store, the Room database of the app: it keeps what changed since the last push. */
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

    suspend fun cursor(): Long

    suspend fun saveCursor(cursor: Long)
}

/** A sync that could not complete. The local data is left as it was, and the pending changes are sent next time. */
sealed class SyncException(message: String, cause: Throwable? = null) : Exception(message, cause) {

    /** No account is signed in, so nothing can be synced. */
    class NotSignedIn : SyncException("No account is signed in")

    /** The remote holds data written by a newer app: this version must not read or overwrite it. */
    class FormatTooRecent(val remoteVersion: Int) :
        SyncException("The synced data was written by a newer version of the format: $remoteVersion")

    /** The remote could not be reached, or refused the request: offline, quota reached, permission lost... */
    class Unavailable(cause: Throwable) : SyncException("The remote could not be used", cause)
}
