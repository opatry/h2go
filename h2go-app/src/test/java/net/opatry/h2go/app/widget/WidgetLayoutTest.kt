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

import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import net.opatry.h2go.preference.domain.VolumeUnit
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test

class WidgetLayoutTest {

    private fun progress(fraction: Float, remainingVolume: Int) = WidgetProgress(
        glasses = 1,
        total = 8,
        fraction = fraction,
        remainingVolume = remainingVolume,
        unit = VolumeUnit.Milliliter,
    )

    @Test
    fun `given a 2x1 widget, when laying it out, then should keep only the count and the add button`() {
        // When
        val layout = widgetLayoutFor(DpSize(140.dp, 95.dp))

        // Then
        assertThat(layout.isTall).isFalse()
        assertThat(layout.isNarrow).isTrue()
        assertThat(layout.hasRemove).isFalse()
        assertThat(layout.hasSecondLine).isTrue()
    }

    @Test
    fun `given a 4x1 widget, when laying it out, then should have room for the remove button`() {
        // When
        val layout = widgetLayoutFor(DpSize(296.dp, 95.dp))

        // Then
        assertThat(layout.isTall).isFalse()
        assertThat(layout.isNarrow).isFalse()
        assertThat(layout.hasRemove).isTrue()
    }

    @Test
    fun `given a 3x2 widget on a small phone, when laying it out, then should fit both buttons beside the label`() {
        // When
        val layout = widgetLayoutFor(DpSize(242.dp, 133.dp))

        // Then
        val buttonsWidth = MinTouchTarget + 8.dp + layout.addSize
        val labelWidth = 242.dp - layout.padding * 2 - buttonsWidth
        assertThat(layout.hasRemove).isTrue()
        assertThat(labelWidth).isGreaterThanOrEqualTo(110.dp)
    }

    @Test
    fun `given a row too low for two lines, when laying it out, then should drop the second line`() {
        // When
        val layout = widgetLayoutFor(DpSize(269.dp, 51.dp))

        // Then
        assertThat(layout.hasSecondLine).isFalse()
        assertThat(layout.addSize).isLessThanOrEqualTo(51.dp)
    }

    @Test
    fun `given the narrowest 2x2 widget, when laying it out, then should fit both buttons side by side`() {
        // When
        val layout = widgetLayoutFor(DpSize(130.dp, 206.dp))

        // Then
        val buttonsWidth = MinTouchTarget + 8.dp + layout.addSize
        assertThat(layout.isTall).isTrue()
        assertThat(layout.hasRemove).isTrue()
        assertThat(buttonsWidth).isLessThanOrEqualTo(130.dp - layout.padding * 2)
    }

    @Test
    fun `given narrow rows, when laying them out, then should show the total once and only where it fits`() {
        // When
        val twoLines = widgetLayoutFor(DpSize(157.dp, 95.dp))
        val oneLine = widgetLayoutFor(DpSize(157.dp, 63.dp))
        val smallest = widgetLayoutFor(DpSize(110.dp, 63.dp))

        // Then
        assertThat(twoLines.hasTotalInCount).isFalse()
        assertThat(oneLine.hasTotalInCount).isTrue()
        assertThat(smallest.hasTotalInCount).isFalse()
    }

    @Test
    fun `given wider widgets, when laying them out, then should grow the add button`() {
        // When
        val sizes = listOf(148.dp, 218.dp, 296.dp).map { widgetLayoutFor(DpSize(it, 206.dp)).addSize }

        // Then
        assertThat(sizes).containsExactly(56.dp, 64.dp, 72.dp)
    }

    @Test
    fun `given progress, when placing the water, then should rise from the bottom to the top`() {
        // Given
        val layout = widgetLayoutFor(DpSize(218.dp, 206.dp))

        // When
        val nothing = layout.waterHeight(progress(fraction = 0f, remainingVolume = 2000))
        val little = layout.waterHeight(progress(fraction = 0.125f, remainingVolume = 1750))
        val almost = layout.waterHeight(progress(fraction = 0.875f, remainingVolume = 250))
        val reached = layout.waterHeight(progress(fraction = 1f, remainingVolume = 0))

        // Then
        assertThat(nothing).isEqualTo(0.dp)
        assertThat(little).isGreaterThan(nothing)
        assertThat(almost).isGreaterThan(little).isLessThan(206.dp)
        assertThat(reached).isEqualTo(206.dp)
    }
}
