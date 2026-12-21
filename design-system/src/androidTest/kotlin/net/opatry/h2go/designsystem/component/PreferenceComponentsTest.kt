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

package net.opatry.h2go.designsystem.component

import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.runComposeUiTest
import androidx.test.platform.app.InstrumentationRegistry
import net.opatry.h2go.designsystem.H2GoTheme
import net.opatry.h2go.designsystem.R
import org.assertj.core.api.Assertions.assertThat
import org.junit.Test

/** The components shared by onboarding and settings to edit preferences. */
@OptIn(ExperimentalTestApi::class)
class PreferenceComponentsTest {
    private val resources = InstrumentationRegistry.getInstrumentation().targetContext.resources
    private val decrease = resources.getString(R.string.design_system_decrease)
    private val increase = resources.getString(R.string.design_system_increase)

    @Test
    fun givenVolumeStepper_whenTappingEachButton_thenShouldStepInItsDirection() = runComposeUiTest {
        // Given
        val steps = mutableListOf<Int>()
        setContent {
            H2GoTheme {
                VolumeStepper(
                    valueText = "250 ml",
                    canDecrease = true,
                    canIncrease = true,
                    onDecrease = { steps += -1 },
                    onIncrease = { steps += 1 },
                )
            }
        }

        // When
        onNodeWithContentDescription(increase).performClick()
        onNodeWithContentDescription(decrease).performClick()

        // Then
        assertThat(steps).containsExactly(1, -1)
    }

    @Test
    fun givenVolumeStepperAtItsLowerBound_thenShouldOnlyAllowToIncrease() = runComposeUiTest {
        // When
        setContent {
            H2GoTheme {
                VolumeStepper(
                    valueText = "50 ml",
                    canDecrease = false,
                    canIncrease = true,
                    onDecrease = {},
                    onIncrease = {},
                )
            }
        }

        // Then
        onNodeWithContentDescription(decrease).assertIsNotEnabled()
        onNodeWithContentDescription(increase).assertIsEnabled()
    }

    @Test
    fun givenSegmentedControl_whenTappingAnotherOption_thenShouldSelectIt() = runComposeUiTest {
        // Given
        var selected by mutableStateOf("ml")
        setContent {
            H2GoTheme {
                H2GoSegmentedControl(
                    options = listOf("ml", "oz"),
                    selected = selected,
                    onSelected = { selected = it },
                    labelOf = { it },
                )
            }
        }
        onNodeWithText("ml").assertIsSelected()

        // When
        onNodeWithText("oz").performClick()

        // Then
        onNodeWithText("oz").assertIsSelected()
        onNodeWithText("ml").assertIsNotSelected()
    }

    @Test
    fun givenReminderSlider_whenMovingIt_thenShouldShowTheNewFrequency() = runComposeUiTest {
        // Given
        var hours by mutableIntStateOf(2)
        setContent {
            H2GoTheme {
                ReminderFrequencySlider(hours = hours, onHoursChanged = { hours = it })
            }
        }

        // When
        onNode(SemanticsMatcher.keyIsDefined(SemanticsProperties.ProgressBarRangeInfo))
            .performSemanticsAction(SemanticsActions.SetProgress) { setProgress -> setProgress(4f) }

        // Then
        onNodeWithText(resources.getQuantityString(R.plurals.design_system_reminder_frequency, 4, 4)).assertExists()
        assertThat(hours).isEqualTo(4)
    }

    @Test
    fun givenSwitchItem_whenTappingItsLabel_thenShouldToggleAndBeAnnouncedAsALabelledSwitch() = runComposeUiTest {
        // Given
        var isOn by mutableStateOf(false)
        setContent {
            H2GoTheme {
                H2GoListGroup {
                    row { shapes ->
                        H2GoSwitchItem(checked = isOn, onCheckedChange = { isOn = it }, shapes = shapes) {
                            Text("Reminders")
                        }
                    }
                }
            }
        }
        onNodeWithText("Reminders")
            .assertIsOff()
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Switch))

        // When
        onNodeWithText("Reminders").performClick()

        // Then
        onNodeWithText("Reminders").assertIsOn()
    }

    @Test
    fun givenBottomSheet_whenAChoiceClosesIt_thenShouldSlideOutBeforeItIsDismissed() = runComposeUiTest {
        // Given
        var isDismissed = false
        setContent {
            H2GoTheme {
                H2GoBottomSheet(title = "Theme", onDismiss = { isDismissed = true }) { close ->
                    TextButton(onClick = close) { Text("Dark") }
                }
            }
        }
        waitForIdle()
        val restingTop = onNodeWithText("Dark").getUnclippedBoundsInRoot().top
        mainClock.autoAdvance = false

        // When
        onNodeWithText("Dark").performClick()
        mainClock.advanceTimeBy(100)

        // Then
        assertThat(isDismissed).isFalse()
        assertThat(onNodeWithText("Dark").getUnclippedBoundsInRoot().top).isGreaterThan(restingTop)
        mainClock.autoAdvance = true
        waitForIdle()
        assertThat(isDismissed).isTrue()
    }
}
