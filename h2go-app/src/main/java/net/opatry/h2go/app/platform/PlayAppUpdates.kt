/*
 * Copyright (c) 2026 Olivier Patry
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

package net.opatry.h2go.app.platform

import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.IntentSenderRequest
import com.google.android.play.core.appupdate.AppUpdateInfo
import com.google.android.play.core.appupdate.AppUpdateManager
import com.google.android.play.core.appupdate.AppUpdateOptions
import com.google.android.play.core.install.InstallStateUpdatedListener
import com.google.android.play.core.install.model.AppUpdateType
import com.google.android.play.core.install.model.InstallStatus
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import net.opatry.h2go.app.update.data.PlayUpdateInfo
import net.opatry.h2go.app.update.data.PlayUpdateMapper
import net.opatry.h2go.app.update.domain.AppUpdateKind
import net.opatry.h2go.app.update.domain.AppUpdateReport
import net.opatry.h2go.app.update.domain.AppUpdates
import net.opatry.h2go.diagnostics.AppLogger

/** The updates of this install from Google Play. The only user of the Play update API. */
class PlayAppUpdates(
    private val manager: AppUpdateManager,
    private val mapper: PlayUpdateMapper,
    private val logger: AppLogger,
) : AppUpdates {
    private var latest: AppUpdateInfo? = null

    override val downloads: Flow<Unit> = callbackFlow {
        val listener = InstallStateUpdatedListener { state ->
            if (state.installStatus() == InstallStatus.DOWNLOADED) trySend(Unit)
        }
        manager.registerListener(listener)
        awaitClose { manager.unregisterListener(listener) }
    }

    override suspend fun check(): AppUpdateReport {
        val info = manager.appUpdateInfo.await()
        latest = info
        return mapper.toReport(
            PlayUpdateInfo(
                availability = info.updateAvailability(),
                installStatus = info.installStatus(),
                priority = info.updatePriority(),
                versionCode = info.availableVersionCode(),
                isFlexibleAllowed = info.isUpdateTypeAllowed(AppUpdateType.FLEXIBLE),
                isImmediateAllowed = info.isUpdateTypeAllowed(AppUpdateType.IMMEDIATE),
            )
        )
    }

    /** Starts the Play flow of the update found by the last [check]. A refused start is logged. */
    fun start(kind: AppUpdateKind, launcher: ActivityResultLauncher<IntentSenderRequest>) {
        val info = checkNotNull(latest) { "An update starts only after a check" }
        val type = when (kind) {
            AppUpdateKind.Flexible -> AppUpdateType.FLEXIBLE
            AppUpdateKind.Immediate -> AppUpdateType.IMMEDIATE
        }
        if (!manager.startUpdateFlowForResult(info, launcher, AppUpdateOptions.defaultOptions(type))) {
            logger.event("app_update_refused", mapOf("kind" to kind.name))
        }
    }

    /** Restarts the app into the downloaded update. A refused restart is logged. */
    fun restart() {
        manager.completeUpdate().addOnFailureListener { logger.nonFatal(it, "app_update.restart") }
    }
}
