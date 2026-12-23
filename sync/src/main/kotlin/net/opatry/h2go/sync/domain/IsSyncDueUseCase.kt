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
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant

/**
 * Tells whether the app should sync when the user comes back to it: an account is signed in, and the last sync is old
 * enough for other devices to have changed something.
 */
class IsSyncDueUseCase(
    private val localStore: SyncLocalStore,
    private val accounts: SyncAccounts,
    private val clock: Clock,
) {
    suspend operator fun invoke(): Boolean {
        val lastSyncedAt = localStore.state().lastSyncedAt
        return accounts.currentAccount() != null && (lastSyncedAt == null || isOld(lastSyncedAt))
    }

    // The absolute value: a last sync in the future means that the clock was moved back, and must not block sync.
    private fun isOld(lastSyncedAt: Instant) = (clock.now() - lastSyncedAt).absoluteValue >= MIN_INTERVAL

    private companion object {
        val MIN_INTERVAL = 15.minutes
    }
}
