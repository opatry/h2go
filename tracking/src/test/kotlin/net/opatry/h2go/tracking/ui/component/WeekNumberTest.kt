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

package net.opatry.h2go.tracking.ui.component

import kotlinx.datetime.LocalDate
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import java.util.Locale

class WeekNumberTest {
    @Test
    fun `given weeks starting on Monday, when numbering around a new year, then should follow the ISO calendar`() {
        assertThat(weekNumber(LocalDate(2026, 12, 21), Locale.FRANCE)).isEqualTo(52)
        assertThat(weekNumber(LocalDate(2026, 12, 28), Locale.FRANCE)).isEqualTo(53)
        assertThat(weekNumber(LocalDate(2027, 1, 4), Locale.FRANCE)).isEqualTo(1)
    }

    @Test
    fun `given weeks starting on Sunday, when numbering around a new year, then should follow the US calendar`() {
        assertThat(weekNumber(LocalDate(2026, 12, 20), Locale.US)).isEqualTo(52)
        assertThat(weekNumber(LocalDate(2026, 12, 27), Locale.US)).isEqualTo(1)
    }
}
