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

package net.opatry.h2go.app.dev.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import net.opatry.h2go.app.dev.DevMenuViewModel
import net.opatry.h2go.app.dev.data.restartApp
import net.opatry.h2go.designsystem.H2GoMotion
import net.opatry.h2go.designsystem.component.H2GoScaffold
import net.opatry.h2go.designsystem.component.H2GoTopBar
import net.opatry.lucideicons.LucideIcons
import net.opatry.lucideicons.Moon
import net.opatry.lucideicons.Sun
import org.koin.compose.viewmodel.koinViewModel

/** The developer menu, reached from Settings in debug builds. */
@Composable
fun DevMenuScreen(
    onBack: () -> Unit,
    viewModel: DevMenuViewModel = koinViewModel(),
) {
    val isFakeDataOn by viewModel.isFakeDataOn.collectAsStateWithLifecycle()
    val isBusy by viewModel.isBusy.collectAsStateWithLifecycle()
    val context = LocalContext.current
    DevMenuContent(
        isFakeDataOn = isFakeDataOn,
        isBusy = isBusy,
        onBack = onBack,
        onSetFakeData = { enabled -> viewModel.setFakeData(enabled) { restartApp(context) } },
        onResetOnboarding = { viewModel.resetOnboarding { restartApp(context) } },
        onSimulateReminder = viewModel::simulateReminder,
    )
}

@Suppress("LongParameterList") // one callback per developer action
@Composable
internal fun DevMenuContent(
    isFakeDataOn: Boolean,
    isBusy: Boolean,
    onBack: () -> Unit,
    onSetFakeData: (Boolean) -> Unit,
    onResetOnboarding: () -> Unit,
    onSimulateReminder: () -> Unit,
) {
    var selectedTab by rememberSaveable { mutableIntStateOf(0) }
    val isAppDark = MaterialTheme.colorScheme.surface.luminance() < DARK_LUMINANCE
    var isCatalogueDark by rememberSaveable { mutableStateOf(isAppDark) }
    H2GoScaffold(
        topBar = {
            H2GoTopBar(
                title = "Developer tools",
                onBack = onBack,
                actions = {
                    AnimatedVisibility(
                        visible = DevTab.entries[selectedTab] == DevTab.DesignSystem,
                        enter = fadeIn(tween(H2GoMotion.SHORT)),
                        exit = fadeOut(tween(H2GoMotion.SHORT)),
                    ) {
                        CatalogueThemeToggle(
                            isDark = isCatalogueDark,
                            onToggle = { isCatalogueDark = !isCatalogueDark },
                        )
                    }
                },
            )
        },
    ) { bottomPadding ->
        Column(modifier = Modifier.fillMaxSize()) {
            PrimaryTabRow(selectedTabIndex = selectedTab) {
                DevTab.entries.forEachIndexed { index, tab ->
                    Tab(
                        selected = index == selectedTab,
                        onClick = { selectedTab = index },
                        text = { Text(tab.label) },
                    )
                }
            }
            when (DevTab.entries[selectedTab]) {
                DevTab.Tooling -> ToolingTab(
                    isFakeDataOn = isFakeDataOn,
                    isBusy = isBusy,
                    onSetFakeData = onSetFakeData,
                    onResetOnboarding = onResetOnboarding,
                    onSimulateReminder = onSimulateReminder,
                    bottomPadding = bottomPadding,
                )
                DevTab.DesignSystem -> DesignSystemTab(isDark = isCatalogueDark, bottomPadding = bottomPadding)
            }
        }
    }
}

@Composable
private fun CatalogueThemeToggle(isDark: Boolean, onToggle: () -> Unit) {
    // Only the catalogue switches: the rest of the app keeps its own theme.
    IconButton(onClick = onToggle) {
        Crossfade(targetState = isDark, animationSpec = tween(H2GoMotion.SHORT), label = "catalogueTheme") { dark ->
            Icon(
                imageVector = if (dark) LucideIcons.Sun else LucideIcons.Moon,
                contentDescription = if (dark) "Show components in light theme" else "Show components in dark theme",
            )
        }
    }
}

private const val DARK_LUMINANCE = 0.5f

private enum class DevTab(val label: String) {
    Tooling("Tooling"),
    DesignSystem("Design system"),
}
