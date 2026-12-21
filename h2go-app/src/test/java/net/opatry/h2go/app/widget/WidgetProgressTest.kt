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

import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test

class WidgetProgressTest {

    @Test
    fun `given 5 glasses out of 8, when computing the fill, then should fill five eighths of the glass`() {
        // Given
        val progress = WidgetProgress(glasses = 5, total = 8)

        // When
        val fraction = progress.fraction

        // Then
        assertThat(fraction).isEqualTo(5f / 8f)
    }

    @Test
    fun `given more glasses than the total, when computing the fill, then should not overflow the glass`() {
        // Given
        val progress = WidgetProgress(glasses = 9, total = 8)

        // When
        val fraction = progress.fraction

        // Then
        assertThat(fraction).isEqualTo(1f)
    }

    @Test
    fun `given no glass logged, when removing, then should stay at zero and not be removable`() {
        // Given
        val progress = WidgetProgress(glasses = 0, total = 8)

        // When
        val after = progress.afterRemoving()

        // Then
        assertThat(after.glasses).isEqualTo(0)
        assertThat(progress.canRemove).isFalse()
    }

    @Test
    fun `given 3 glasses, when adding one, then should show 4 glasses straight away`() {
        // Given
        val progress = WidgetProgress(glasses = 3, total = 8)

        // When
        val after = progress.afterAdding()

        // Then
        assertThat(after.glasses).isEqualTo(4)
    }
}
