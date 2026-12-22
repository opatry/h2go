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
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.glance.GlanceId
import androidx.glance.LocalSize
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.provideContent
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import net.opatry.h2go.tracking.domain.DayProgress
import net.opatry.h2go.tracking.domain.ObserveTodayProgressUseCase
import org.koin.core.component.KoinComponent
import org.koin.core.component.inject

/** Today's progress on the home screen, water rising through the whole widget up to the target. */
class H2GoWidget : GlanceAppWidget(), KoinComponent {
    private val observeTodayProgress: ObserveTodayProgressUseCase by inject()

    override val sizeMode: SizeMode = SizeMode.Exact

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val todayProgress = observeTodayProgress()
        val initialProgress = todayProgress.first()
        provideContent {
            LiveProgress(todayProgress, initialProgress) { progress ->
                WidgetContent(progress?.toWidgetProgress(), widgetLayoutFor(LocalSize.current))
            }
        }
    }
}

/**
 * Follows the progress of today for as long as the Glance session lives. `update()` does not run `provideGlance`
 * again while a session is alive, so a value read before `provideContent` would stay on screen, out of date.
 */
@Composable
internal fun LiveProgress(
    todayProgress: Flow<DayProgress?>,
    initialProgress: DayProgress?,
    content: @Composable (DayProgress?) -> Unit,
) {
    val progress by todayProgress.collectAsState(initialProgress)
    content(progress)
}
