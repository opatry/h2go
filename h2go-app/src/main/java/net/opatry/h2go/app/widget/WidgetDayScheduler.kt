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

package net.opatry.h2go.app.widget

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import net.opatry.h2go.tracking.domain.TimeZoneProvider
import net.opatry.h2go.tracking.domain.nextDayStart
import kotlin.time.Clock

/**
 * Platform wrapper around AlarmManager: refreshes the widget when the day changes, even if the app is not running.
 * The alarm is inexact and does not wake the device, so a sleeping phone refreshes when it wakes up.
 */
class WidgetDayScheduler(
    private val context: Context,
    private val clock: Clock,
    private val timeZoneProvider: TimeZoneProvider,
) {
    private val alarmManager = context.getSystemService(AlarmManager::class.java)

    fun scheduleNextDay() {
        val nextDay = nextDayStart(clock.now(), timeZoneProvider.current())
        alarmManager.set(AlarmManager.RTC, nextDay.toEpochMilliseconds(), refreshIntent())
    }

    fun cancel() {
        alarmManager.cancel(refreshIntent())
    }

    private fun refreshIntent(): PendingIntent = PendingIntent.getBroadcast(
        context,
        0,
        Intent(context, H2GoWidgetReceiver::class.java).setAction(H2GoWidgetReceiver.ACTION_DAY_CHANGED),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )
}
