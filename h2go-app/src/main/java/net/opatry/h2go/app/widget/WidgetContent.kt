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

import android.content.Intent
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.glance.GlanceModifier
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.LocalContext
import androidx.glance.action.clickable
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.appWidgetBackground
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.ContentScale
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.size
import androidx.glance.semantics.contentDescription
import androidx.glance.semantics.semantics
import androidx.glance.text.FontWeight
import androidx.glance.unit.ColorProvider
import net.opatry.h2go.R
import net.opatry.h2go.app.MainActivity
import net.opatry.h2go.onboarding.R as OnboardingR

private const val TOTAL_SIZE_RATIO = 0.5f

// Lines up the baselines of two texts aligned on their bottom, since the larger one has a larger descent.
private const val TOTAL_BASELINE_RATIO = 0.11f
private val SetupWaterHeight = 32.dp

/** The count of the day over the rising water, or a way into the setup when [progress] is null. */
@Composable
internal fun WidgetContent(progress: WidgetProgress?, layout: WidgetLayout) {
    val context = LocalContext.current
    val description = if (progress == null) {
        context.getString(OnboardingR.string.onboarding_preferences_title)
    } else {
        context.getString(
            R.string.widget_progress_description,
            progress.glasses,
            progress.total,
            context.progressLabel(progress, isShort = false),
        )
    }
    Box(
        modifier = GlanceModifier
            .fillMaxSize()
            .appWidgetBackground()
            .background(ColorProvider(R.color.widget_background))
            .clickable(actionStartActivity(Intent(context, MainActivity::class.java)))
            .semantics { contentDescription = description },
    ) {
        Water(if (progress == null) SetupWaterHeight else layout.waterHeight(progress))
        when {
            progress == null -> Setup(layout)
            layout.isTall -> TallProgress(progress, layout)
            else -> ShortProgress(progress, layout)
        }
    }
}

@Composable
private fun Water(height: Dp) {
    Column(modifier = GlanceModifier.fillMaxSize(), verticalAlignment = Alignment.Bottom) {
        Image(
            provider = ImageProvider(R.drawable.widget_wave),
            contentDescription = null,
            contentScale = ContentScale.FillBounds,
            modifier = GlanceModifier.fillMaxWidth().height(WaveHeight),
        )
        Spacer(
            modifier = GlanceModifier.fillMaxWidth().height(height).background(ColorProvider(R.color.widget_water)),
        )
    }
}

@Composable
private fun TallProgress(progress: WidgetProgress, layout: WidgetLayout) {
    val context = LocalContext.current
    Box(modifier = GlanceModifier.fillMaxSize(), contentAlignment = Alignment.TopStart) {
        Column(modifier = GlanceModifier.padding(horizontal = layout.padding, vertical = 8.dp)) {
            Count(progress, layout)
            Label(context.progressLabel(progress, isShort = layout.isNarrow), maxLines = layout.labelMaxLines)
        }
    }
    Box(
        modifier = GlanceModifier.fillMaxSize().padding(layout.padding),
        contentAlignment = if (layout.isNarrow) Alignment.BottomCenter else Alignment.BottomEnd,
    ) {
        ProgressButtons(progress, layout)
    }
}

@Composable
private fun ShortProgress(progress: WidgetProgress, layout: WidgetLayout) {
    val context = LocalContext.current
    Row(
        modifier = GlanceModifier.fillMaxSize().padding(horizontal = layout.padding),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = GlanceModifier.defaultWeight()) {
            Count(progress, layout)
            if (layout.hasSecondLine) {
                Label(
                    text = if (layout.isNarrow) {
                        context.getString(R.string.widget_total, progress.total)
                    } else {
                        context.progressLabel(progress, isShort = true)
                    },
                    maxLines = layout.labelMaxLines,
                )
            }
        }
        ProgressButtons(progress, layout)
    }
}

@Composable
private fun Count(progress: WidgetProgress, layout: WidgetLayout) {
    Row(verticalAlignment = Alignment.Bottom) {
        WidgetText("${progress.glasses}", size = fixedSize(layout.countSize), weight = FontWeight.Bold)
        if (layout.hasTotalInCount) {
            WidgetText(
                text = " / ${progress.total}",
                size = fixedSize(layout.countSize * TOTAL_SIZE_RATIO),
                weight = FontWeight.Medium,
                modifier = GlanceModifier.padding(bottom = layout.countSize * TOTAL_BASELINE_RATIO),
            )
        }
    }
}

@Composable
private fun Setup(layout: WidgetLayout) {
    val title = LocalContext.current.getString(OnboardingR.string.onboarding_preferences_title)
    val titleText = @Composable {
        WidgetText(title, size = fixedSize(layout.titleSize), weight = FontWeight.Bold, maxLines = 3)
    }
    if (layout.isTall) {
        Box(modifier = GlanceModifier.fillMaxSize().padding(16.dp), contentAlignment = Alignment.TopStart) {
            titleText()
        }
        Box(modifier = GlanceModifier.fillMaxSize().padding(16.dp), contentAlignment = Alignment.BottomEnd) {
            SetupArrow(layout)
        }
    } else {
        Row(
            modifier = GlanceModifier.fillMaxSize().padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(modifier = GlanceModifier.defaultWeight()) { titleText() }
            if (!layout.isNarrow) SetupArrow(layout)
        }
    }
}
