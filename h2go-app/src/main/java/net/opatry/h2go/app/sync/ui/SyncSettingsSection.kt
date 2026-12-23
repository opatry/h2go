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

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.tooling.preview.PreviewParameterProvider
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.datetime.TimeZone
import net.opatry.h2go.R
import net.opatry.h2go.app.platform.GoogleIdTokenProvider
import net.opatry.h2go.app.sync.presentation.SyncAge
import net.opatry.h2go.app.sync.presentation.SyncSettingsFailure
import net.opatry.h2go.app.sync.presentation.SyncSettingsUiState
import net.opatry.h2go.app.sync.presentation.SyncSettingsViewModel
import net.opatry.h2go.designsystem.H2GoMotion
import net.opatry.h2go.designsystem.H2GoTheme
import net.opatry.h2go.designsystem.component.H2GoBottomSheet
import net.opatry.h2go.designsystem.component.H2GoListGroup
import net.opatry.h2go.designsystem.component.h2goListItemColors
import net.opatry.h2go.diagnostics.AppLogger
import net.opatry.lucideicons.LogOut
import net.opatry.lucideicons.LucideIcons
import net.opatry.lucideicons.RefreshCw
import net.opatry.lucideicons.Trash2
import org.koin.androidx.compose.koinViewModel
import org.koin.compose.koinInject
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.util.Date
import kotlin.time.Clock
import kotlin.time.Instant

