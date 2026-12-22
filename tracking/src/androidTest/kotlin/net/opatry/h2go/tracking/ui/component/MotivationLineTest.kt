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

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.runComposeUiTest
import net.opatry.h2go.designsystem.H2GoTheme
import net.opatry.h2go.tracking.presentation.TodayMotivation
import org.junit.Test

@OptIn(ExperimentalTestApi::class)
class MotivationLineTest {

    @Test
    fun `given an encouragement, when five seconds pass, then it fades out`() = runComposeUiTest {
        // Given
        mainClock.autoAdvance = false
        setContent {
            H2GoTheme { MotivationLine(motivation = TodayMotivation.OnPaceFirst) }
        }
        onNodeWithTag(MOTIVATION_TEXT_TAG).assertIsDisplayed()

        // When
        mainClock.advanceTimeBy(5_000L)
        mainClock.advanceTimeBy(1_000L)
        waitForIdle()

        // Then
        onAllNodesWithTag(MOTIVATION_TEXT_TAG).assertCountEquals(0)
    }

    @Test
    fun `given advice, when five seconds pass, then it stays`() = runComposeUiTest {
        // Given
        mainClock.autoAdvance = false
        setContent {
            H2GoTheme { MotivationLine(motivation = TodayMotivation.AdvicePeak) }
        }

        // When
        mainClock.advanceTimeBy(6_000L)
        waitForIdle()

        // Then
        onNodeWithTag(MOTIVATION_TEXT_TAG).assertIsDisplayed()
    }
}
