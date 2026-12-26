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

package net.opatry.h2go.app.update.domain

// The levels of the publish workflow, see _ci/playstore.sh
private const val FEATURE_PRIORITY = 1
private const val BUGFIX_PRIORITY = 3
private const val HOTFIX_PRIORITY = 5

/** Decides what to do about the update the store reports: nothing, offer it, or restart into it. */
class CheckAppUpdateUseCase(
    private val updates: AppUpdates,
    private val session: AppUpdateSession,
) {
    suspend operator fun invoke(): AppUpdateStep {
        val report = updates.check()
        return when (report.status) {
            AppUpdateStatus.None -> AppUpdateStep.None
            AppUpdateStatus.Downloaded -> AppUpdateStep.Restart
            AppUpdateStatus.Available -> offer(report)
            // Accepted, then left before the end: the store expects the app to go back to an immediate flow
            AppUpdateStatus.InProgress -> goBackToImmediateFlow(report)
        }
    }

    private fun offer(report: AppUpdateReport): AppUpdateStep {
        val kind = preferredKinds(report.priority).firstOrNull { it in report.allowedKinds }
        return if (kind == null || session.isOffered(report.versionCode)) {
            AppUpdateStep.None
        } else {
            AppUpdateStep.Offer(kind, report.versionCode)
        }
    }

    private fun goBackToImmediateFlow(report: AppUpdateReport): AppUpdateStep = when (session.startedKind) {
        null, AppUpdateKind.Flexible -> AppUpdateStep.None
        AppUpdateKind.Immediate -> AppUpdateStep.Offer(AppUpdateKind.Immediate, report.versionCode)
    }

    private fun preferredKinds(priority: Int): List<AppUpdateKind> = when (priority) {
        // A hotfix the store does not let block the app is still offered
        HOTFIX_PRIORITY -> listOf(AppUpdateKind.Immediate, AppUpdateKind.Flexible)
        FEATURE_PRIORITY, BUGFIX_PRIORITY -> listOf(AppUpdateKind.Flexible)
        else -> emptyList()
    }
}
