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

package net.opatry.h2go.onboarding.ui

import androidx.annotation.VisibleForTesting
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import net.opatry.h2go.designsystem.BrandColor
import net.opatry.h2go.designsystem.H2GoDimens
import net.opatry.h2go.designsystem.H2GoTheme
import net.opatry.h2go.designsystem.component.H2GoButton
import net.opatry.h2go.designsystem.component.H2GoImmersive
import net.opatry.h2go.onboarding.R
import net.opatry.h2go.onboarding.presentation.WelcomeEvent
import net.opatry.h2go.onboarding.presentation.WelcomeUiState
import net.opatry.h2go.onboarding.presentation.WelcomeViewModel
import net.opatry.h2go.onboarding.ui.WelcomeScreenTestTag.CONTINUE_BUTTON
import org.koin.androidx.compose.koinViewModel

@VisibleForTesting
object WelcomeScreenTestTag {
    const val CONTINUE_BUTTON = "WELCOME_CONTINUE_BUTTON"
}

@Composable
fun WelcomeScreen(
    viewModel: WelcomeViewModel = koinViewModel(),
    onContinueClicked: () -> Unit,
    onRestoreClicked: () -> Unit,
    onNavigateToMain: () -> Unit,
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    val currentOnNavigateToMain by rememberUpdatedState(onNavigateToMain)
    LaunchedEffect(viewModel) {
        viewModel.events.collect { event ->
            when (event) {
                WelcomeEvent.NavigateToMain -> currentOnNavigateToMain()
            }
        }
    }
    // After the collector above, so that it cannot miss the event.
    LaunchedEffect(viewModel) {
        viewModel.checkUserPreferences()
    }

    when (uiState) {
        WelcomeUiState.Idle -> Unit
        WelcomeUiState.ShowWelcome -> WelcomeScreen(
            onContinueClicked = onContinueClicked,
            onRestoreClicked = onRestoreClicked,
        )
    }
}

/**
 * Full-screen brand gradient, with the glass of the icon running off the bottom edge.
 * Same colors in light and dark, as the brand is.
 */
@Composable
internal fun WelcomeScreen(
    onContinueClicked: () -> Unit,
    onRestoreClicked: () -> Unit,
) {
    H2GoImmersive {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val glassHeight = maxHeight * GLASS_HEIGHT_RATIO
            val glassWidth = glassHeight * GLASS_ASPECT_RATIO
            // In landscape the message reaches lower, so the glass sinks to stay clear of it.
            val overflowRatio = if (maxWidth > maxHeight) GLASS_LANDSCAPE_OVERFLOW_RATIO else GLASS_OVERFLOW_RATIO
            Image(
                painter = painterResource(R.drawable.ic_welcome_glass),
                contentDescription = null,
                modifier = Modifier
                    .size(width = glassWidth, height = glassHeight)
                    .offset(
                        x = maxWidth * GLASS_CENTER_RATIO - glassWidth / 2,
                        y = maxHeight - glassHeight + maxHeight * overflowRatio,
                    ),
            )
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .heightIn(min = maxHeight)
                    .windowInsetsPadding(WindowInsets.safeDrawing)
                    .padding(horizontal = 24.dp)
                    .padding(top = 48.dp, bottom = H2GoDimens.ScreenBottomSpacing),
                verticalArrangement = Arrangement.SpaceBetween,
            ) {
                WelcomeMessage()
                WelcomeActions(onContinueClicked = onContinueClicked, onRestoreClicked = onRestoreClicked)
            }
        }
    }
}

@Composable
private fun WelcomeMessage() {
    Column(modifier = Modifier.padding(bottom = 24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = stringResource(R.string.onboarding_welcome_title),
            modifier = Modifier.fillMaxWidth(),
            style = MaterialTheme.typography.headlineLarge.copy(fontWeight = FontWeight.ExtraBold),
            textAlign = TextAlign.Center,
        )
        Spacer(modifier = Modifier.height(28.dp))
        Text(
            text = stringResource(R.string.onboarding_welcome_message),
            style = MaterialTheme.typography.bodyLarge,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
private fun WelcomeActions(onContinueClicked: () -> Unit, onRestoreClicked: () -> Unit) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        H2GoButton(
            onClick = onContinueClicked,
            modifier = Modifier
                .fillMaxWidth()
                .testTag(CONTINUE_BUTTON),
            colors = ButtonDefaults.buttonColors(
                containerColor = BrandColor.Ice,
                contentColor = BrandColor.Navy,
            ),
        ) {
            Text(text = stringResource(R.string.onboarding_welcome_continue_button))
        }
        Spacer(modifier = Modifier.height(12.dp))
        TextButton(
            onClick = onRestoreClicked,
            modifier = Modifier.heightIn(min = 48.dp),
            shape = MaterialTheme.shapes.medium,
            // The glass behind has light and dark parts: a veil in the tone of the screen keeps the label readable.
            colors = ButtonDefaults.textButtonColors(
                containerColor = BrandColor.Navy.copy(alpha = RESTORE_VEIL_ALPHA),
                contentColor = Color.White,
            ),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 8.dp),
        ) {
            Text(
                text = stringResource(R.string.onboarding_welcome_restore_button),
                style = MaterialTheme.typography.titleMedium,
            )
        }
    }
}

private const val RESTORE_VEIL_ALPHA = 0.65f
private const val GLASS_HEIGHT_RATIO = 0.68f
private const val GLASS_ASPECT_RATIO = 78f / 98f
private const val GLASS_CENTER_RATIO = 0.415f
private const val GLASS_OVERFLOW_RATIO = 0.12f
private const val GLASS_LANDSCAPE_OVERFLOW_RATIO = 0.4f

@PreviewLightDark
@Composable
private fun WelcomeScreenContentPreview() {
    H2GoTheme {
        WelcomeScreen(
            onContinueClicked = {},
            onRestoreClicked = {},
        )
    }
}
