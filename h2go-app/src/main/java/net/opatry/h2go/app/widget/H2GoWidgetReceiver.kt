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

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import org.koin.core.component.KoinComponent
import org.koin.core.component.inject

/** Entry point of the home screen widget, declared in the manifest. */
class H2GoWidgetReceiver : GlanceAppWidgetReceiver(), KoinComponent {
    private val dayScheduler: WidgetDayScheduler by inject()

    override val glanceAppWidget: GlanceAppWidget = H2GoWidget()

    override fun onReceive(context: Context, intent: Intent) {
        when (intent.action) {
            ACTION_DAY_CHANGED, Intent.ACTION_TIME_CHANGED, Intent.ACTION_TIMEZONE_CHANGED -> {
                val manager = AppWidgetManager.getInstance(context)
                val ids = manager.getAppWidgetIds(ComponentName(context, H2GoWidgetReceiver::class.java))
                if (ids.isNotEmpty()) onUpdate(context, manager, ids)
            }

            else -> {
                super.onReceive(context, intent)
            }
        }
    }

    // Also called when a widget is added, after a reboot and after an app update, which all lose or lack the alarm.
    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        super.onUpdate(context, appWidgetManager, appWidgetIds)
        dayScheduler.scheduleNextDay()
    }

    override fun onDisabled(context: Context) {
        super.onDisabled(context)
        dayScheduler.cancel()
    }

    companion object {
        const val ACTION_DAY_CHANGED = "net.opatry.h2go.app.widget.DAY_CHANGED"
    }
}
