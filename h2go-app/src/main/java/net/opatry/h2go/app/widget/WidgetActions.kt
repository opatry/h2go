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

import android.content.Context
import androidx.glance.GlanceId
import androidx.glance.action.ActionParameters
import androidx.glance.appwidget.action.ActionCallback
import kotlinx.coroutines.flow.first
import net.opatry.h2go.diagnostics.AnalyticsEvent
import net.opatry.h2go.diagnostics.AppLogger
import net.opatry.h2go.tracking.domain.AddGlassUseCase
import net.opatry.h2go.tracking.domain.ObserveCurrentDateUseCase
import net.opatry.h2go.tracking.domain.RemoveGlassUseCase
import net.opatry.h2go.tracking.domain.SendDaySummaryUseCase
import net.opatry.h2go.tracking.domain.SendGlassAnalyticsUseCase
import net.opatry.h2go.tracking.domain.SendOncePerDayUseCase
import org.koin.core.component.KoinComponent
import org.koin.core.component.inject
import kotlin.coroutines.cancellation.CancellationException

/**
 * Runs a glass action from the widget and reports it: [event] when it worked, the error caught otherwise.
 * The widget is refreshed by the caller in both cases, so a failed tap does not leave it stale.
 */
internal suspend fun runGlassAction(logger: AppLogger, event: String, where: String, action: suspend () -> Unit) {
    try {
        action()
        logger.event(event)
    } catch (cancellation: CancellationException) {
        throw cancellation
    } catch (@Suppress("detekt:TooGenericExceptionCaught") error: Exception) {
        // Any failure of a tap is reported, so the widget stays up and the error is seen.
        logger.nonFatal(error, where)
    }
}

/** Logs a glass today, from the widget's + button. */
class AddGlassAction : ActionCallback, KoinComponent {
    private val observeCurrentDate: ObserveCurrentDateUseCase by inject()
    private val addGlass: AddGlassUseCase by inject()
    private val sendGlassAnalytics: SendGlassAnalyticsUseCase by inject()
    private val sendDaySummary: SendDaySummaryUseCase by inject()
    private val logger: AppLogger by inject()

    override suspend fun onAction(context: Context, glanceId: GlanceId, parameters: ActionParameters) {
        runGlassAction(logger, event = "glass_added_from_widget", where = "widget.add_glass") {
            addGlass(observeCurrentDate().first())
            sendGlassAnalytics(AnalyticsEvent.GlassLogged.Source.Widget)
            sendDaySummary()
        }
        H2GoWidget().update(context, glanceId)
    }
}

/** Removes the last glass of today, from the widget's - button. */
class RemoveGlassAction : ActionCallback, KoinComponent {
    private val observeCurrentDate: ObserveCurrentDateUseCase by inject()
    private val removeGlass: RemoveGlassUseCase by inject()
    private val sendOncePerDay: SendOncePerDayUseCase by inject()
    private val logger: AppLogger by inject()

    override suspend fun onAction(context: Context, glanceId: GlanceId, parameters: ActionParameters) {
        runGlassAction(logger, event = "glass_removed_from_widget", where = "widget.remove_glass") {
            val removedId = removeGlass(observeCurrentDate().first())
            if (removedId != null) {
                sendOncePerDay(AnalyticsEvent.GlassRemoved(AnalyticsEvent.GlassRemoved.Source.Widget))
            }
        }
        H2GoWidget().update(context, glanceId)
    }
}
