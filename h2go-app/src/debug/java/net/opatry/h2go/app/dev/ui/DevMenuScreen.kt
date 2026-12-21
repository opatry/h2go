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

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import net.opatry.h2go.app.dev.DevMenuEvent
import net.opatry.h2go.app.dev.DevMenuViewModel
import net.opatry.h2go.app.dev.data.restartApp
import net.opatry.h2go.designsystem.component.H2GoTopBar
import org.koin.compose.viewmodel.koinViewModel

// English only, on purpose: the developer menu is not for the people who use the app.
private const val RESTART_MESSAGE = "App restarts shortly"

/** The developer menu, reached from Settings in debug builds. */
@Composable
fun DevMenuScreen(
    onBack: () -> Unit,
    viewModel: DevMenuViewModel = koinViewModel(),
) {
    val isFakeDataOn by viewModel.isFakeDataOn.collectAsStateWithLifecycle()
    val isBusy by viewModel.isBusy.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(viewModel) {
        viewModel.events.collect { event ->
            when (event) {
                DevMenuEvent.RestartingShortly -> snackbarHostState.showSnackbar(RESTART_MESSAGE)
            }
        }
    }
    val context = LocalContext.current
    DevMenuContent(
        isFakeDataOn = isFakeDataOn,
        isBusy = isBusy,
        snackbarHostState = snackbarHostState,
        onBack = onBack,
        onSetFakeData = { enabled -> viewModel.setFakeData(enabled) { restartApp(context) } },
        onResetOnboarding = { viewModel.resetOnboarding { restartApp(context) } },
    )
}

@Composable
internal fun DevMenuContent(
    isFakeDataOn: Boolean,
    isBusy: Boolean,
    snackbarHostState: SnackbarHostState,
    onBack: () -> Unit,
    onSetFakeData: (Boolean) -> Unit,
    onResetOnboarding: () -> Unit,
) {
    var selectedTab by rememberSaveable { mutableIntStateOf(0) }
    Scaffold(
        topBar = { H2GoTopBar(title = "Developer tools", onBack = onBack) },
        snackbarHost = { SnackbarHost(snackbarHostState) },
    ) { innerPadding ->
        Column(modifier = Modifier.padding(innerPadding).fillMaxSize()) {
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
                )
                DevTab.DesignSystem -> DesignSystemTab()
            }
        }
    }
}

private enum class DevTab(val label: String) {
    Tooling("Tooling"),
    DesignSystem("Design system"),
}
