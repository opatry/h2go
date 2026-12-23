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

import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import net.opatry.h2go.sync.fake.FakeSyncLocalStore
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test

class RestoreRecapUseCasesTest {

    private val store = FakeSyncLocalStore()

    @Test
    fun `given a restore was done, when dismissing the recap, then it is no longer due`() = runTest {
        // Given
        store.setRestoreRecapPending(true)

        // When
        DismissRestoreRecapUseCase(store)()

        // Then
        assertThat(ObserveRestoreRecapUseCase(store)().first()).isFalse()
    }

    @Test
    fun `given a restore was done, when observing the recap, then it is due`() = runTest {
        // Given
        store.setRestoreRecapPending(true)

        // When
        val isDue = ObserveRestoreRecapUseCase(store)().first()

        // Then
        assertThat(isDue).isTrue()
    }
}
