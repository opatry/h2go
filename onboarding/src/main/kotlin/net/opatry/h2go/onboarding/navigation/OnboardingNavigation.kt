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

package net.opatry.h2go.onboarding.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import net.opatry.h2go.onboarding.presentation.PreferencesViewModel
import net.opatry.h2go.onboarding.ui.PreferencesScreen
import net.opatry.h2go.onboarding.ui.RemindersScreen
import net.opatry.h2go.onboarding.ui.WelcomeScreen

/**
 * The view model is shared by the preferences and the reminders steps, so the caller owns it. The caller also provides
 * the optional sign-in: [restoreSheet], opened from Welcome, and [backupRow], the last one of the preferences step.
 */
@Suppress("LongParameterList")
fun EntryProviderScope<NavKey>.onboardingEntries(
    preferencesViewModel: PreferencesViewModel,
    onContinueClicked: () -> Unit,
    onPreferencesContinueClicked: () -> Unit,
    onNavigateToMain: () -> Unit,
    onRequestNotificationPermission: () -> Unit,
    restoreSheet: @Composable (isOpen: Boolean, onDismiss: () -> Unit) -> Unit,
    backupRow: @Composable () -> Unit,
) {
    entry<OnboardingRoutes.Welcome> {
        var isRestoreOpen by rememberSaveable { mutableStateOf(false) }
        WelcomeScreen(
            onContinueClicked = onContinueClicked,
            onRestoreClicked = { isRestoreOpen = true },
            onNavigateToMain = onNavigateToMain,
        )
        // Outside the welcome screen, whose dark colors are not those of a sheet in light theme.
        restoreSheet(isRestoreOpen) { isRestoreOpen = false }
    }
    entry<OnboardingRoutes.Preferences> {
        PreferencesScreen(
            onContinueClicked = onPreferencesContinueClicked,
            backupRow = backupRow,
            viewModel = preferencesViewModel,
        )
    }
    entry<OnboardingRoutes.Reminders> {
        RemindersScreen(
            onNavigateToMain = onNavigateToMain,
            onRequestNotificationPermission = onRequestNotificationPermission,
            viewModel = preferencesViewModel,
        )
    }
}
