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

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path

private const val GLASS_PIXELS = 192
private const val TOP = 0.12f
private const val BOTTOM = 0.92f
private const val TOP_LEFT = 0.12f
private const val TOP_RIGHT = 0.88f
private const val BOTTOM_LEFT = 0.24f
private const val BOTTOM_RIGHT = 0.76f
private const val OUTLINE_WIDTH = 0.04f

// Brand colors, as in WidgetColors.
private val GlassDay = 0xFFBFE9FF.toInt()
private val GlassNight = 0xFF0A2A4F.toInt()
private val WaterDay = 0xFF0288D1.toInt()
private val WaterNight = 0xFF40C4FF.toInt()
private val OutlineDay = 0xFF0A2A4F.toInt()
private val OutlineNight = 0xFFE1F6FF.toInt()

/**
 * A glass filled to [fraction] of its height, drawn as a bitmap because a widget cannot draw a shape itself.
 * The water level rises from the bottom as the day goes on.
 */
internal fun waterGlassBitmap(fraction: Float, isNight: Boolean): Bitmap {
    val bitmap = Bitmap.createBitmap(GLASS_PIXELS, GLASS_PIXELS, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)
    val size = GLASS_PIXELS.toFloat()
    val glass = glassOutline(size)
    canvas.drawPath(glass, fillPaint(if (isNight) GlassNight else GlassDay))

    val level = (BOTTOM - (BOTTOM - TOP) * fraction.coerceIn(0f, 1f)) * size
    canvas.save()
    canvas.clipPath(glass)
    canvas.drawRect(0f, level, size, size, fillPaint(if (isNight) WaterNight else WaterDay))
    canvas.restore()

    canvas.drawPath(glass, strokePaint(if (isNight) OutlineNight else OutlineDay, size * OUTLINE_WIDTH))
    return bitmap
}

private fun glassOutline(size: Float) = Path().apply {
    moveTo(TOP_LEFT * size, TOP * size)
    lineTo(TOP_RIGHT * size, TOP * size)
    lineTo(BOTTOM_RIGHT * size, BOTTOM * size)
    lineTo(BOTTOM_LEFT * size, BOTTOM * size)
    close()
}

private fun fillPaint(color: Int) = Paint(Paint.ANTI_ALIAS_FLAG).apply {
    style = Paint.Style.FILL
    this.color = color
}

private fun strokePaint(color: Int, width: Float) = Paint(Paint.ANTI_ALIAS_FLAG).apply {
    style = Paint.Style.STROKE
    strokeWidth = width
    strokeJoin = Paint.Join.ROUND
    this.color = color
}
