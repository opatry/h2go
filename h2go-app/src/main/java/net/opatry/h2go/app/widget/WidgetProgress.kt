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

import net.opatry.h2go.preference.domain.VolumeUnit
import net.opatry.h2go.tracking.domain.DayProgress
import java.text.NumberFormat
import java.util.Locale

private const val MILLILITERS_PER_LITER = 1000

/** Glasses logged today out of the [total] that reach the target, and the volume left to get there. */
internal data class WidgetProgress(
    val glasses: Int,
    val total: Int,
    val fraction: Float,
    val remainingVolume: Int,
    val unit: VolumeUnit,
) {
    val canRemove: Boolean get() = glasses > 0
    val isTargetReached: Boolean get() = remainingVolume == 0
}

internal fun DayProgress.toWidgetProgress(): WidgetProgress = WidgetProgress(
    glasses = glasses.size,
    total = glasses.size + emptyGlassCount,
    fraction = if (target > 0) (consumedVolume.toFloat() / target).coerceIn(0f, 1f) else 0f,
    remainingVolume = (target - consumedVolume).coerceAtLeast(0),
    unit = unit,
)

internal enum class DisplayUnit { Milliliter, Liter, Ounce }

/** A volume ready to show, in liters from one liter up. */
internal data class DisplayVolume(
    val number: String,
    val unit: DisplayUnit,
)

internal fun displayVolume(volume: Int, unit: VolumeUnit, locale: Locale): DisplayVolume {
    val format = NumberFormat.getNumberInstance(locale).apply { maximumFractionDigits = 2 }
    return when (unit) {
        VolumeUnit.Oz -> DisplayVolume(format.format(volume), DisplayUnit.Ounce)

        VolumeUnit.Milliliter -> if (volume < MILLILITERS_PER_LITER) {
            DisplayVolume(format.format(volume), DisplayUnit.Milliliter)
        } else {
            DisplayVolume(format.format(volume.toDouble() / MILLILITERS_PER_LITER), DisplayUnit.Liter)
        }
    }
}
