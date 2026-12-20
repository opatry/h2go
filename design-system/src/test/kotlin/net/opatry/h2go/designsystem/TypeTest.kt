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

import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test

class TypeTest {

    @Test
    fun `given app typography, when a screen title is styled, then it should use the title font`() {
        // Given
        val typography = H2GoTypography

        // When
        val styles = with(typography) {
            listOf(
                displayLarge,
                displayMedium,
                displaySmall,
                headlineLarge,
                headlineMedium,
                headlineSmall,
                titleLarge,
            )
        }

        // Then
        assertThat(styles).allSatisfy { assertThat(it.fontFamily).isEqualTo(TitleFontFamily) }
    }

    @Test
    fun `given app typography, when content is styled, then it should use the content font`() {
        // Given
        val typography = H2GoTypography

        // When
        val styles = with(typography) {
            listOf(
                titleMedium,
                titleSmall,
                bodyLarge,
                bodyMedium,
                bodySmall,
                labelLarge,
                labelMedium,
                labelSmall,
            )
        }

        // Then
        assertThat(styles).allSatisfy { assertThat(it.fontFamily).isEqualTo(ContentFontFamily) }
    }
}
