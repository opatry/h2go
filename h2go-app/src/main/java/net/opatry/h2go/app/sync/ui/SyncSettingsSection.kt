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

import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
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
import net.opatry.h2go.app.sync.presentation.SyncSettingsFailure
import net.opatry.h2go.app.sync.presentation.SyncSettingsUiState
import net.opatry.h2go.app.sync.presentation.SyncSettingsViewModel
import net.opatry.h2go.designsystem.H2GoTheme
import net.opatry.h2go.designsystem.component.H2GoListGroup
import net.opatry.h2go.designsystem.component.h2goListItemColors
import org.koin.androidx.compose.koinViewModel
import org.koin.compose.koinInject
import java.text.DateFormat
import java.util.Date
import kotlin.time.Instant

/** The sync part of the Settings screen: its state, then sign in or out, sync now, and delete the synced data. */
@Composable
fun SyncSettingsSection(viewModel: SyncSettingsViewModel = koinViewModel()) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val tokenProvider: GoogleIdTokenProvider = koinInject()

    LaunchedEffect(Unit) {
        viewModel.loadSyncStatus()
    }

    SyncSettingsContent(
        uiState = uiState,
        onSignIn = { viewModel.signIn({ tokenProvider.requestIdToken(context) }) },
        onConfirmAccountChange = {
            viewModel.signIn({ tokenProvider.requestIdToken(context) }, confirmAccountChange = true)
        },
        onDismissAccountChange = viewModel::dismissAccountChange,
        onSignOut = viewModel::signOut,
        onSyncNow = viewModel::syncNow,
        onDeleteSyncedData = viewModel::deleteSyncedData,
    )
}

@Suppress("LongParameterList")
@Composable
internal fun SyncSettingsContent(
    uiState: SyncSettingsUiState,
    onSignIn: () -> Unit,
    onConfirmAccountChange: () -> Unit,
    onDismissAccountChange: () -> Unit,
    onSignOut: () -> Unit,
    onSyncNow: () -> Unit,
    onDeleteSyncedData: () -> Unit,
) {
    var isDeleteAsked by rememberSaveable { mutableStateOf(false) }
    val ready = uiState as? SyncSettingsUiState.Ready ?: return
    val isSignedIn = ready.signedInAs != null

    H2GoListGroup(title = stringResource(R.string.sync_title)) {
        row { shapes ->
            StatusItem(
                ready = ready,
                shapes = shapes,
                onSignIn = onSignIn,
                onSignOut = onSignOut,
            )
        }
        row(visible = isSignedIn) { shapes ->
            ActionItem(
                title = stringResource(R.string.sync_now),
                enabled = !ready.isBusy,
                shapes = shapes,
                onClick = onSyncNow,
            )
        }
        row(visible = isSignedIn) { shapes ->
            ActionItem(
                title = stringResource(R.string.sync_delete),
                enabled = !ready.isBusy,
                shapes = shapes,
                onClick = { isDeleteAsked = true },
            )
        }
    }
    ready.failure?.let { failure ->
        Text(
            text = stringResource(failure.messageRes()),
            color = MaterialTheme.colorScheme.error,
            style = MaterialTheme.typography.bodySmall,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
        )
    }

    if (ready.isAccountChangePending) {
        AlertDialog(
            onDismissRequest = onDismissAccountChange,
            title = { Text(stringResource(R.string.sync_switch_title)) },
            text = { Text(stringResource(R.string.sync_switch_message)) },
            confirmButton = {
                TextButton(onClick = onConfirmAccountChange) { Text(stringResource(R.string.sync_switch_confirm)) }
            },
            dismissButton = {
                TextButton(onClick = onDismissAccountChange) { Text(stringResource(R.string.sync_cancel)) }
            },
        )
    }

    if (isDeleteAsked) {
        AlertDialog(
            onDismissRequest = { isDeleteAsked = false },
            title = { Text(stringResource(R.string.sync_delete_title)) },
            text = { Text(stringResource(R.string.sync_delete_message)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        isDeleteAsked = false
                        onDeleteSyncedData()
                    },
                ) { Text(stringResource(R.string.sync_delete_confirm)) }
            },
            dismissButton = {
                TextButton(onClick = { isDeleteAsked = false }) { Text(stringResource(R.string.sync_cancel)) }
            },
        )
    }
}

