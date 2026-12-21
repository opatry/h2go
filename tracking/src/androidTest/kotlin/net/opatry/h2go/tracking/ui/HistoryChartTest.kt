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

package net.opatry.h2go.tracking.ui

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.runComposeUiTest
import kotlinx.datetime.LocalDate
import net.opatry.h2go.designsystem.H2GoTheme
import net.opatry.h2go.tracking.presentation.HistoryBar
import net.opatry.h2go.tracking.ui.component.HistoryChart
import org.junit.Test

@OptIn(ExperimentalTestApi::class)
class HistoryChartTest {
    private val bars = listOf(
        HistoryBar(LocalDate(2026, 12, 7), consumedVolume = 1500, target = 2000),
        HistoryBar(LocalDate(2026, 12, 8), consumedVolume = 2000, target = 2000),
        HistoryBar(LocalDate(2026, 12, 9), consumedVolume = null, target = 2000),
    )

    @Test
    fun givenSelectedDay_whenTappingAnother_thenShouldMoveTheSelection() = runComposeUiTest {
        // Given
        var selectedDate by mutableStateOf<LocalDate?>(bars[0].date)
        setContent {
            H2GoTheme {
                Surface {
                    HistoryChart(
                        bars = bars,
                        labelOf = { it.day.toString() },
                        describe = { "day ${it.date.day}" },
                        selectedDate = selectedDate,
                        onSelect = { selectedDate = it },
                        modifier = Modifier.fillMaxSize(),
                    )
                }
            }
        }
        onNodeWithContentDescription("day 7").assertIsSelected()

        // When
        onNodeWithContentDescription("day 8").performClick()

        // Then
        onNodeWithContentDescription("day 7").assertIsNotSelected()
        onNodeWithContentDescription("day 8").assertIsSelected()
        onNodeWithContentDescription("day 9").assertIsNotEnabled()
    }
}
