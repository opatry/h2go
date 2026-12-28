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

package net.opatry.h2go.app.reminders

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import kotlinx.coroutines.flow.first
import net.opatry.h2go.diagnostics.AnalyticsEvent
import net.opatry.h2go.tracking.domain.ObserveReminderStateUseCase
import net.opatry.h2go.tracking.domain.ReminderLog
import net.opatry.h2go.tracking.domain.ReminderState
import net.opatry.h2go.tracking.domain.SendDaySummaryUseCase
import net.opatry.h2go.tracking.domain.SendOncePerDayUseCase
import net.opatry.h2go.tracking.domain.TimeZoneProvider
import net.opatry.h2go.tracking.domain.nextReminderPlan
import org.koin.core.component.KoinComponent
import org.koin.core.component.inject
import kotlin.time.Clock
import kotlin.time.Instant

/** Runs when a reminder may be due: notifies if so, then plans the next check. */
class ReminderWorker(
    appContext: Context,
    params: WorkerParameters,
) : CoroutineWorker(appContext, params), KoinComponent {
    private val observeReminderState: ObserveReminderStateUseCase by inject()
    private val timeZoneProvider: TimeZoneProvider by inject()
    private val clock: Clock by inject()
    private val reminderLog: ReminderLog by inject()
    private val notifier: ReminderNotifier by inject()
    private val scheduler: ReminderScheduler by inject()
    private val sendOncePerDay: SendOncePerDayUseCase by inject()
    private val sendDaySummary: SendDaySummaryUseCase by inject()

    override suspend fun doWork(): Result {
        sendDaySummary()
        val state = observeReminderState().first()
        val now = clock.now()
        when {
            state == null -> scheduler.cancel()
            // The clock has not started, as after an update: ReminderSync starts it and plans from there.
            state.lastReminderAt == null -> reminderLog.record(now)
            else -> notifyOrPlan(state, now)
        }
        return Result.success()
    }

    private suspend fun notifyOrPlan(state: ReminderState, now: Instant) {
        val zone = timeZoneProvider.current()
        val plan = nextReminderPlan(now, zone, state)
        if (plan.remind && plan.at <= now) {
            notifier.show()
            sendOncePerDay(AnalyticsEvent.ReminderShown)
            // The reminder starts the clock: the next one comes a frequency later, also after a restart.
            reminderLog.record(now)
            val next = nextReminderPlan(now, zone, state.copy(lastReminderAt = now))
            scheduler.schedule(at = next.at, now = now)
        } else {
            scheduler.schedule(at = plan.at, now = now)
        }
    }
}
