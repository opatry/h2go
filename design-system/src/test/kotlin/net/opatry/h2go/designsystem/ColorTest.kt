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

package net.opatry.h2go.designsystem

import androidx.compose.material3.ColorScheme
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test

private const val MIN_TEXT_CONTRAST = 4.5f
private const val MIN_GRAPHIC_CONTRAST = 3f

class ColorTest {

    @Test
    fun `given light colors, when text is drawn on its background, then contrast should meet WCAG AA`() {
        // Given
        val colors = LightColors

        // When
        val contrasts = colors.textContrasts()

        // Then
        assertThat(contrasts).allSatisfy { _, contrast ->
            assertThat(contrast).isGreaterThanOrEqualTo(MIN_TEXT_CONTRAST)
        }
    }

    @Test
    fun `given dark colors, when text is drawn on its background, then contrast should meet WCAG AA`() {
        // Given
        val colors = DarkColors

        // When
        val contrasts = colors.textContrasts()

        // Then
        assertThat(contrasts).allSatisfy { _, contrast ->
            assertThat(contrast).isGreaterThanOrEqualTo(MIN_TEXT_CONTRAST)
        }
    }

    @Test
    fun `given both themes, when a chart is drawn on its card, then bars should be visible and a reached one most`() {
        assertThat(listOf(LightColors, DarkColors)).allSatisfy { colors ->
            val progress = contrast(colors.progress, colors.surfaceContainer)
            val reached = contrast(colors.targetReached, colors.surfaceContainer)

            assertThat(progress).isGreaterThanOrEqualTo(MIN_GRAPHIC_CONTRAST)
            assertThat(reached).isGreaterThan(progress)
        }
    }

    private fun ColorScheme.textContrasts(): Map<String, Float> = mapOf(
        "primary" to contrast(onPrimary, primary),
        "primaryContainer" to contrast(onPrimaryContainer, primaryContainer),
        "secondary" to contrast(onSecondary, secondary),
        "secondaryContainer" to contrast(onSecondaryContainer, secondaryContainer),
        "tertiary" to contrast(onTertiary, tertiary),
        "tertiaryContainer" to contrast(onTertiaryContainer, tertiaryContainer),
        "error" to contrast(onError, error),
        "errorContainer" to contrast(onErrorContainer, errorContainer),
        "background" to contrast(onBackground, background),
        "surface" to contrast(onSurface, surface),
        "water" to contrast(onSurface, water),
        "surfaceVariant" to contrast(onSurfaceVariant, surfaceVariant),
        "surfaceContainerHighest" to contrast(onSurfaceVariant, surfaceContainerHighest),
        "chartSelection" to contrast(onSurface, chartSelection),
        "inverseSurface" to contrast(inverseOnSurface, inverseSurface),
        "primary text on surface" to contrast(primary, surface),
        "primary text on inverse surface" to contrast(inversePrimary, inverseSurface),
    )

    private fun contrast(a: Color, b: Color): Float {
        val (darkest, lightest) = listOf(a.luminance(), b.luminance()).sorted()
        return (lightest + 0.05f) / (darkest + 0.05f)
    }
}
