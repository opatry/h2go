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

package net.opatry.h2go.app.sync.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.tooling.preview.PreviewParameterProvider
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import net.opatry.h2go.R
import net.opatry.h2go.app.platform.GoogleIdTokenProvider
import net.opatry.h2go.app.sync.presentation.SyncSignInEvent
import net.opatry.h2go.app.sync.presentation.SyncSignInFailure
import net.opatry.h2go.app.sync.presentation.SyncSignInUiState
import net.opatry.h2go.app.sync.presentation.SyncSignInViewModel
import net.opatry.h2go.designsystem.H2GoTheme
import net.opatry.h2go.designsystem.component.H2GoButton
import net.opatry.h2go.designsystem.component.H2GoEmptyState
import net.opatry.h2go.designsystem.component.H2GoLoadingIndicator
import net.opatry.h2go.designsystem.component.H2GoScaffold
import net.opatry.h2go.designsystem.component.H2GoStateContent
import net.opatry.lucideicons.CloudCheck
import net.opatry.lucideicons.LucideIcons
import org.koin.androidx.compose.koinViewModel
import org.koin.compose.koinInject

/** The onboarding step between Welcome and Preferences: sign in to restore synced data, or skip. */
@Composable
fun SyncSignInScreen(
    onNavigateToPreferences: () -> Unit,
    onSkipToPreferences: () -> Unit,
    onNavigateToToday: () -> Unit,
    onOpenPrivacyPolicy: () -> Unit,
    viewModel: SyncSignInViewModel = koinViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val tokenProvider: GoogleIdTokenProvider = koinInject()
    val navigateToPreferences by rememberUpdatedState(onNavigateToPreferences)
    val skipToPreferences by rememberUpdatedState(onSkipToPreferences)
    val navigateToToday by rememberUpdatedState(onNavigateToToday)

    LaunchedEffect(viewModel) {
        viewModel.events.collect { event ->
            when (event) {
                SyncSignInEvent.NavigateToPreferences -> navigateToPreferences()
                SyncSignInEvent.SkipToPreferences -> skipToPreferences()
                SyncSignInEvent.NavigateToToday -> navigateToToday()
            }
        }
    }

    SyncSignInContent(
        uiState = uiState,
        onSignIn = { viewModel.signIn { tokenProvider.requestIdToken(context) } },
        onSkip = viewModel::skip,
        onContinueWithoutSync = viewModel::continueWithoutSync,
        onContinue = viewModel::continueAfterSignIn,
        onOpenPrivacyPolicy = onOpenPrivacyPolicy,
    )
}

@Suppress("LongParameterList")
@Composable
internal fun SyncSignInContent(
    uiState: SyncSignInUiState,
    onSignIn: () -> Unit,
    onSkip: () -> Unit,
    onContinueWithoutSync: () -> Unit,
    onContinue: () -> Unit,
    onOpenPrivacyPolicy: () -> Unit,
) {
    H2GoScaffold(
        bottomAction = {
            H2GoStateContent(state = uiState) { state ->
                if (state is SyncSignInUiState.Connected) {
                    H2GoButton(onClick = onContinue, modifier = Modifier.padding(horizontal = 24.dp).fillMaxWidth()) {
                        Text(stringResource(R.string.onboarding_sync_continue))
                    }
                } else {
                    SignInActions(
                        isBusy = state == SyncSignInUiState.Busy,
                        failure = (state as? SyncSignInUiState.Failed)?.failure,
                        onSignIn = onSignIn,
                        onSkip = onSkip,
                        onContinueWithoutSync = onContinueWithoutSync,
                    )
                }
            }
        },
    ) { bottomPadding ->
        H2GoStateContent(state = uiState, modifier = Modifier.fillMaxSize()) { state ->
            if (state is SyncSignInUiState.Connected) {
                Box(
                    modifier = Modifier.fillMaxSize().padding(bottom = bottomPadding),
                    contentAlignment = Alignment.Center,
                ) {
                    H2GoEmptyState(
                        icon = LucideIcons.CloudCheck,
                        title = stringResource(R.string.onboarding_sync_connected_title),
                        description = stringResource(
                            if (state.restored) {
                                R.string.onboarding_sync_connected_restored
                            } else {
                                R.string.onboarding_sync_connected_new
                            },
                        ),
                    )
                }
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 24.dp)
                        .padding(top = 48.dp, bottom = bottomPadding),
                ) {
                    SignInIntro(onOpenPrivacyPolicy = onOpenPrivacyPolicy)
                    (state as? SyncSignInUiState.Failed)?.failure?.let { FailureText(it) }
                }
            }
        }
    }
}

