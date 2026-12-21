/*
 * Copyright (c) 2026 Olivier Patry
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

// a palette is made of literal colors, the property name already says what each one is
@file:Suppress("MagicNumber")

package net.opatry.h2go.designsystem

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance

/** Colors of the launcher icon, from which both color schemes are derived. */
object BrandColor {
    val Navy = Color(0xFF0A2A4F)
    val DeepBlue = Color(0xFF0D47A1)
    val Ocean = Color(0xFF0288D1)
    val Aqua = Color(0xFF40C4FF)
    val Ice = Color(0xFFE1F6FF)
}

private val LightWater = Color(0xFFBFE9FF)
private val DarkWater = Color(0xFF0D3A72)

/** Water behind the content of a screen. Text and outlines of the surface stay readable on it. */
val ColorScheme.water: Color
    get() = if (surface.luminance() > 0.5f) LightWater else DarkWater

/** Water drunk towards a target that is not reached yet: the blue of the glasses, the same in both themes. */
val ColorScheme.progress: Color
    get() = BrandColor.Ocean

/** A reached target: the brand blue that stands out most on the surface. */
val ColorScheme.targetReached: Color
    get() = if (surface.luminance() > 0.5f) BrandColor.DeepBlue else BrandColor.Aqua

/** Shape behind the selected element of a chart drawn on a `surfaceContainer`. */
val ColorScheme.chartSelection: Color
    get() = if (surface.luminance() > 0.5f) surfaceDim else surfaceBright

internal val LightColors = lightColorScheme(
    primary = BrandColor.DeepBlue,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFBFE9FF),
    onPrimaryContainer = BrandColor.Navy,
    inversePrimary = BrandColor.Aqua,
    secondary = Color(0xFF0277BD),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFD2EFFD),
    onSecondaryContainer = BrandColor.Navy,
    tertiary = Color(0xFF00696F),
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFF9CF0F7),
    onTertiaryContainer = Color(0xFF002022),
    error = Color(0xFFBA1A1A),
    onError = Color.White,
    errorContainer = Color(0xFFFFDAD6),
    onErrorContainer = Color(0xFF410002),
    background = Color(0xFFF8FCFF),
    onBackground = BrandColor.Navy,
    surface = Color(0xFFF8FCFF),
    onSurface = BrandColor.Navy,
    surfaceVariant = Color(0xFFDCE8F0),
    onSurfaceVariant = Color(0xFF40525F),
    surfaceTint = BrandColor.DeepBlue,
    inverseSurface = Color(0xFF1B2D3D),
    inverseOnSurface = Color(0xFFECF4FA),
    outline = Color(0xFF6F8290),
    outlineVariant = Color(0xFFBFCDD7),
    scrim = Color.Black,
    surfaceBright = Color(0xFFF8FCFF),
    surfaceDim = Color(0xFFD3E1EA),
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = Color(0xFFF0F8FD),
    surfaceContainer = Color(0xFFE9F4FB),
    surfaceContainerHigh = Color(0xFFE1EFF8),
    surfaceContainerHighest = Color(0xFFD9EAF4),
)

internal val DarkColors = darkColorScheme(
    primary = BrandColor.Aqua,
    onPrimary = Color(0xFF00324A),
    primaryContainer = BrandColor.DeepBlue,
    onPrimaryContainer = BrandColor.Ice,
    inversePrimary = BrandColor.DeepBlue,
    secondary = Color(0xFF8CCBF0),
    onSecondary = Color(0xFF00344D),
    secondaryContainer = Color(0xFF14507A),
    onSecondaryContainer = Color(0xFFD2EFFD),
    tertiary = Color(0xFF7FD5DD),
    onTertiary = Color(0xFF00363A),
    tertiaryContainer = Color(0xFF004F54),
    onTertiaryContainer = Color(0xFF9CF0F7),
    error = Color(0xFFFFB4AB),
    onError = Color(0xFF690005),
    errorContainer = Color(0xFF93000A),
    onErrorContainer = Color(0xFFFFDAD6),
    background = Color(0xFF071A2B),
    onBackground = BrandColor.Ice,
    surface = Color(0xFF071A2B),
    onSurface = BrandColor.Ice,
    surfaceVariant = Color(0xFF2B4052),
    onSurfaceVariant = Color(0xFFB7C9D6),
    surfaceTint = BrandColor.Aqua,
    inverseSurface = BrandColor.Ice,
    inverseOnSurface = Color(0xFF1B2D3D),
    outline = Color(0xFF8296A4),
    outlineVariant = Color(0xFF3A5062),
    scrim = Color.Black,
    surfaceBright = Color(0xFF2B455E),
    surfaceDim = Color(0xFF071A2B),
    surfaceContainerLowest = Color(0xFF041320),
    surfaceContainerLow = Color(0xFF0B2135),
    surfaceContainer = Color(0xFF0F273D),
    surfaceContainerHigh = Color(0xFF173149),
    surfaceContainerHighest = Color(0xFF203B54),
)
