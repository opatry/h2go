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

import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.coerceIn
import androidx.compose.ui.unit.dp

private val TallHeight = 190.dp
private val NarrowWidth = 190.dp
private val WideWidth = 270.dp
private val MinHeightForSecondLine = 72.dp
private val MinHeightForWrappedLabel = 120.dp
private val MinWidthForRemoveInRow = 236.dp
private val MinWidthForRoomyRow = 250.dp
private val MinWidthForFullPadding = 144.dp

/** Smallest size that stays easy to tap. */
internal val MinTouchTarget = 48.dp
internal val WaveHeight = 12.dp

private const val LOWEST_LEVEL = 0.06f

/** What fits in a widget of a given size, and how large. */
internal data class WidgetLayout(
    val height: Dp,
    /** Buttons go below the count when true, beside it otherwise. */
    val isTall: Boolean,
    val isNarrow: Boolean,
    val hasSecondLine: Boolean,
    /** The total follows the count, unless it is on the second line or has no room. */
    val hasTotalInCount: Boolean,
    val hasRemove: Boolean,
    val padding: Dp,
    val countSize: Dp,
    val titleSize: Dp,
    val addSize: Dp,
) {
    val labelMaxLines: Int get() = if (height >= MinHeightForWrappedLabel) 2 else 1
}

internal fun widgetLayoutFor(size: DpSize): WidgetLayout =
    if (size.height >= TallHeight) tallLayout(size) else shortLayout(size)

private fun tallLayout(size: DpSize): WidgetLayout {
    val isNarrow = size.width < NarrowWidth
    val isWide = size.width >= WideWidth
    val hasFullPadding = size.width >= MinWidthForFullPadding
    return WidgetLayout(
        height = size.height,
        isTall = true,
        isNarrow = isNarrow,
        hasSecondLine = true,
        hasTotalInCount = true,
        hasRemove = true,
        padding = if (hasFullPadding) 16.dp else 12.dp,
        countSize = if (isNarrow) 48.dp else 64.dp,
        titleSize = if (isNarrow) 20.dp else 24.dp,
        addSize = when {
            isWide -> 72.dp
            !isNarrow -> 64.dp
            hasFullPadding -> 56.dp
            else -> MinTouchTarget
        },
    )
}

private fun shortLayout(size: DpSize): WidgetLayout {
    val isNarrow = size.width < NarrowWidth
    val hasSecondLine = size.height >= MinHeightForSecondLine
    val hasRemove = size.width >= MinWidthForRemoveInRow
    val hasOneRoomyLine = !hasSecondLine && size.width >= MinWidthForFullPadding
    // Two buttons beside the longest label only fit a small phone when everything is a bit tighter.
    val isTight = hasRemove && size.width < MinWidthForRoomyRow
    val maxAddSize = if (isTight || !hasSecondLine) MinTouchTarget else 56.dp
    return WidgetLayout(
        height = size.height,
        isTall = false,
        isNarrow = isNarrow,
        hasSecondLine = hasSecondLine,
        hasTotalInCount = !isNarrow || hasOneRoomyLine,
        hasRemove = hasRemove,
        padding = if (isTight) 12.dp else 16.dp,
        countSize = if (hasSecondLine) 36.dp else 28.dp,
        titleSize = if (isNarrow || !hasSecondLine) 15.dp else 20.dp,
        addSize = size.height.coerceIn(40.dp, maxAddSize),
    )
}

/** Height of the water, full once the target is reached. A first glass always shows. */
internal fun WidgetLayout.waterHeight(progress: WidgetProgress): Dp = when {
    progress.isTargetReached -> height
    progress.fraction == 0f -> 0.dp
    else -> (height - WaveHeight) * (LOWEST_LEVEL + (1 - LOWEST_LEVEL) * progress.fraction)
}
