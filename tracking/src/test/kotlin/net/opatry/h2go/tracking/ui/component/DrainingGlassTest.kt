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

package net.opatry.h2go.tracking.ui.component

import net.opatry.h2go.tracking.presentation.GlassItem
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test

class DrainingGlassTest {
    private val a = GlassItem("a", volume = 250)
    private val b = GlassItem("b", volume = 250)
    private val c = GlassItem("c", volume = 250)
    private val d = GlassItem("d", volume = 250)

    @Test
    fun `given removed glasses, when they drain, then should keep the place they had`() {
        // Given
        val stored = listOf(b, d)

        // When
        val shown = stored.withDraining(listOf(DrainingGlass(c, index = 2), DrainingGlass(a, index = 0)))

        // Then
        assertThat(shown).containsExactly(a, b, c, d)
    }

    @Test
    fun `given a glass still stored, when it drains, then should show it once`() {
        // When
        val shown = listOf(a, b).withDraining(listOf(DrainingGlass(a, index = 0)))

        // Then
        assertThat(shown).containsExactly(a, b)
    }

    @Test
    fun `given two draining glasses, when the first is empty, then the other should follow the shorter grid`() {
        // Given
        val draining = listOf(DrainingGlass(a, index = 0), DrainingGlass(c, index = 2))

        // When
        val remaining = draining.afterDrained("a")

        // Then
        assertThat(listOf(b, d).withDraining(remaining)).containsExactly(b, c, d)
    }

    @Test
    fun `given a glass removed after a draining one, when it is empty first, then the other should not move`() {
        // Given
        val draining = listOf(DrainingGlass(a, index = 0), DrainingGlass(c, index = 2))

        // When
        val remaining = draining.afterDrained("c")

        // Then
        assertThat(remaining).containsExactly(DrainingGlass(a, index = 0))
    }

    @Test
    fun `given an unknown glass, when it is drained, then should change nothing`() {
        // Given
        val draining = listOf(DrainingGlass(a, index = 0))

        // When / Then
        assertThat(draining.afterDrained("z")).isEqualTo(draining)
    }
}
