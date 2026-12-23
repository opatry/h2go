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

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.ListenableWorker
import androidx.work.WorkerParameters
import net.opatry.h2go.sync.domain.SyncException
import net.opatry.h2go.sync.domain.SyncNowUseCase
import net.opatry.h2go.sync.domain.SyncResult
import org.koin.core.component.KoinComponent
import org.koin.core.component.inject

/** Runs a sync. A failure a retry can fix is retried later; the others end the work, and the changes stay pending. */
class SyncWorker(
    appContext: Context,
    params: WorkerParameters,
) : CoroutineWorker(appContext, params), KoinComponent {
    private val syncNow: SyncNowUseCase by inject()

    override suspend fun doWork(): ListenableWorker.Result = when (val result = syncNow()) {
        is SyncResult.Synced -> ListenableWorker.Result.success()
        is SyncResult.Failed -> when (result.exception) {
            // Nothing to send without an account, a lost access needs a new sign-in, and a newer format an app update: a
            // retry changes nothing. Picking an account happens in the app, never in the worker.
            is SyncException.NotSignedIn,
            is SyncException.NoAccountAvailable,
            is SyncException.AccessLost,
            is SyncException.FormatTooRecent,
            -> ListenableWorker.Result.success()

            is SyncException.Offline,
            is SyncException.QuotaReached,
            is SyncException.Unavailable,
            -> ListenableWorker.Result.retry()
        }
    }
}
