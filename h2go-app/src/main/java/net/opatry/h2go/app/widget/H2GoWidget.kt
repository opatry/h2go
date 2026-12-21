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
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.ColorFilter
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.LocalContext
import androidx.glance.action.Action
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.LinearProgressIndicator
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
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.size
import androidx.glance.layout.width
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import kotlinx.coroutines.flow.first
import net.opatry.h2go.R
import net.opatry.h2go.app.MainActivity
import net.opatry.h2go.preference.domain.VolumeUnit
import net.opatry.h2go.tracking.domain.DayProgress
import net.opatry.h2go.tracking.domain.ObserveTodayProgressUseCase
import org.koin.core.component.KoinComponent
import org.koin.core.component.inject

private val SmallSize = DpSize(110.dp, 110.dp)
private val LargeSize = DpSize(250.dp, 110.dp)
private const val MIN_FRACTION = 0f
private val ButtonSize = 40.dp
private const val MAX_FRACTION = 1f

/** Today's progress on the home screen. Reads the data itself each time it is drawn. */
class H2GoWidget : GlanceAppWidget(), KoinComponent {
    private val observeTodayProgress: ObserveTodayProgressUseCase by inject()

    override val sizeMode: SizeMode = SizeMode.Responsive(setOf(SmallSize, LargeSize))

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val progress = observeTodayProgress().first()
        val state = progress?.toWidgetState(context)
        provideContent {
            WidgetContent(state)
        }
    }
}

/** What the widget shows: a [label] such as "1250 / 2000 ml" and the [fraction] of the target reached. */
internal data class WidgetProgress(
    val label: String,
    val fraction: Float,
    val canRemove: Boolean,
)

internal fun DayProgress.toWidgetState(context: Context): WidgetProgress {
    val unitLabel = context.getString(if (unit == VolumeUnit.Oz) R.string.widget_unit_oz else R.string.widget_unit_ml)
    val reached = if (target > 0) consumedVolume.toFloat() / target else MIN_FRACTION
    return WidgetProgress(
        label = context.getString(R.string.widget_progress, consumedVolume, target, unitLabel),
        fraction = reached.coerceIn(MIN_FRACTION, MAX_FRACTION),
        canRemove = glasses.isNotEmpty(),
    )
}

@Composable
private fun WidgetButton(
    drawable: Int,
    description: String,
    enabled: Boolean,
    action: Action,
) {
    Image(
        provider = ImageProvider(drawable),
        contentDescription = description,
        colorFilter = ColorFilter.tint(if (enabled) WidgetColors.Text else WidgetColors.Track),
        modifier = GlanceModifier
            .size(ButtonSize)
            .padding(8.dp)
            .then(if (enabled) GlanceModifier.clickable(action) else GlanceModifier),
    )
}

@Composable
private fun WidgetContent(state: WidgetProgress?) {
    Column(
        modifier = GlanceModifier
            .fillMaxSize()
            .background(WidgetColors.Background)
            .padding(12.dp)
            .clickable(actionStartActivity(Intent(LocalContext.current, MainActivity::class.java))),
    ) {
        if (state == null) {
            Text(
                text = LocalContext.current.getString(R.string.widget_setup),
                style = TextStyle(color = WidgetColors.Text, fontWeight = FontWeight.Bold),
            )
        } else {
            Text(
                text = state.label,
                style = TextStyle(color = WidgetColors.Text, fontSize = 16.sp, fontWeight = FontWeight.Bold),
            )
            Spacer(modifier = GlanceModifier.height(8.dp))
            LinearProgressIndicator(
                progress = state.fraction,
                modifier = GlanceModifier.fillMaxWidth(),
                color = WidgetColors.Fill,
                backgroundColor = WidgetColors.Track,
            )
            Spacer(modifier = GlanceModifier.height(8.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                WidgetButton(
                    drawable = R.drawable.lucide_minus,
                    description = LocalContext.current.getString(R.string.widget_remove_glass),
                    enabled = state.canRemove,
                    action = actionRunCallback<RemoveGlassAction>(),
                )
                Spacer(modifier = GlanceModifier.width(16.dp))
                WidgetButton(
                    drawable = R.drawable.lucide_plus,
                    description = LocalContext.current.getString(R.string.widget_add_glass),
                    enabled = true,
                    action = actionRunCallback<AddGlassAction>(),
                )
            }
        }
    }
}

/** Brand colors, light and dark, as in the design system. */
@Suppress("MagicNumber")
private object WidgetColors {
    val Background = ColorProvider(day = Color(0xFFE1F6FF), night = Color(0xFF0D3A72))
    val Text = ColorProvider(day = Color(0xFF0A2A4F), night = Color(0xFFE1F6FF))
    val Fill = ColorProvider(day = Color(0xFF0288D1), night = Color(0xFF40C4FF))
    val Track = ColorProvider(day = Color(0xFFBFE9FF), night = Color(0xFF0A2A4F))
}
