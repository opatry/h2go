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

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.viewmodel.navigation3.rememberViewModelStoreNavEntryDecorator
import androidx.navigation3.runtime.NavBackStack
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.navigation3.ui.NavDisplay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow
import net.opatry.h2go.app.analytics.presentation.UserPropertiesViewModel
import net.opatry.h2go.app.dev.devToolsEntries
import net.opatry.h2go.app.dev.devToolsSettingsSection
import net.opatry.h2go.app.platform.SystemBarIcons
import net.opatry.h2go.app.platform.appVersionName
import net.opatry.h2go.app.platform.openInCustomTab
import net.opatry.h2go.app.platform.openStoreListing
import net.opatry.h2go.app.platform.rememberCopyToClipboard
import net.opatry.h2go.app.platform.rememberNotificationSettings
import net.opatry.h2go.app.platform.rememberPermissionRequest
import net.opatry.h2go.app.platform.statusBarUsesDarkIcons
import net.opatry.h2go.app.sync.ui.RestoreRecapDialog
import net.opatry.h2go.app.sync.ui.SyncBackupRow
import net.opatry.h2go.app.sync.ui.SyncSettingsSection
import net.opatry.h2go.app.sync.ui.SyncSignInPurpose
import net.opatry.h2go.app.sync.ui.SyncSignInSheet
import net.opatry.h2go.app.sync.ui.WelcomeBackScreen
import net.opatry.h2go.app.ui.AppUpdatePrompt
import net.opatry.h2go.app.ui.ReviewPrompt
import net.opatry.h2go.diagnostics.Analytics
import net.opatry.h2go.diagnostics.AnalyticsEvent
import net.opatry.h2go.diagnostics.AppLogger
import net.opatry.h2go.onboarding.navigation.OnboardingRoutes
import net.opatry.h2go.onboarding.navigation.onboardingEntries
import net.opatry.h2go.onboarding.presentation.PreferencesViewModel
import net.opatry.h2go.settings.navigation.SettingsRoutes
import net.opatry.h2go.settings.navigation.settingsEntries
import net.opatry.h2go.settings.presentation.LegalLinks
import net.opatry.h2go.tracking.ui.HistoryScreen
import net.opatry.h2go.tracking.ui.PastDayScreen
import net.opatry.h2go.tracking.ui.TodayScreen
import org.koin.androidx.compose.koinViewModel
import org.koin.compose.koinInject

private const val DARK_LUMINANCE = 0.5f

// Screens drawn on a dark background whatever the theme, such as the welcome screen.
private val immersiveRoutes: Set<NavKey> = setOf(OnboardingRoutes.Welcome)

@Composable
fun MainNavigation(
    backStack: NavBackStack<NavKey> = rememberNavBackStack(OnboardingRoutes.Welcome),
    relaunches: Flow<Unit> = emptyFlow(),
) {
    val context = LocalContext.current
    val appVersion = remember(context) { context.appVersionName() }
    val requestNotificationPermission = rememberPermissionRequest()
    val openNotificationSettings = rememberNotificationSettings()
    val copyToClipboard = rememberCopyToClipboard()
    val logger = koinInject<AppLogger>()
    val analytics = koinInject<Analytics>()
    val userProperties = koinViewModel<UserPropertiesViewModel>()
    val preferencesViewModel = koinViewModel<PreferencesViewModel>()

    val openPrivacyPolicy = { context.openInCustomTab(LegalLinks.PRIVACY_POLICY) }
    val openWelcomeBack: () -> Unit = {
        backStack.clear()
        backStack.add(OnboardingRoutes.WelcomeBack)
    }

    LaunchedEffect(relaunches) {
        relaunches.collect { backStack.resetToTodayIfPastOnboarding() }
    }

    val topRoute = backStack.lastOrNull()
    LaunchedEffect(topRoute) {
        topRoute?.let { route ->
            logger.screen(route::class.simpleName.orEmpty())
            route.analyticsScreenName()?.let { analytics.send(AnalyticsEvent.ScreenView(it)) }
            if (route == MainRoutes.Today) userProperties.reportUserProperties()
        }
    }

    val isImmersive = backStack.lastOrNull() in immersiveRoutes
    val isDarkTheme = MaterialTheme.colorScheme.surface.luminance() < DARK_LUMINANCE
    SystemBarIcons(darkIcons = statusBarUsesDarkIcons(isImmersive = isImmersive, isDarkTheme = isDarkTheme))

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
                preferencesViewModel = preferencesViewModel,
                onContinueClicked = { backStack.add(OnboardingRoutes.Preferences) },
                onPreferencesContinueClicked = { backStack.add(OnboardingRoutes.Reminders) },
                onNavigateToMain = {
                    backStack.clear()
                    backStack.add(MainRoutes.Today)
                },
                onRequestNotificationPermission = requestNotificationPermission,
                restoreSheet = { isOpen, onDismiss ->
                    SyncSignInSheet(
                        isOpen = isOpen,
                        purpose = SyncSignInPurpose.Restore,
                        onDismiss = onDismiss,
                        onDataRestored = openWelcomeBack,
                        onBackupTurnedOn = {
                            // Welcome is over: back must not offer again to restore
                            backStack.removeLastOrNull()
                            backStack.add(OnboardingRoutes.Preferences)
                        },
                        onOpenPrivacyPolicy = openPrivacyPolicy,
                    )
                },
                backupRow = {
                    SyncBackupRow(onDataRestored = openWelcomeBack, onOpenPrivacyPolicy = openPrivacyPolicy)
                },
            )

            entry<OnboardingRoutes.WelcomeBack>(metadata = peerTransitions()) {
                WelcomeBackScreen(
                    onContinue = {
                        backStack.clear()
                        backStack.add(MainRoutes.Today)
                    },
                )
            }

            entry<MainRoutes.Today>(metadata = peerTransitions()) {
                val snackbarHostState = remember { SnackbarHostState() }
                TodayScreen(
                    onOpenHistory = { backStack.add(MainRoutes.History) },
                    onOpenSettings = { backStack.add(SettingsRoutes.Settings) },
                    snackbarHostState = snackbarHostState,
                )
                AppUpdatePrompt(snackbarHostState)
                ReviewPrompt()
                RestoreRecapDialog(
                    onOpenSettings = { backStack.add(SettingsRoutes.Settings) },
                    onRequestNotificationPermission = requestNotificationPermission,
                )
            }

            // History and PastDay are steps of a path (pushed from Today, then from History): they slide in and
            // support the predictive back gesture, unlike the peer screens that cross-fade.
            entry<MainRoutes.History> {
                HistoryScreen(
                    onBack = { backStack.removeLastOrNull() },
                    onOpenDay = { date -> backStack.add(MainRoutes.PastDay(date)) },
                )
            }

            entry<MainRoutes.PastDay> { key ->
                PastDayScreen(
                    date = key.date,
                    onBack = { backStack.removeLastOrNull() },
                )
            }

            devToolsEntries(backStack)

            settingsEntries(
                appVersion = appVersion,
                onBack = { backStack.removeLastOrNull() },
                onOpenCredits = { backStack.add(SettingsRoutes.Credits) },
                onOpenUrl = { url -> context.openInCustomTab(url) },
                onOpenStoreListing = {
                    analytics.send(AnalyticsEvent.StoreListingOpened)
                    context.openStoreListing()
                },
                onRequestNotificationPermission = requestNotificationPermission,
                onOpenNotificationSettings = openNotificationSettings,
                onCopyText = copyToClipboard,
                developerSection = devToolsSettingsSection(backStack),
                syncSection = { SyncSettingsSection() },
            )
        },
    )
}
