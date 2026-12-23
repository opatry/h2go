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

import kotlinx.coroutines.test.runTest
import net.opatry.h2go.sync.fake.FakeSyncAccounts
import net.opatry.h2go.sync.fake.FakeSyncLocalStore
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.CsvSource
import kotlin.time.Clock
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant

class IsSyncDueUseCaseTest {
    private val now = Instant.fromEpochMilliseconds(1_700_000_000_000)
    private val store = FakeSyncLocalStore()
    private val accounts = FakeSyncAccounts()
    private val isSyncDue = IsSyncDueUseCase(
        localStore = store,
        accounts = accounts,
        clock = object : Clock {
            override fun now() = now
        },
    )

    @ParameterizedTest
    @CsvSource("0, false", "14, false", "15, true", "600, true", "-5, false", "-60, true")
    fun `given a last sync, when asking, then a sync is due from 15 minutes on`(minutesAgo: Int, expected: Boolean) =
        runTest {
            // Given
            accounts.signedIn()
            store.saveState(SyncState(accountId = "user", lastSyncedAt = now - minutesAgo.minutes))

            // When
            val isDue = isSyncDue()

            // Then
            assertThat(isDue).isEqualTo(expected)
        }

    @Test
    fun `given an account never synced, when asking, then a sync is due`() = runTest {
        // Given
        accounts.signedIn()

        // When
        val isDue = isSyncDue()

        // Then
        assertThat(isDue).isTrue()
    }

    @Test
    fun `given no account, when asking, then no sync is due`() = runTest {
        // When
        val isDue = isSyncDue()

        // Then
        assertThat(isDue).isFalse()
    }
}