@Composable
private fun SignInIntro(onOpenPrivacyPolicy: () -> Unit) {
    Text(
        text = stringResource(R.string.onboarding_sync_title),
        style = MaterialTheme.typography.headlineMedium,
    )
    Spacer(modifier = Modifier.height(16.dp))
    Text(
        text = stringResource(R.string.onboarding_sync_message),
        style = MaterialTheme.typography.bodyLarge,
    )
    Spacer(modifier = Modifier.height(16.dp))
    Text(
        text = stringResource(R.string.onboarding_sync_stored),
        style = MaterialTheme.typography.bodyMedium,
    )
    Row(modifier = Modifier.fillMaxWidth().padding(top = 16.dp), horizontalArrangement = Arrangement.End) {
        TextButton(onClick = onOpenPrivacyPolicy) {
            Text(stringResource(R.string.onboarding_sync_privacy))
        }
    }
}

@Composable
private fun SignInActions(
    isBusy: Boolean,
    failure: SyncSignInFailure?,
    onSignIn: () -> Unit,
    onSkip: () -> Unit,
    onContinueWithoutSync: () -> Unit,
) {
    val signInLabel = stringResource(
        if (failure == null) R.string.onboarding_sync_sign_in else R.string.onboarding_sync_retry,
    )
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        H2GoButton(
            onClick = onSignIn,
            modifier = Modifier.padding(horizontal = 24.dp).fillMaxWidth(),
            enabled = !isBusy,
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(text = signInLabel)
                if (isBusy) H2GoLoadingIndicator.FallingDrops()
            }
        }
        when {
            failure != null -> TextButton(onClick = onContinueWithoutSync) {
                Text(stringResource(R.string.onboarding_sync_continue_without_sync))
            }
            !isBusy -> TextButton(onClick = onSkip) { Text(stringResource(R.string.onboarding_sync_skip)) }
        }
    }
}

@Composable
private fun FailureText(failure: SyncSignInFailure) {
    val message = when (failure) {
        SyncSignInFailure.SignIn -> R.string.onboarding_sync_failure_sign_in
        SyncSignInFailure.NoAccount -> R.string.onboarding_sync_failure_no_account
        SyncSignInFailure.Sync -> R.string.onboarding_sync_failure_sync
    }
    Text(
        text = stringResource(message),
        color = MaterialTheme.colorScheme.error,
        style = MaterialTheme.typography.bodyMedium,
    )
}

private class SyncSignInStateProvider : PreviewParameterProvider<SyncSignInUiState> {
    override val values = sequenceOf(
        SyncSignInUiState.Idle,
        SyncSignInUiState.Busy,
        SyncSignInUiState.Failed(SyncSignInFailure.SignIn),
        SyncSignInUiState.Connected(restored = true),
        SyncSignInUiState.Connected(restored = false),
    )
}

@PreviewLightDark
@Composable
private fun SyncSignInContentPreview(
    @PreviewParameter(SyncSignInStateProvider::class) uiState: SyncSignInUiState,
) {
    H2GoTheme {
        SyncSignInContent(
            uiState = uiState,
            onSignIn = {},
            onSkip = {},
            onContinueWithoutSync = {},
            onContinue = {},
            onOpenPrivacyPolicy = {},
        )
    }
}
