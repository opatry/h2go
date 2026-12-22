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

import androidx.glance.appwidget.testing.unit.runGlanceAppWidgetUnitTest
import androidx.glance.testing.unit.hasText
import androidx.glance.text.Text
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.datetime.LocalDate
import net.opatry.h2go.preference.domain.VolumeUnit
import net.opatry.h2go.tracking.domain.DayProgress
import net.opatry.h2go.tracking.domain.LoggedGlass
import org.junit.jupiter.api.Test

class LiveProgressTest {

    private fun progressWith(glassCount: Int) = DayProgress(
        date = LocalDate(2026, 12, 22),
        unit = VolumeUnit.Milliliter,
        target = 2000,
        consumedVolume = glassCount * 250,
        glasses = List(glassCount) { LoggedGlass(id = "$it", volume = 250) },
        emptyGlassCount = 8 - glassCount,
        glassVolume = 250,
    )

    @Test
    fun `given a progress read at start, when a glass is logged since, then should show the stored count`() =
        runGlanceAppWidgetUnitTest {
            // Given
            val progressAtStart = progressWith(glassCount = 0)
            val todayProgress = MutableStateFlow<DayProgress?>(progressAtStart)

            // When
            todayProgress.value = progressWith(glassCount = 1)
            provideComposable {
                LiveProgress(todayProgress, initialProgress = progressAtStart) { progress ->
                    Text("glasses: ${progress?.glasses?.size}")
                }
            }

            // Then
            onNode(hasText("glasses: 1")).assertExists()
        }
}
