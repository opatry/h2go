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
import android.os.Build
import android.util.TypedValue
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceModifier
import androidx.glance.LocalContext
import androidx.glance.layout.size
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import net.opatry.h2go.R

private const val MAX_FONT_SCALE = 1.3f
private val LabelSize = 15.dp

@Composable
internal fun Label(text: String, maxLines: Int) {
    WidgetText(text, size = labelSize(), weight = FontWeight.Medium, maxLines = maxLines)
}

@Composable
internal fun WidgetText(
    text: String,
    size: TextUnit,
    weight: FontWeight,
    modifier: GlanceModifier = GlanceModifier,
    maxLines: Int = 1,
) {
    Text(
        text = text,
        style = TextStyle(color = ColorProvider(R.color.widget_content), fontSize = size, fontWeight = weight),
        maxLines = maxLines,
        modifier = modifier,
    )
}

/** Text sized by the widget, whatever the font scale: the count is already as large as fits. */
@Composable
internal fun fixedSize(size: Dp): TextUnit {
    val metrics = LocalContext.current.resources.displayMetrics
    val pixels = size.value * metrics.density
    // From Android 14, large text grows less than small text, so the font scale alone does not cancel it.
    return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
        TypedValue.deriveDimension(TypedValue.COMPLEX_UNIT_SP, pixels, metrics).sp
    } else {
        (size.value / LocalContext.current.resources.configuration.fontScale).sp
    }
}

// Follows the font scale as far as the widget has room for.
@Composable
private fun labelSize(): TextUnit {
    val fontScale = LocalContext.current.resources.configuration.fontScale
    return fixedSize(LabelSize * fontScale.coerceAtMost(MAX_FONT_SCALE))
}

internal fun Context.progressLabel(progress: WidgetProgress, isShort: Boolean): String = when {
    !progress.isTargetReached -> {
        val volume = displayVolume(progress.remainingVolume, progress.unit, resources.configuration.locales[0])
        val format = when (volume.unit) {
            DisplayUnit.Milliliter -> R.string.widget_volume_ml
            DisplayUnit.Liter -> R.string.widget_volume_l
            DisplayUnit.Ounce -> R.string.widget_volume_oz
        }
        getString(R.string.widget_remaining, getString(format, volume.number))
    }

    isShort -> {
        getString(R.string.widget_goal_reached_short)
    }

    else -> {
        getString(R.string.widget_goal_reached)
    }
}
