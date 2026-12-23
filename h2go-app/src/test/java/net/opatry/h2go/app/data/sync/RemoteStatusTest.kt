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

package net.opatry.h2go.app.data.sync

import net.opatry.h2go.sync.domain.SyncException
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.Arguments
import org.junit.jupiter.params.provider.MethodSource
import java.io.IOException

class RemoteStatusTest {
    @ParameterizedTest
    @MethodSource("statuses")
    fun `given a status of the remote, when mapping it, then should tell the cause`(
        statusCode: Int,
        expected: Class<out SyncException>,
    ) {
        // Given
        val cause = IOException()

        // When
        val exception = syncExceptionOf(statusCode, cause)

        // Then
        assertThat(exception).isInstanceOf(expected).hasCause(cause)
    }

    companion object {
        @JvmStatic
        fun statuses() = listOf(
            Arguments.of(4, SyncException.Offline::class.java),
            Arguments.of(14, SyncException.Offline::class.java),
            Arguments.of(7, SyncException.AccessLost::class.java),
            Arguments.of(16, SyncException.AccessLost::class.java),
            Arguments.of(8, SyncException.QuotaReached::class.java),
            Arguments.of(13, SyncException.Unavailable::class.java),
        )
    }
}
