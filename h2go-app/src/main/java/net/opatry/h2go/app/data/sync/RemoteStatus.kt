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

// Status codes of gRPC, which Firestore reports: https://grpc.io/docs/guides/status-codes/
private const val DEADLINE_EXCEEDED = 4
private const val PERMISSION_DENIED = 7
private const val RESOURCE_EXHAUSTED = 8
private const val UNAVAILABLE = 14
private const val UNAUTHENTICATED = 16

/** Tells why the remote failed, from the gRPC [statusCode] of its answer. */
internal fun syncExceptionOf(statusCode: Int, cause: Throwable): SyncException = when (statusCode) {
    DEADLINE_EXCEEDED, UNAVAILABLE -> SyncException.Offline(cause)
    PERMISSION_DENIED, UNAUTHENTICATED -> SyncException.AccessLost(cause)
    RESOURCE_EXHAUSTED -> SyncException.QuotaReached(cause)
    else -> SyncException.Unavailable(cause)
}
