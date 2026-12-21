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

package net.opatry.h2go.designsystem.component

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertRangeInfoEquals
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.runComposeUiTest
import net.opatry.h2go.designsystem.H2GoTheme
import org.junit.Test

@OptIn(ExperimentalTestApi::class)
class H2GoLoadingIndicatorTest {

    @Test
    fun givenIndicatorsWithoutProgress_thenShouldBeAnnouncedAsIndeterminate() = runComposeUiTest {
        // When
        setContent {
            H2GoTheme {
                H2GoLoadingIndicator.RockingGlass(Modifier.testTag("glass"))
                H2GoLoadingIndicator.DropRipple(Modifier.testTag("ripple"))
                H2GoLoadingIndicator.FallingDrops(Modifier.testTag("drops"))
            }
        }

        // Then
        listOf("glass", "ripple", "drops").forEach { tag ->
            onNodeWithTag(tag).assertRangeInfoEquals(ProgressBarRangeInfo.Indeterminate)
        }
    }

    @Test
    fun givenFillingDroplet_whenProgressChanges_thenShouldAnnounceTheNewProgress() = runComposeUiTest {
        // Given
        var progress by mutableFloatStateOf(0.2f)
        setContent {
            H2GoTheme {
                H2GoLoadingIndicator.FillingDroplet(progress = { progress }, modifier = Modifier.testTag("droplet"))
            }
        }

        // When
        progress = 0.8f

        // Then
        onNodeWithTag("droplet").assertRangeInfoEquals(ProgressBarRangeInfo(0.8f, 0f..1f))
    }
}