@Composable
private fun StatusItem(
    ready: SyncSettingsUiState.Ready,
    shapes: ListItemShapes,
    onSignIn: () -> Unit,
    onSignOut: () -> Unit,
) {
    val isSignedIn = ready.signedInAs != null
    ListItem(
        onClick = { if (!isSignedIn) onSignIn() },
        enabled = !ready.isBusy,
        shapes = shapes,
        colors = h2goListItemColors(),
        leadingContent = {
            Icon(imageVector = ready.indicator.icon(), contentDescription = null)
        },
        supportingContent = {
            Text(text = supportingText(ready))
        },
        trailingContent = {
            if (isSignedIn) {
                TextButton(onClick = onSignOut, enabled = !ready.isBusy) {
                    Text(stringResource(R.string.sync_sign_out))
                }
            } else {
                TextButton(onClick = onSignIn, enabled = !ready.isBusy) {
                    Text(stringResource(R.string.sync_sign_in))
                }
            }
        },
    ) {
        Text(text = stringResource(ready.indicator.label()))
    }
}

@Composable
private fun supportingText(ready: SyncSettingsUiState.Ready): String = when (ready.signedInAs) {
    null -> stringResource(R.string.sync_not_connected_detail)
    else -> listOf(
        stringResource(R.string.sync_signed_in_as, ready.signedInAs),
        lastSyncedText(ready.lastSyncedAt),
    ).joinToString(separator = " · ")
}

@Composable
private fun ActionItem(
    title: String,
    enabled: Boolean,
    shapes: ListItemShapes,
    onClick: () -> Unit,
) {
    ListItem(
        onClick = onClick,
        enabled = enabled,
        shapes = shapes,
        colors = h2goListItemColors(),
    ) {
        Text(text = title)
    }
}

@Composable
private fun lastSyncedText(lastSyncedAt: Instant?): String = lastSyncedAt?.let {
    stringResource(R.string.sync_last_synced, formatSyncTime(it))
} ?: stringResource(R.string.sync_never)

private fun formatSyncTime(at: Instant): String =
    DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.SHORT).format(Date(at.toEpochMilliseconds()))

private fun SyncSettingsFailure.messageRes(): Int = when (this) {
    SyncSettingsFailure.SignIn -> R.string.sync_failure_sign_in
    SyncSettingsFailure.NoAccount -> R.string.sync_failure_no_account
    SyncSettingsFailure.Sync -> R.string.sync_failure_sync
    SyncSettingsFailure.Delete -> R.string.sync_failure_delete
}

private class SyncSettingsStateProvider : PreviewParameterProvider<SyncSettingsUiState> {
    override val values = sequenceOf(
        SyncSettingsUiState.Ready(signedInAs = null, lastSyncedAt = null),
        SyncSettingsUiState.Ready(
            signedInAs = "user@example.com",
            lastSyncedAt = Instant.fromEpochMilliseconds(PREVIEW_SYNC_TIME),
        ),
        SyncSettingsUiState.Ready(
            signedInAs = "user@example.com",
            lastSyncedAt = Instant.fromEpochMilliseconds(PREVIEW_SYNC_TIME),
            pendingCount = 2,
        ),
        SyncSettingsUiState.Ready(
            signedInAs = "user@example.com",
            lastSyncedAt = Instant.fromEpochMilliseconds(PREVIEW_SYNC_TIME),
            failure = SyncSettingsFailure.Sync,
        ),
    )
}

private const val PREVIEW_SYNC_TIME = 1_700_000_000_000L

@PreviewLightDark
@Composable
private fun SyncSettingsContentPreview(
    @PreviewParameter(SyncSettingsStateProvider::class) uiState: SyncSettingsUiState,
) {
    H2GoTheme {
        SyncSettingsContent(
            uiState = uiState,
            onSignIn = {},
            onConfirmAccountChange = {},
            onDismissAccountChange = {},
            onSignOut = {},
            onSyncNow = {},
            onDeleteSyncedData = {},
        )
    }
}
