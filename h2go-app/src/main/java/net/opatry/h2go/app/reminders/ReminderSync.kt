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

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.launch
import net.opatry.h2go.tracking.domain.ObserveReminderStateUseCase
import net.opatry.h2go.tracking.domain.ReminderLog
import net.opatry.h2go.tracking.domain.TimeZoneProvider
import net.opatry.h2go.tracking.domain.nextReminderPlan
import kotlin.time.Clock

/**
 * Plans the reminder again each time the state of today changes: a glass, the goal, the preferences, a reminder or
 * midnight. Runs for as long as the app process lives.
 */
class ReminderSync(
    private val observeReminderState: ObserveReminderStateUseCase,
    private val timeZoneProvider: TimeZoneProvider,
    private val clock: Clock,
    private val scheduler: ReminderScheduler,
    private val reminderLog: ReminderLog,
    private val scope: CoroutineScope,
) {
    fun start() {
        scope.launch {
            observeReminderState().collect { state ->
                when {
                    state == null -> {
                        scheduler.cancel()
                        reminderLog.clear()
                    }
                    // Turned on, or back on: the first reminder comes a frequency from now, not at once.
                    state.lastReminderAt == null -> {
                        reminderLog.record(clock.now())
                    }
                    else -> {
                        val now = clock.now()
                        val plan = nextReminderPlan(now, timeZoneProvider.current(), state)
                        scheduler.schedule(at = plan.at, now = now)
                    }
                }
            }
        }
    }
}
