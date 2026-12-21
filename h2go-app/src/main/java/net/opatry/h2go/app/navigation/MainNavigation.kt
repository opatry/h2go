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

package net.opatry.h2go.app.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.viewmodel.navigation3.rememberViewModelStoreNavEntryDecorator
import androidx.navigation3.runtime.NavBackStack
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.navigation3.ui.NavDisplay
import net.opatry.h2go.R
import net.opatry.h2go.app.platform.appVersionName
import net.opatry.h2go.app.platform.openInCustomTab
import net.opatry.h2go.app.platform.rememberNotificationSettings
import net.opatry.h2go.app.platform.rememberPermissionRequest
import net.opatry.h2go.app.ui.PlaceholderScreen
import net.opatry.h2go.onboarding.navigation.OnboardingRoutes
import net.opatry.h2go.onboarding.navigation.onboardingEntries
import net.opatry.h2go.settings.navigation.SettingsRoutes
import net.opatry.h2go.settings.navigation.settingsEntries
import net.opatry.h2go.tracking.ui.HistoryScreen
import net.opatry.h2go.tracking.ui.TodayScreen

@Composable
fun MainNavigation(
    backStack: NavBackStack<NavKey> = rememberNavBackStack(OnboardingRoutes.Welcome),
) {
    val context = LocalContext.current
    val appVersion = remember(context) { context.appVersionName() }
    val requestNotificationPermission = rememberPermissionRequest()
    val openNotificationSettings = rememberNotificationSettings()

    NavDisplay(
        backStack = backStack,
        onBack = { backStack.removeLastOrNull() },
        transitionSpec = { pushTransition() },
        popTransitionSpec = { popTransition() },
        predictivePopTransitionSpec = { edge -> predictivePopTransition(edge) },
        entryDecorators = listOf(
            rememberDisappearingDecorator(),
            rememberSaveableStateHolderNavEntryDecorator(),
            rememberViewModelStoreNavEntryDecorator(),
        ),
        entryProvider = entryProvider {
            onboardingEntries(
                onContinueClicked = {
                    // Welcome is replaced by Preferences, so back from Preferences leaves onboarding
                    backStack.removeLastOrNull()
                    backStack.add(OnboardingRoutes.Preferences)
                },
                onNavigateToMain = {
                    backStack.clear()
                    backStack.add(MainRoutes.Today)
                },
                onRequestNotificationPermission = requestNotificationPermission,
            )

            entry<MainRoutes.Today>(metadata = peerTransitions()) {
                TodayScreen(
                    onOpenHistory = { backStack.add(MainRoutes.History) },
                    onOpenSettings = { backStack.add(SettingsRoutes.Settings) },
                )
            }

            entry<MainRoutes.History>(metadata = peerTransitions()) {
                HistoryScreen(
                    onBack = { backStack.removeLastOrNull() },
                )
            }

            entry<MainRoutes.PastDay>(metadata = peerTransitions()) {
                PlaceholderScreen(
                    title = stringResource(R.string.main_past_day),
                    onBack = { backStack.removeLastOrNull() },
                )
            }

            settingsEntries(
                appVersion = appVersion,
                onBack = { backStack.removeLastOrNull() },
                onOpenCredits = { backStack.add(SettingsRoutes.Credits) },
                onOpenUrl = { url -> context.openInCustomTab(url) },
                onRequestNotificationPermission = requestNotificationPermission,
                onOpenNotificationSettings = openNotificationSettings,
            )
        },
    )
}
