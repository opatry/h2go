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

import androidx.annotation.StringRes
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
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
import net.opatry.h2go.designsystem.H2GoMotion
import net.opatry.h2go.designsystem.H2GoTheme
import net.opatry.h2go.designsystem.component.H2GoBottomSheet
import net.opatry.h2go.designsystem.component.H2GoLoadingIndicator
import org.koin.androidx.compose.koinViewModel
import org.koin.compose.koinInject

/** What the sheet offers, depending on the step that opens it. */
enum class SyncSignInPurpose(@StringRes internal val title: Int, @StringRes internal val message: Int) {
    /** From Welcome, for someone who used the app before. */
    Restore(R.string.onboarding_sync_restore_title, R.string.onboarding_sync_restore_message),

    /** From the preferences step, for anyone. */
    Backup(R.string.onboarding_sync_backup_title, R.string.onboarding_sync_backup_message),
}

/**
 * The optional sign-in of the onboarding. Keep it in the composition while closed: it reports how the sign-in ended
 * once the sheet is gone.
 */
@Suppress("LongParameterList")
@Composable
fun SyncSignInSheet(
    isOpen: Boolean,
    purpose: SyncSignInPurpose,
    onDismiss: () -> Unit,
    onDataRestored: () -> Unit,
    onBackupTurnedOn: () -> Unit,
    onOpenPrivacyPolicy: () -> Unit,
    viewModel: SyncSignInViewModel = koinViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val tokenProvider: GoogleIdTokenProvider = koinInject()
    val dataRestored by rememberUpdatedState(onDataRestored)
    val backupTurnedOn by rememberUpdatedState(onBackupTurnedOn)

    LaunchedEffect(viewModel) {
        viewModel.events.collect { event ->
            when (event) {
                SyncSignInEvent.DataRestored -> dataRestored()
                SyncSignInEvent.BackupTurnedOn -> backupTurnedOn()
            }
        }
    }
    LaunchedEffect(viewModel) {
        viewModel.loadSignIn()
    }

    if (isOpen) {
        val title = if (uiState == SyncSignInUiState.BackupOn) R.string.onboarding_sync_on_title else purpose.title
        H2GoBottomSheet(
            title = stringResource(title),
            onDismiss = {
                onDismiss()
                viewModel.close()
            },
        ) { close ->
            // The welcome-back screen follows by itself: the sheet has nothing more to ask.
            LaunchedEffect(uiState) {
                if (uiState == SyncSignInUiState.Restored) close()
            }
            SyncSignInContent(
                uiState = uiState,
                purpose = purpose,
                onSignIn = { viewModel.signIn { tokenProvider.requestIdToken(context) } },
                onClose = close,
                onOpenPrivacyPolicy = onOpenPrivacyPolicy,
            )
        }
    }
}

@Composable
internal fun SyncSignInContent(
    uiState: SyncSignInUiState,
    purpose: SyncSignInPurpose,
    onSignIn: () -> Unit,
    onClose: () -> Unit,
    onOpenPrivacyPolicy: () -> Unit,
) {
    AnimatedContent(
        targetState = uiState,
        contentKey = { it == SyncSignInUiState.BackupOn },
        transitionSpec = { fadeIn(tween(H2GoMotion.SHORT)) togetherWith fadeOut(tween(H2GoMotion.SHORT)) },
        label = "signIn",
    ) { state ->
        if (state == SyncSignInUiState.BackupOn) {
            BackupOnContent(onContinue = onClose)
        } else {
            SignInForm(
                message = stringResource(purpose.message),
                isBusy = state == SyncSignInUiState.Busy || state == SyncSignInUiState.Restored,
                failure = (state as? SyncSignInUiState.Failed)?.failure,
                onSignIn = onSignIn,
                onClose = onClose,
                onOpenPrivacyPolicy = onOpenPrivacyPolicy,
            )
        }
    }
}

@Composable
private fun BackupOnContent(onContinue: () -> Unit) {
    Column {
        Text(
            text = stringResource(R.string.onboarding_sync_on_message),
            style = MaterialTheme.typography.bodyLarge,
        )
        SheetActions {
            TextButton(onClick = onContinue) { Text(stringResource(R.string.onboarding_sync_continue)) }
        }
    }
}

@Suppress("LongParameterList")
@Composable
private fun SignInForm(
    message: String,
    isBusy: Boolean,
    failure: SyncSignInFailure?,
    onSignIn: () -> Unit,
    onClose: () -> Unit,
    onOpenPrivacyPolicy: () -> Unit,
) {
    Column {
        Text(text = message, style = MaterialTheme.typography.bodyLarge)
        FailureText(failure)
        TextButton(onClick = onOpenPrivacyPolicy, modifier = Modifier.align(Alignment.End).padding(top = 8.dp)) {
            Text(stringResource(R.string.onboarding_sync_privacy))
        }
        SheetActions {
            TextButton(onClick = onClose) { Text(stringResource(R.string.onboarding_sync_later)) }
            TextButton(onClick = onSignIn, enabled = !isBusy) {
                Text(stringResource(R.string.onboarding_sync_sign_in))
                AnimatedVisibility(
                    visible = isBusy,
                    enter = fadeIn(tween(H2GoMotion.SHORT)) + expandHorizontally(tween(H2GoMotion.SHORT)),
                    exit = fadeOut(tween(H2GoMotion.SHORT)) + shrinkHorizontally(tween(H2GoMotion.SHORT)),
                ) {
                    H2GoLoadingIndicator.FallingDrops(modifier = Modifier.padding(start = 8.dp))
                }
            }
        }
    }
}

@Composable
private fun SheetActions(content: @Composable () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(top = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        content()
    }
}

@Composable
private fun FailureText(failure: SyncSignInFailure?) {
    AnimatedContent(
        targetState = failure,
        transitionSpec = { fadeIn(tween(H2GoMotion.SHORT)) togetherWith fadeOut(tween(H2GoMotion.SHORT)) },
        label = "failure",
    ) { shown ->
        if (shown != null) {
            Text(
                text = stringResource(shown.messageRes()),
                modifier = Modifier.fillMaxWidth().padding(top = 16.dp),
                color = MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.bodyMedium,
            )
        }
    }
}

private fun SyncSignInFailure.messageRes(): Int = when (this) {
    SyncSignInFailure.SignIn -> R.string.onboarding_sync_failure_sign_in
    SyncSignInFailure.NoAccount -> R.string.onboarding_sync_failure_no_account
    SyncSignInFailure.QuotaReached -> R.string.onboarding_sync_failure_quota
    SyncSignInFailure.Sync -> R.string.onboarding_sync_failure_sync
}

private class SyncSignInStateProvider : PreviewParameterProvider<SyncSignInUiState> {
    override val values = sequenceOf(
        SyncSignInUiState.SignedOut,
        SyncSignInUiState.Busy,
        SyncSignInUiState.Failed(SyncSignInFailure.Sync),
        SyncSignInUiState.BackupOn,
    )
}

@PreviewLightDark
@Composable
private fun SyncSignInContentPreview(
    @PreviewParameter(SyncSignInStateProvider::class) uiState: SyncSignInUiState,
) {
    H2GoTheme {
        Surface {
            SyncSignInContent(
                uiState = uiState,
                purpose = SyncSignInPurpose.Backup,
                onSignIn = {},
                onClose = {},
                onOpenPrivacyPolicy = {},
            )
        }
    }
}
