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

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationManagerCompat
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import net.opatry.h2go.diagnostics.AnalyticsEvent
import net.opatry.h2go.diagnostics.AppLogger
import net.opatry.h2go.tracking.domain.AddGlassUseCase
import net.opatry.h2go.tracking.domain.ObserveCurrentDateUseCase
import net.opatry.h2go.tracking.domain.SendDaySummaryUseCase
import net.opatry.h2go.tracking.domain.SendOncePerDayUseCase
import org.koin.core.component.KoinComponent
import org.koin.core.component.inject

/**
 * Logs a glass from the "Add a glass" action of the reminder, with the same use case as the app.
 * The notification goes away, and the reminder is planned again from the new glass by [ReminderSync].
 */
class AddGlassFromReminderReceiver : BroadcastReceiver(), KoinComponent {
    private val addGlass: AddGlassUseCase by inject()
    private val observeCurrentDate: ObserveCurrentDateUseCase by inject()
    private val sendOncePerDay: SendOncePerDayUseCase by inject()
    private val sendDaySummary: SendDaySummaryUseCase by inject()
    private val logger: AppLogger by inject()

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != ACTION) return
        val pending = goAsync()
        scope.launch {
            try {
                addGlass(observeCurrentDate().first())
                logger.event("glass_added_from_reminder")
                sendOncePerDay(AnalyticsEvent.GlassLogged(AnalyticsEvent.GlassLogged.Source.Reminder))
                sendDaySummary()
                NotificationManagerCompat.from(context).cancel(NOTIFICATION_ID)
            } finally {
                pending.finish()
            }
        }
    }

    companion object {
        const val ACTION = "net.opatry.h2go.app.reminders.ADD_GLASS"
        const val NOTIFICATION_ID = 1
        private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    }
}
