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

package net.opatry.h2go.app.update.data

import com.google.android.play.core.install.model.InstallStatus
import com.google.android.play.core.install.model.UpdateAvailability
import net.opatry.h2go.app.update.domain.AppUpdateKind
import net.opatry.h2go.app.update.domain.AppUpdateReport
import net.opatry.h2go.app.update.domain.AppUpdateStatus

/** The values Play reports about the update of an install, out of its own type. */
data class PlayUpdateInfo(
    val availability: Int,
    val installStatus: Int,
    val priority: Int,
    val versionCode: Int,
    val isFlexibleAllowed: Boolean,
    val isImmediateAllowed: Boolean,
)

class PlayUpdateMapper {
    fun toReport(info: PlayUpdateInfo) = AppUpdateReport(
        status = when {
            info.installStatus == InstallStatus.DOWNLOADED -> AppUpdateStatus.Downloaded
            info.availability == UpdateAvailability.UPDATE_AVAILABLE -> AppUpdateStatus.Available
            info.availability == UpdateAvailability.DEVELOPER_TRIGGERED_UPDATE_IN_PROGRESS -> AppUpdateStatus.InProgress
            else -> AppUpdateStatus.None
        },
        priority = info.priority,
        versionCode = info.versionCode,
        allowedKinds = buildSet {
            if (info.isFlexibleAllowed) add(AppUpdateKind.Flexible)
            if (info.isImmediateAllowed) add(AppUpdateKind.Immediate)
        },
    )
}
