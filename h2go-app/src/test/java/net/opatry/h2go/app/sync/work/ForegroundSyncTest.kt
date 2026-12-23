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

package net.opatry.h2go.app.sync.work

import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import net.opatry.h2go.sync.domain.IsSyncDueUseCase
import net.opatry.h2go.sync.domain.SyncState
import net.opatry.h2go.sync.fake.FakeSyncAccounts
import net.opatry.h2go.sync.fake.FakeSyncLocalStore
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import kotlin.time.Clock
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant

class ForegroundSyncTest {
    private val app = object : LifecycleOwner {
        override val lifecycle = LifecycleRegistry.createUnsafe(this)
    }
    private var now = Instant.fromEpochMilliseconds(1_700_000_000_000)
    private val clock = object : Clock {
        override fun now() = this@ForegroundSyncTest.now
    }
    private val store = FakeSyncLocalStore()
    private val accounts = FakeSyncAccounts().signedIn()
    private val requester = RecordingSyncRequester()

    private suspend fun TestScope.startSyncedNow() {
        store.saveState(SyncState(accountId = "user", lastSyncedAt = now))
        ForegroundSync(IsSyncDueUseCase(store, accounts, clock), requester, backgroundScope).start(app.lifecycle)
        app.lifecycle.currentState = Lifecycle.State.RESUMED
        runCurrent()
    }

    @Test
    fun `given an old sync, when the app comes back to the foreground, then a sync is requested`() = runTest {
        // Given
        startSyncedNow()
        app.lifecycle.currentState = Lifecycle.State.CREATED
        now += 1.hours

        // When
        app.lifecycle.currentState = Lifecycle.State.RESUMED
        runCurrent()

        // Then
        assertThat(requester.immediateRequests).isEqualTo(1)
    }

    @Test
    fun `given a recent sync, when the app comes back to the foreground, then no sync is requested`() = runTest {
        // Given
        startSyncedNow()
        app.lifecycle.currentState = Lifecycle.State.CREATED
        now += 5.minutes

        // When
        app.lifecycle.currentState = Lifecycle.State.RESUMED
        runCurrent()

        // Then
        assertThat(requester.immediateRequests).isZero()
    }

    @Test
    fun `given the app stays in the foreground, when time passes, then no sync is requested`() = runTest {
        // Given
        startSyncedNow()

        // When
        now += 1.hours
        runCurrent()

        // Then
        assertThat(requester.immediateRequests).isZero()
    }
}
