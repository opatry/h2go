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

import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.runComposeUiTest
import net.opatry.h2go.designsystem.H2GoTheme
import net.opatry.h2go.tracking.presentation.TodayUiState
import net.opatry.h2go.tracking.presentation.previewTodayState
import net.opatry.h2go.tracking.ui.TodayScreenTestTag.ADD_BUTTON
import net.opatry.h2go.tracking.ui.TodayScreenTestTag.EMPTY_GLASS
import net.opatry.h2go.tracking.ui.TodayScreenTestTag.FULL_GLASS
import net.opatry.h2go.tracking.ui.component.WaterBackground
import org.assertj.core.api.Assertions.assertThat
import org.junit.Test

@OptIn(ExperimentalTestApi::class)
class TodayScreenTest {
    private var addCount = 0
    private val removedIds = mutableListOf<String>()

    private fun ComposeUiTest.setScreen(uiState: TodayUiState) = setContent {
        H2GoTheme {
            TodayScreen(
                uiState = uiState,
                onAddGlass = { addCount++ },
                onRemoveGlass = removedIds::add,
                onOpenHistory = {},
                onOpenSettings = {},
            )
        }
    }

    @Test
    fun givenThreeGlasses_thenShouldShowProgressAndGlassesUpToTheTarget() = runComposeUiTest {
        // When
        setScreen(previewTodayState(glassCount = 3))

        // Then
        onNodeWithText("750", substring = true).assertIsDisplayed()
        onAllNodesWithTag(FULL_GLASS).assertCountEquals(3)
        onAllNodesWithTag(EMPTY_GLASS).assertCountEquals(5)
    }

    @Test
    fun givenMoreGlassesThanTheTarget_thenShouldShowNoEmptyGlass() = runComposeUiTest {
        // When
        setScreen(previewTodayState(glassCount = 9))

        // Then
        onAllNodesWithTag(FULL_GLASS).assertCountEquals(9)
        onAllNodesWithTag(EMPTY_GLASS).assertCountEquals(0)
        onNodeWithTag(ADD_BUTTON).assertIsDisplayed()
    }

    @Test
    fun givenGlasses_whenTappingAnEmptyOneAndTheButton_thenShouldAddTwice() = runComposeUiTest {
        // Given
        setScreen(previewTodayState(glassCount = 3))

        // When
        onAllNodesWithTag(EMPTY_GLASS).onFirst().performClick()
        onNodeWithTag(ADD_BUTTON).performClick()

        // Then
        assertThat(addCount).isEqualTo(2)
    }

    @Test
    fun givenGlasses_whenTappingAFullOne_thenShouldRemoveThatGlass() = runComposeUiTest {
        // Given
        setScreen(previewTodayState(glassCount = 3))

        // When
        onAllNodesWithTag(FULL_GLASS)[1].performClick()

        // Then
        assertThat(removedIds).containsExactly("1")
    }

    @Test
    fun givenGlasses_whenTappingAFullOne_thenShouldRemoveItWithoutWaitingForItToDrain() = runComposeUiTest {
        // Given
        setScreen(previewTodayState(glassCount = 3))
        waitForIdle()
        mainClock.autoAdvance = false

        // When
        onAllNodesWithTag(FULL_GLASS)[1].performClick()
        mainClock.advanceTimeByFrame()

        // Then
        assertThat(removedIds).containsExactly("1")
    }

    @Test
    fun givenGlasses_whenOneIsRemoved_thenShouldKeepItsPlaceUntilItIsEmpty() = runComposeUiTest {
        // Given
        var uiState by mutableStateOf(previewTodayState(glassCount = 3))
        setContent {
            H2GoTheme {
                TodayScreen(
                    uiState = uiState,
                    onAddGlass = {},
                    onRemoveGlass = { id ->
                        uiState = uiState.copy(
                            glasses = uiState.glasses.filterNot { it.id == id },
                            emptyGlassCount = uiState.emptyGlassCount + 1,
                        )
                    },
                    onOpenHistory = {},
                    onOpenSettings = {},
                )
            }
        }
        waitForIdle()
        mainClock.autoAdvance = false

        // When
        onAllNodesWithTag(FULL_GLASS)[1].performClick()
        mainClock.advanceTimeBy(100)

        // Then
        onAllNodesWithTag(FULL_GLASS).assertCountEquals(3)
        onAllNodesWithTag(EMPTY_GLASS).assertCountEquals(5)
        mainClock.autoAdvance = true
        waitForIdle()
        onAllNodesWithTag(FULL_GLASS).assertCountEquals(2)
        onAllNodesWithTag(EMPTY_GLASS).assertCountEquals(6)
    }

    @Test
    fun givenWater_whenItsLevelRises_thenShouldComposeOnceForTheWholeAnimation() = runComposeUiTest {
        // Given
        var level by mutableFloatStateOf(0.2f)
        var compositionCount = 0
        mainClock.autoAdvance = false
        setContent {
            H2GoTheme {
                Box {
                    WaterBackground(level = level)
                    SideEffect { compositionCount++ }
                }
            }
        }
        mainClock.advanceTimeBy(100)
        val initialCount = compositionCount

        // When
        level = 0.8f
        repeat(60) { mainClock.advanceTimeByFrame() }

        // Then
        assertThat(compositionCount).isEqualTo(initialCount + 1)
    }

    @Test
    fun givenIdle_thenShouldNotOfferToAddAGlass() = runComposeUiTest {
        // When
        setScreen(TodayUiState.Idle)

        // Then
        onNodeWithTag(ADD_BUTTON).assertDoesNotExist()
    }
}
