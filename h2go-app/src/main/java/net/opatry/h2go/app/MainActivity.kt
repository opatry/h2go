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

package net.opatry.h2go.app

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.flow.MutableSharedFlow
import net.opatry.h2go.app.navigation.MainNavigation
import net.opatry.h2go.app.platform.openInCustomTab
import net.opatry.h2go.app.presentation.AppViewModel
import net.opatry.h2go.app.splash.leaveWhenIconAnimationEnds
import net.opatry.h2go.designsystem.H2GoTheme
import net.opatry.h2go.designsystem.component.LocalOpenUrl
import net.opatry.h2go.preference.domain.ThemeMode
import org.koin.androidx.compose.koinViewModel

class MainActivity : ComponentActivity() {
    // Launches while the app runs (widget, reminder) reuse this activity, see singleTask in the manifest.
    private val relaunches =
        MutableSharedFlow<Unit>(extraBufferCapacity = 1, onBufferOverflow = BufferOverflow.DROP_OLDEST)

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        relaunches.tryEmit(Unit)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen().leaveWhenIconAnimationEnds()
        super.onCreate(savedInstanceState)

        enableEdgeToEdge()

        setContent {
            val appViewModel: AppViewModel = koinViewModel()
            LaunchedEffect(Unit) {
                appViewModel.loadTheme()
            }
            val themeMode by appViewModel.themeMode.collectAsStateWithLifecycle()
            H2GoTheme(
                darkTheme = when (themeMode) {
                    ThemeMode.System -> isSystemInDarkTheme()
                    ThemeMode.Light -> false
                    ThemeMode.Dark -> true
                },
            ) {
                Surface(modifier = Modifier.fillMaxSize()) {
                    CompositionLocalProvider(LocalOpenUrl provides { url -> openInCustomTab(url) }) {
                        MainNavigation(relaunches = relaunches)
                    }
                }
            }
        }
    }
}
