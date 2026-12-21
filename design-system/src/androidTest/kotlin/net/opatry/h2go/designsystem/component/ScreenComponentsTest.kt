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

import android.view.View
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.ListItemShapes
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.runComposeUiTest
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.core.graphics.Insets
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import net.opatry.h2go.designsystem.BrandColor
import net.opatry.h2go.designsystem.H2GoDimens
import net.opatry.h2go.designsystem.H2GoTheme
import org.assertj.core.api.Assertions.assertThat
import org.junit.Test

private const val ACTION = "ACTION"
private const val CONTENT = "CONTENT"
private const val CUTOUT_PIXELS = 200

/** The pieces every screen is built from. */
@OptIn(ExperimentalTestApi::class)
class ScreenComponentsTest {
    @Test
    fun givenScaffoldWithoutAction_whenShown_thenContentShouldBeAskedToLeaveTheBottomSpacingFree() = runComposeUiTest {
        // Given
        var bottomPadding = 0.dp

        // When
        setContent {
            H2GoTheme { H2GoScaffold { bottomPadding = it } }
        }

        // Then
        assertThat(bottomPadding).isGreaterThanOrEqualTo(H2GoDimens.ScreenBottomSpacing)
    }

    @Test
    fun givenScaffoldWithAction_whenShown_thenActionShouldStayAboveTheBottomSpacingAndBelowTheContent() =
        runComposeUiTest {
            // Given
            var bottomPadding: Dp? = null

            // When
            setContent {
                H2GoTheme {
                    H2GoScaffold(
                        bottomAction = { Box(Modifier.testTag(ACTION).fillMaxWidth().height(56.dp)) },
                    ) {
                        bottomPadding = it
                        Box(Modifier.testTag(CONTENT).fillMaxSize())
                    }
                }
            }

            // Then
            val action = onNodeWithTag(ACTION).getBoundsInRoot()
            val content = onNodeWithTag(CONTENT).getBoundsInRoot()
            assertThat(onRoot().getBoundsInRoot().bottom - action.bottom)
                .isGreaterThanOrEqualTo(H2GoDimens.ScreenBottomSpacing)
            assertThat(content.bottom).isLessThanOrEqualTo(action.top)
            assertThat(bottomPadding).isEqualTo(0.dp)
        }

    @Test
    fun givenLightTheme_whenShowingImmersiveContent_thenShouldInheritTheDarkColors() = runComposeUiTest {
        // Given
        var contentColor = Color.Unspecified
        var background = Color.Unspecified

        // When
        setContent {
            H2GoTheme(darkTheme = false) {
                H2GoImmersive {
                    contentColor = LocalContentColor.current
                    background = MaterialTheme.colorScheme.background
                }
            }
        }

        // Then
        assertThat(contentColor).isEqualTo(BrandColor.Ice)
        assertThat(background).isEqualTo(Color(0xFF071A2B))
    }

    @Test
    fun givenListGroupWithHiddenRow_whenShown_thenVisibleRowsShouldGetTheShapesOfTheirPosition() = runComposeUiTest {
        // Given
        val shapes = mutableMapOf<String, ListItemShapes>()
        var expectedFirst: ListItemShapes? = null
        var expectedLast: ListItemShapes? = null

        // When
        setContent {
            H2GoTheme {
                expectedFirst = ListItemDefaults.segmentedShapes(index = 0, count = 2)
                expectedLast = ListItemDefaults.segmentedShapes(index = 1, count = 2)
                H2GoListGroup {
                    row { shapes["first"] = it }
                    row(visible = false) { shapes["hidden"] = it }
                    row { rowShapes ->
                        shapes["last"] = rowShapes
                        ListItem(shapes = rowShapes, colors = h2goListItemColors()) { Text("last") }
                    }
                }
            }
        }

        // Then
        assertThat(shapes["first"]).isEqualTo(expectedFirst)
        assertThat(shapes["last"]).isEqualTo(expectedLast)
    }

    @Test
    fun givenLandscapeCutout_whenShowingTheTopBar_thenBackShouldStayClearOfIt() = runComposeUiTest {
        // Given
        lateinit var view: View
        var cutout = 0.dp
        setContent {
            view = LocalView.current
            cutout = with(LocalDensity.current) { CUTOUT_PIXELS.toDp() }
            H2GoTheme { H2GoTopBar(title = "Title", onBack = {}) }
        }

        // When
        runOnIdle {
            val insets = WindowInsetsCompat.Builder()
                .setInsets(WindowInsetsCompat.Type.displayCutout(), Insets.of(CUTOUT_PIXELS, 0, 0, 0))
                .build()
            ViewCompat.dispatchApplyWindowInsets(view, insets)
        }

        // Then
        assertThat(onNodeWithContentDescription("Back").getBoundsInRoot().left).isGreaterThanOrEqualTo(cutout)
    }
}