/** The sync part of the Settings screen: one summary row, with the details and the sign-out in a bottom sheet. */
@Composable
fun SyncSettingsSection(viewModel: SyncSettingsViewModel = koinViewModel()) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val tokenProvider: GoogleIdTokenProvider = koinInject()
    val logger: AppLogger = koinInject()

    LaunchedEffect(Unit) {
        viewModel.loadSyncStatus()
    }

    SyncSettingsContent(
        uiState = uiState,
        onSignIn = {
            logger.event("sync_sign_in_tapped")
            viewModel.signIn({ tokenProvider.requestIdToken(context) })
        },
        onConfirmAccountChange = {
            viewModel.signIn({ tokenProvider.requestIdToken(context) }, confirmAccountChange = true)
        },
        onDismissAccountChange = viewModel::dismissAccountChange,
        onSignOut = viewModel::signOut,
        onSyncNow = viewModel::syncNow,
        onDeleteSyncedData = viewModel::deleteSyncedData,
        onDetailsRequest = { logger.event("sync_details_requested", mapOf("signed_in" to "true")) },
        onDetailsShow = { logger.event("sync_details_shown") },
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
    onDetailsRequest: () -> Unit,
    onDetailsShow: () -> Unit,
) {
    var isDetailsOpen by rememberSaveable { mutableStateOf(false) }
    var isDeleteAsked by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(isDetailsOpen) {
        if (isDetailsOpen) onDetailsShow()
    }
    // Relative times ("il y a 1 minute") go stale on their own: the clock is read again while the screen is shown.
    var now by remember { mutableStateOf(Clock.System.now()) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(AGE_REFRESH_MILLIS)
            now = Clock.System.now()
        }
    }
    val ready = uiState as? SyncSettingsUiState.Ready ?: return

    H2GoListGroup(title = stringResource(R.string.sync_title)) {
        row { shapes ->
            SummaryItem(
                ready = ready,
                shapes = shapes,
                onSignIn = onSignIn,
                now = now,
                onOpenDetails = {
                    onDetailsRequest()
                    now = Clock.System.now()
                    isDetailsOpen = true
                },
                onSyncNow = onSyncNow,
            )
        }
    }
    FailureMessage(failure = ready.failure, isBusy = ready.isBusy, onSignIn = onSignIn)

    if (isDetailsOpen && ready.signedInAs != null) {
        H2GoBottomSheet(
            title = stringResource(R.string.sync_title),
            onDismiss = { isDetailsOpen = false },
        ) { close ->
            DetailsContent(
                ready = ready,
                now = now,
                onSignOut = {
                    close()
                    // The sheet leaves the composition as soon as the account is gone, before it reports being dismissed.
                    isDetailsOpen = false
                    onSignOut()
                },
                onDeleteSyncedData = {
                    close()
                    isDeleteAsked = true
                },
            )
        }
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

@Suppress("LongParameterList")
@Composable
private fun SummaryItem(
    ready: SyncSettingsUiState.Ready,
    shapes: ListItemShapes,
    now: Instant,
    onSignIn: () -> Unit,
    onOpenDetails: () -> Unit,
    onSyncNow: () -> Unit,
) {
    val signedInAs = ready.signedInAs
    if (signedInAs == null) {
        ListItem(
            onClick = onSignIn,
            enabled = !ready.isBusy,
            shapes = shapes,
            colors = h2goListItemColors(),
            leadingContent = { Icon(imageVector = ready.indicator.icon(), contentDescription = null) },
        ) {
            Text(text = stringResource(R.string.sync_sign_in))
        }
    } else {
        ListItem(
            onClick = onOpenDetails,
            shapes = shapes,
            colors = h2goListItemColors(),
            leadingContent = { Icon(imageVector = ready.indicator.icon(), contentDescription = null) },
            supportingContent = {
                Text(
                    text = stringResource(
                        R.string.sync_status_line,
                        stringResource(ready.indicator.label()),
                        syncAgeText(ready.lastSyncedAt, now),
                    ),
                )
            },
            trailingContent = {
                IconButton(onClick = onSyncNow) {
                    SpinningIcon(spinning = ready.isSyncing, contentDescription = stringResource(R.string.sync_now))
                }
            },
        ) {
            Text(text = signedInAs)
        }
    }
}

@Composable
private fun DetailsContent(
    ready: SyncSettingsUiState.Ready,
    now: Instant,
    onSignOut: () -> Unit,
    onDeleteSyncedData: () -> Unit,
) {
    Column(modifier = Modifier.padding(horizontal = 24.dp, vertical = 8.dp)) {
        Text(
            text = stringResource(ready.indicator.label()),
            style = MaterialTheme.typography.titleMedium,
        )
        Text(
            text = syncAgeText(ready.lastSyncedAt, now),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
    H2GoListGroup {
        row { shapes ->
            ListItem(
                onClick = onSignOut,
                enabled = !ready.isBusy,
                shapes = shapes,
                colors = h2goListItemColors(),
                leadingContent = { Icon(imageVector = LucideIcons.LogOut, contentDescription = null) },
            ) {
                Text(text = stringResource(R.string.sync_sign_out))
            }
        }
        row { shapes ->
            ListItem(
                onClick = onDeleteSyncedData,
                enabled = !ready.isBusy,
                shapes = shapes,
                colors = h2goListItemColors(destructive = true),
                leadingContent = { Icon(imageVector = LucideIcons.Trash2, contentDescription = null) },
            ) {
                Text(text = stringResource(R.string.sync_delete))
            }
        }
    }
}

@Composable
private fun syncAgeText(lastSyncedAt: Instant?, now: Instant): String {
    val age = SyncAge.between(lastSyncedAt, now, TimeZone.currentSystemDefault())
    return when (age) {
        SyncAge.Never -> stringResource(R.string.sync_ago_never)
        SyncAge.JustNow -> stringResource(R.string.sync_ago_just_now)
        is SyncAge.Minutes -> pluralStringResource(R.plurals.sync_ago_minutes, age.count, age.count)
        is SyncAge.Hours -> pluralStringResource(R.plurals.sync_ago_hours, age.count, age.count)
        SyncAge.Yesterday -> stringResource(R.string.sync_ago_yesterday)
        is SyncAge.Days -> pluralStringResource(R.plurals.sync_ago_days, age.count, age.count)
        is SyncAge.Date -> java.time.LocalDate.parse(age.date.toString())
            .format(DateTimeFormatter.ofLocalizedDate(FormatStyle.LONG))
    }
}

@Composable
private fun SpinningIcon(spinning: Boolean, contentDescription: String) {
    val rotation = remember { Animatable(0f) }
    val isSpinning by rememberUpdatedState(spinning)
    LaunchedEffect(Unit) {
        while (true) {
            snapshotFlow { isSpinning }.first { it }
            do {
                rotation.animateTo(
                    targetValue = rotation.value + FULL_TURN,
                    animationSpec = tween(durationMillis = H2GoMotion.SPIN, easing = LinearEasing),
                )
            } while (isSpinning)
            rotation.snapTo(0f)
        }
    }
    Icon(
        imageVector = LucideIcons.RefreshCw,
        contentDescription = contentDescription,
        modifier = Modifier.rotate(rotation.value),
    )
}

private const val FULL_TURN = 360f

@Composable
private fun FailureMessage(failure: SyncSettingsFailure?, isBusy: Boolean, onSignIn: () -> Unit) {
    AnimatedContent(
        targetState = failure,
        transitionSpec = { fadeIn(tween(H2GoMotion.SHORT)) togetherWith fadeOut(tween(H2GoMotion.SHORT)) },
        label = "sync failure",
    ) { shown ->
        Column(modifier = Modifier.fillMaxWidth()) {
            if (shown != null) {
                Text(
                    text = stringResource(shown.messageRes()),
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                )
            }
            if (shown == SyncSettingsFailure.AccessLost) {
                TextButton(onClick = onSignIn, enabled = !isBusy) {
                    Text(stringResource(R.string.sync_sign_in_again))
                }
            }
        }
    }
}

private fun SyncSettingsFailure.messageRes(): Int = when (this) {
    SyncSettingsFailure.SignIn -> R.string.sync_failure_sign_in
    SyncSettingsFailure.NoAccount -> R.string.sync_failure_no_account
    SyncSettingsFailure.Offline -> R.string.sync_failure_offline
    SyncSettingsFailure.AccessLost -> R.string.sync_failure_access_lost
    SyncSettingsFailure.QuotaReached -> R.string.sync_failure_quota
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
            failure = SyncSettingsFailure.Offline,
        ),
        SyncSettingsUiState.Ready(
            signedInAs = "user@example.com",
            lastSyncedAt = Instant.fromEpochMilliseconds(PREVIEW_SYNC_TIME),
            failure = SyncSettingsFailure.AccessLost,
        ),
        SyncSettingsUiState.Ready(
            signedInAs = "user@example.com",
            lastSyncedAt = Instant.fromEpochMilliseconds(PREVIEW_SYNC_TIME),
            failure = SyncSettingsFailure.QuotaReached,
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
        Column {
            SyncSettingsContent(
                uiState = uiState,
                onSignIn = {},
                onConfirmAccountChange = {},
                onDismissAccountChange = {},
                onSignOut = {},
                onSyncNow = {},
                onDeleteSyncedData = {},
                onDetailsRequest = {},
                onDetailsShow = {},
            )
        }
    }
}

private const val AGE_REFRESH_MILLIS = 60_000L
