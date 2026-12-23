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

package net.opatry.h2go.app

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import net.opatry.h2go.app.di.appModule
import net.opatry.h2go.app.di.firebaseModule
import net.opatry.h2go.di.databaseTestModule
import net.opatry.h2go.onboarding.di.onboardingModule
import net.opatry.h2go.onboarding.ui.PreferencesScreenTestTag
import net.opatry.h2go.onboarding.ui.RemindersScreenTestTag.SAVE_BUTTON
import net.opatry.h2go.onboarding.ui.WelcomeScreenTestTag.CONTINUE_BUTTON
import net.opatry.h2go.preference.di.preferencesModule
import net.opatry.h2go.settings.di.settingsModule
import net.opatry.h2go.tracking.di.trackingModule
import net.opatry.test.util.android.KoinTestRule
import org.assertj.core.api.Assertions.assertThat
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalTestApi::class)
class MainActivityTest {
    // The activity reads its dependencies as soon as it starts, so the test modules must be loaded first.
    @get:Rule(order = 0)
    val koinTestRule = KoinTestRule(
        listOf(
            databaseTestModule,
            preferencesModule,
            onboardingModule,
            trackingModule,
            settingsModule,
            firebaseModule,
            appModule,
        )
    )

    @get:Rule(order = 1)
    val composeTestRule = createAndroidComposeRule<MainActivity>()

    @Test
    fun givenRemindersScreen_whenDisplayed_shouldKeepSaveButtonAboveNavigationBar() {
        // Given
        composeTestRule.waitUntilExactlyOneExists(hasTestTag(CONTINUE_BUTTON))

        // When
        composeTestRule.onNodeWithTag(CONTINUE_BUTTON)
            .performClick()
        composeTestRule.waitUntilExactlyOneExists(hasTestTag(PreferencesScreenTestTag.CONTINUE_BUTTON))
        composeTestRule.onNodeWithTag(PreferencesScreenTestTag.CONTINUE_BUTTON)
            .performClick()
        composeTestRule.waitUntilExactlyOneExists(hasTestTag(SAVE_BUTTON))
        composeTestRule.waitForIdle()

        // Then
        val decorView = composeTestRule.activity.window.decorView
        val navigationBarHeight = ViewCompat.getRootWindowInsets(decorView)
            ?.getInsets(WindowInsetsCompat.Type.navigationBars())
            ?.bottom
        val saveButton = composeTestRule.onNodeWithTag(SAVE_BUTTON).fetchSemanticsNode().boundsInWindow

        assertThat(navigationBarHeight).isNotNull().isPositive()
        assertThat(saveButton.bottom).isLessThanOrEqualTo((decorView.height - (navigationBarHeight ?: 0)).toFloat())
    }
}
