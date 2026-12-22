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

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.glance.ColorFilter
import androidx.glance.GlanceModifier
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.LocalContext
import androidx.glance.action.Action
import androidx.glance.action.clickable
import androidx.glance.appwidget.action.actionRunCallback
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.size
import androidx.glance.layout.width
import androidx.glance.semantics.contentDescription
import androidx.glance.unit.ColorProvider
import net.opatry.h2go.R

@Composable
internal fun ProgressButtons(progress: WidgetProgress, layout: WidgetLayout) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        if (layout.hasRemove) {
            WidgetButton(
                icon = R.drawable.lucide_minus,
                description = R.string.widget_remove_glass,
                style = if (progress.canRemove) ButtonStyle.Remove else ButtonStyle.RemoveDisabled,
                size = MinTouchTarget,
                action = if (progress.canRemove) actionRunCallback<RemoveGlassAction>() else null,
            )
            Spacer(modifier = GlanceModifier.width(8.dp))
        }
        WidgetButton(
            icon = R.drawable.lucide_plus,
            description = R.string.widget_add_glass,
            style = ButtonStyle.Main,
            size = layout.addSize,
            action = actionRunCallback<AddGlassAction>(),
        )
    }
}

/** Shows that the widget opens something. The whole widget is the button, so this has no action of its own. */
@Composable
internal fun SetupArrow(layout: WidgetLayout) {
    WidgetButton(
        icon = R.drawable.lucide_chevron_right,
        description = null,
        style = ButtonStyle.Main,
        size = layout.addSize,
        action = null,
    )
}

private enum class ButtonStyle(
    @DrawableRes val shape: Int,
    @DrawableRes val ripple: Int,
    val content: Int,
) {
    Main(R.drawable.widget_button_main, R.drawable.widget_ripple_main, R.color.widget_on_button),
    Remove(R.drawable.widget_button_remove, R.drawable.widget_ripple_remove, R.color.widget_content),
    RemoveDisabled(
        R.drawable.widget_button_remove,
        R.drawable.widget_ripple_remove,
        R.color.widget_content_disabled,
    ),
}

@Composable
private fun WidgetButton(
    @DrawableRes icon: Int,
    @StringRes description: Int?,
    style: ButtonStyle,
    size: Dp,
    action: Action?,
) {
    val context = LocalContext.current
    Box(
        modifier = GlanceModifier
            .size(size)
            .background(ImageProvider(style.shape))
            .then(
                if (action == null) {
                    GlanceModifier
                } else {
                    GlanceModifier.clickable(onClick = action, rippleOverride = style.ripple)
                },
            ),
        contentAlignment = Alignment.Center,
    ) {
        Image(
            provider = ImageProvider(icon),
            contentDescription = description?.let(context::getString),
            colorFilter = ColorFilter.tint(ColorProvider(style.content)),
            modifier = GlanceModifier.size(28.dp),
        )
    }
}
