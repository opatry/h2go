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

package net.opatry.h2go.tracking.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.runComposeUiTest
import androidx.compose.ui.test.swipeRight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.height
import kotlinx.datetime.LocalDate
import net.opatry.h2go.designsystem.H2GoTheme
import net.opatry.h2go.tracking.presentation.HistoryBar
import net.opatry.h2go.tracking.presentation.HistoryRangeOption
import net.opatry.h2go.tracking.presentation.HistoryUiState
import net.opatry.h2go.tracking.presentation.previewHistoryState
import net.opatry.h2go.tracking.ui.component.HistoryFormatters
import org.assertj.core.api.Assertions.assertThat
import org.junit.Test
import java.util.Locale

@OptIn(ExperimentalTestApi::class)
class HistoryScreenTest {
    private val week = previewHistoryState(HistoryRangeOption.Week)
    private val previousWeek = week.copy(
        periodStart = LocalDate(2026, 12, 7),
        periodEnd = LocalDate(2026, 12, 13),
        bars = List(7) { HistoryBar(LocalDate(2026, 12, 7 + it), consumedVolume = 1500, target = 2000) },
    )
    private var previousCount = 0

    private fun ComposeUiTest.setScreen(uiState: () -> HistoryUiState, modifier: Modifier = Modifier) = setContent {
        H2GoTheme {
            Box(modifier) {
                HistoryScreen(
                    uiState = uiState(),
                    onSelectRange = {},
                    onShowPrevious = { previousCount++ },
                    onShowNext = {},
                    onSelectBar = {},
                    onDrillDown = {},
                    onOpenDay = {},
                    onBack = {},
                )
            }
        }
    }

    // The description is spelled by the device locale, so the test asks the same formatter for it.
    private val formatters = HistoryFormatters(Locale.getDefault())

    private fun ComposeUiTest.barOf(day: Int): SemanticsNodeInteraction {
        val label = formatters.fullDay(LocalDate(2026, 12, day))
        return onNode(hasContentDescription(label, substring = true) and hasClickAction())
    }

    @Test
    fun givenLandscapePhone_whenShown_thenTheChartShouldKeepAReadableHeight() = runComposeUiTest {
        // When
        setScreen({ week }, Modifier.requiredSize(width = 640.dp, height = 360.dp))

        // Then
        assertThat(barOf(14).getUnclippedBoundsInRoot().height).isGreaterThan(150.dp)
    }

    @Test
    fun givenAPeriodWithoutData_whenShown_thenItShouldShowItsEmptyStateAndNoBar() = runComposeUiTest {
        // Given
        val empty = week.copy(bars = week.bars.map { it.copy(consumedVolume = null) })

        // When
        setScreen({ empty })

        // Then
        onNodeWithText("Nothing logged in this period").assertIsDisplayed()
        onAllNodes(hasClickAction() and hasContentDescription("December", substring = true)).assertCountEquals(0)
    }

    @Test
    fun givenAWeek_whenThePreviousOneIsShown_thenBothShouldSlideToTheRightSideBySide() = runComposeUiTest {
        // Given
        var uiState by mutableStateOf(week)
        setScreen({ uiState })
        waitForIdle()
        val restingLeft = barOf(14).getUnclippedBoundsInRoot().left
        mainClock.autoAdvance = false

        // When
        uiState = previousWeek
        mainClock.advanceTimeBy(100)

        // Then
        assertThat(barOf(14).getUnclippedBoundsInRoot().left).isGreaterThan(restingLeft)
        assertThat(barOf(7).getUnclippedBoundsInRoot().left).isLessThan(restingLeft)
        mainClock.autoAdvance = true
        waitForIdle()
        barOf(14).assertDoesNotExist()
        assertThat(barOf(7).getUnclippedBoundsInRoot().left).isEqualTo(restingLeft)
    }

    @Test
    fun givenAWeek_whenSwipingToTheRight_thenShouldAskForThePreviousOneAndComeBackToItsPlace() = runComposeUiTest {
        // Given
        setScreen({ week })
        waitForIdle()
        val restingLeft = barOf(14).getUnclippedBoundsInRoot().left

        // When
        barOf(15).performTouchInput { swipeRight(startX = 0f, endX = 400f) }
        waitForIdle()

        // Then
        assertThat(previousCount).isEqualTo(1)
        assertThat(barOf(14).getUnclippedBoundsInRoot().left).isEqualTo(restingLeft)
    }

    @Test
    fun givenAWeek_whenSwipingOnlyALittle_thenShouldStay() = runComposeUiTest {
        // Given
        setScreen({ week })

        // When
        barOf(15).performTouchInput { swipeRight(startX = 0f, endX = 40f) }
        waitForIdle()

        // Then
        assertThat(previousCount).isZero()
    }
}
