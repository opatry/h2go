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

import kotlin.time.Clock

/** The outcome of one sync. Nothing is lost on a failure: the changes stay pending and are sent next time. */
sealed interface SyncResult {
    /** [hasRemoteData] tells whether the account held any day or settings when read. */
    data class Synced(val hasRemoteData: Boolean) : SyncResult

    data class Failed(val exception: SyncException) : SyncResult
}

/**
 * Sends the pending changes, then merges what the remote changed since the last sync.
 *
 * The pending changes are pushed first and marked as pushed only once the remote accepted them. The local state is
 * only written after the pull succeeded, so a failure at any step leaves the local data as it was.
 */
class SyncNowUseCase(
    private val remote: SyncRemote,
    private val localStore: SyncLocalStore,
    private val accounts: SyncAccounts,
    private val clock: Clock,
) {
    suspend operator fun invoke(): SyncResult = try {
        val account = accounts.currentAccount() ?: throw SyncException.NotSignedIn()
        if (localStore.state().accountId != account.id) localStore.switchAccount(account.id)

        val pending = localStore.pendingBatch()
        if (!pending.isEmpty) {
            remote.push(pending)
            localStore.markPushed(pending)
        }

        val pulled = remote.pull(localStore.state().cursor)
        val remoteBatch = pulled.batch
        val current = localStore.currentBatch(
            dates = remoteBatch.days.mapTo(mutableSetOf(), SyncedDay::date),
            withSettings = remoteBatch.settings != null,
        )
        val merged = SyncBatch(
            days = remoteBatch.days.map { remoteDay ->
                SyncMerge.day(local = current.days.find { it.date == remoteDay.date }, remote = remoteDay)
            },
            settings = remoteBatch.settings?.let { SyncMerge.settings(local = current.settings, remote = it) },
        )
        // The remote may return changes already received: writing them again would only wake the observers for nothing.
        val changed = SyncBatch(
            days = merged.days - current.days.toSet(),
            settings = merged.settings.takeIf { it != current.settings },
        )
        if (!changed.isEmpty) localStore.save(changed)
        localStore.saveState(localStore.state().copy(cursor = pulled.cursor, lastSyncedAt = clock.now()))
        SyncResult.Synced(hasRemoteData = !remoteBatch.isEmpty)
    } catch (exception: SyncException) {
        SyncResult.Failed(exception)
    }
}
