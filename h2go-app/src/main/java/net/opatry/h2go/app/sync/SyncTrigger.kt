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

package net.opatry.h2go.app.sync

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import net.opatry.h2go.sync.domain.SyncAccounts
import net.opatry.h2go.sync.domain.SyncLocalStore
import kotlin.time.Duration.Companion.seconds

/**
 * Queues a sync when changes wait to be pushed, once they settle for a moment, so that a burst of glasses goes out in
 * one sync. Does nothing without a signed-in account.
 */
class SyncTrigger(
    private val localStore: SyncLocalStore,
    private val accounts: SyncAccounts,
    private val scheduler: SyncScheduler,
    private val scope: CoroutineScope,
) {
    fun start() {
        localStore.observePendingCount()
            .filter { it > 0 }
            .debounce(SETTLE_DELAY)
            .onEach { if (accounts.currentAccount() != null) scheduler.requestSync() }
            .launchIn(scope)
    }

    private companion object {
        val SETTLE_DELAY = 2.seconds
    }
}
