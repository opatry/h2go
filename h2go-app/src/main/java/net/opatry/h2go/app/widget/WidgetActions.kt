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
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.glance.GlanceId
import androidx.glance.action.ActionParameters
import androidx.glance.appwidget.action.ActionCallback
import androidx.glance.appwidget.state.updateAppWidgetState
import kotlinx.coroutines.flow.first
import net.opatry.h2go.tracking.domain.AddGlassUseCase
import net.opatry.h2go.tracking.domain.ObserveTodayProgressUseCase
import net.opatry.h2go.tracking.domain.RemoveGlassUseCase
import org.koin.core.component.KoinComponent
import org.koin.core.component.inject

/** Glass count to show while a tap is being saved, so the widget answers at once. */
internal val PendingGlasses = intPreferencesKey("pending_glasses")

/** Logs a glass today, from the widget's + button. */
class AddGlassAction : ActionCallback, KoinComponent {
    private val observeTodayProgress: ObserveTodayProgressUseCase by inject()
    private val addGlass: AddGlassUseCase by inject()

    override suspend fun onAction(context: Context, glanceId: GlanceId, parameters: ActionParameters) {
        val progress = observeTodayProgress().first() ?: return
        val predicted = progress.toWidgetProgress().afterAdding().glasses
        showPending(context, glanceId, predicted)
        try {
            addGlass(progress.date)
        } finally {
            clearPending(context, glanceId)
        }
    }
}

/** Removes the last glass of today, from the widget's - button. */
class RemoveGlassAction : ActionCallback, KoinComponent {
    private val observeTodayProgress: ObserveTodayProgressUseCase by inject()
    private val removeGlass: RemoveGlassUseCase by inject()

    override suspend fun onAction(context: Context, glanceId: GlanceId, parameters: ActionParameters) {
        val progress = observeTodayProgress().first() ?: return
        val current = progress.toWidgetProgress()
        if (!current.canRemove) return
        showPending(context, glanceId, current.afterRemoving().glasses)
        try {
            removeGlass(progress.date)
        } finally {
            clearPending(context, glanceId)
        }
    }
}

private suspend fun showPending(context: Context, glanceId: GlanceId, glasses: Int) {
    updateAppWidgetState(context, glanceId) { it[PendingGlasses] = glasses }
    H2GoWidget().update(context, glanceId)
}

private suspend fun clearPending(context: Context, glanceId: GlanceId) {
    updateAppWidgetState(context, glanceId) { it.remove(PendingGlasses) }
    H2GoWidget().update(context, glanceId)
}
