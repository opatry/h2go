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

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import net.opatry.h2go.sync.fake.FakeSyncAccounts
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import kotlin.time.Duration.Companion.seconds

class SyncTriggerTest {

    private val pendingCount = MutableStateFlow(0)
    private val accounts = FakeSyncAccounts()
    private val requester = RecordingSyncRequester()

    @Test
    fun `given changes pending and an account signed in, when they settle, then a sync is requested`() = runTest {
        // Given
        accounts.signedIn()
        val trigger = SyncTrigger(pendingCount, accounts, requester = requester, scope = backgroundScope)
        trigger.start()

        // When
        pendingCount.value = 1
        advanceTimeBy(SETTLE_TIME)
        runCurrent()

        // Then
        assertThat(requester.requests).isEqualTo(1)
    }

    @Test
    fun `given changes pending and no account, when they settle, then no sync is requested`() = runTest {
        // Given
        val trigger = SyncTrigger(pendingCount, accounts, requester = requester, scope = backgroundScope)
        trigger.start()

        // When
        pendingCount.value = 1
        advanceTimeBy(SETTLE_TIME)
        runCurrent()

        // Then
        assertThat(requester.requests).isZero()
    }

    @Test
    fun `given nothing pending, when time passes, then no sync is requested`() = runTest {
        // Given
        accounts.signedIn()
        val trigger = SyncTrigger(pendingCount, accounts, requester = requester, scope = backgroundScope)
        trigger.start()

        // When
        advanceTimeBy(SETTLE_TIME)
        runCurrent()

        // Then
        assertThat(requester.requests).isZero()
    }

    @Test
    fun `given a burst of changes, when they settle, then a single sync is requested`() = runTest {
        // Given
        accounts.signedIn()
        val trigger = SyncTrigger(pendingCount, accounts, requester = requester, scope = backgroundScope)
        trigger.start()

        // When
        pendingCount.value = 1
        advanceTimeBy(SETTLE_TIME / 2)
        pendingCount.value = 2
        advanceTimeBy(SETTLE_TIME / 2)
        runCurrent()

        // Then: still settling, the burst is not over yet
        assertThat(requester.requests).isZero()

        advanceTimeBy(SETTLE_TIME)
        runCurrent()
        assertThat(requester.requests).isEqualTo(1)
    }

    private companion object {
        val SETTLE_TIME = 2.seconds
    }
}
