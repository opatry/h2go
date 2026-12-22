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
import android.content.Intent
import android.content.res.Configuration
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.LocalContext
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.action.actionRunCallback
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.color.ColorProvider
import androidx.glance.layout.Alignment
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.padding
import androidx.glance.layout.size
import androidx.glance.layout.width
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import net.opatry.h2go.R
import net.opatry.h2go.app.MainActivity
import net.opatry.h2go.tracking.domain.DayProgress
import net.opatry.h2go.tracking.domain.ObserveTodayProgressUseCase
import org.koin.core.component.KoinComponent
import org.koin.core.component.inject

private val SmallSize = DpSize(180.dp, 110.dp)
private val LargeSize = DpSize(250.dp, 110.dp)
private val GlassSize = 72.dp
private val ButtonSize = 48.dp // touch target, the icon itself stays 24 dp

/** Today's progress on the home screen, a glass filling up with the glasses logged. */
class H2GoWidget : GlanceAppWidget(), KoinComponent {
    private val observeTodayProgress: ObserveTodayProgressUseCase by inject()

    override val sizeMode: SizeMode = SizeMode.Responsive(setOf(SmallSize, LargeSize))

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val todayProgress = observeTodayProgress()
        val initialProgress = todayProgress.first()
        provideContent {
            LiveProgress(todayProgress, initialProgress) { progress ->
                WidgetContent(progress)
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

/** Glasses and total of the day, from the stored progress of the day. */
internal fun DayProgress.toWidgetProgress(): WidgetProgress =
    WidgetProgress(glasses = glasses.size, total = glasses.size + emptyGlassCount)

@Composable
private fun WidgetContent(progress: DayProgress?) {
    val context = LocalContext.current
    Row(
        modifier = GlanceModifier
            .fillMaxSize()
            .background(WidgetColors.Background)
            .padding(12.dp)
            .clickable(actionStartActivity(Intent(context, MainActivity::class.java))),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (progress == null) {
            Text(
                text = context.getString(R.string.widget_setup),
                style = TextStyle(color = WidgetColors.Text, fontWeight = FontWeight.Bold),
            )
        } else {
            GlassAndCount(progress.toWidgetProgress())
        }
    }
}

@Composable
private fun GlassAndCount(shown: WidgetProgress) {
    val context = LocalContext.current
    Row(verticalAlignment = Alignment.CenterVertically) {
        val isNight = context.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK ==
            Configuration.UI_MODE_NIGHT_YES
        Image(
            provider = ImageProvider(waterGlassBitmap(shown.fraction, isNight)),
            contentDescription = context.getString(R.string.widget_glass_description, shown.glasses, shown.total),
            modifier = GlanceModifier.size(GlassSize),
        )
        Spacer(modifier = GlanceModifier.width(12.dp))
        Column(modifier = GlanceModifier.defaultWeight()) {
            Text(
                text = context.getString(R.string.widget_glasses_count, shown.glasses, shown.total),
                style = TextStyle(color = WidgetColors.Text, fontSize = 26.sp, fontWeight = FontWeight.Bold),
            )
            Text(
                text = context.getString(R.string.widget_glasses_today),
                style = TextStyle(color = WidgetColors.Text, fontSize = 13.sp),
            )
            Spacer(modifier = GlanceModifier.size(8.dp))
            Row {
                WidgetButton(
                    drawable = R.drawable.lucide_circle_minus,
                    description = context.getString(R.string.widget_remove_glass),
                    enabled = shown.canRemove,
                    action = actionRunCallback<RemoveGlassAction>(),
                )
                Spacer(modifier = GlanceModifier.width(8.dp))
                WidgetButton(
                    drawable = R.drawable.lucide_circle_plus,
                    description = context.getString(R.string.widget_add_glass),
                    enabled = true,
                    action = actionRunCallback<AddGlassAction>(),
                )
            }
        }
    }
}

@Composable
private fun WidgetButton(
    drawable: Int,
    description: String,
    enabled: Boolean,
    action: androidx.glance.action.Action,
) {
    Image(
        provider = ImageProvider(drawable),
        contentDescription = description,
        colorFilter = androidx.glance.ColorFilter.tint(if (enabled) WidgetColors.Text else WidgetColors.Track),
        modifier = GlanceModifier
            .size(ButtonSize)
            .padding(12.dp)
            .then(if (enabled) GlanceModifier.clickable(action) else GlanceModifier),
    )
}

/** Brand colors, light and dark, as in the design system. */
@Suppress("MagicNumber")
private object WidgetColors {
    val Background = ColorProvider(day = Color(0xFFE1F6FF), night = Color(0xFF0D3A72))
    val Text = ColorProvider(day = Color(0xFF0A2A4F), night = Color(0xFFE1F6FF))
    val Track = ColorProvider(day = Color(0xFFBFE9FF), night = Color(0xFF0A2A4F))
}
