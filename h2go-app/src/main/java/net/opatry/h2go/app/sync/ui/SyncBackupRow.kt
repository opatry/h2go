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
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.tooling.preview.PreviewParameterProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import net.opatry.h2go.R
import net.opatry.h2go.app.sync.presentation.SyncSignInUiState
import net.opatry.h2go.app.sync.presentation.SyncSignInViewModel
import net.opatry.h2go.designsystem.H2GoMotion
import net.opatry.h2go.designsystem.H2GoTheme
import net.opatry.h2go.designsystem.component.H2GoListGroup
import net.opatry.h2go.designsystem.component.h2goListItemColors
import net.opatry.lucideicons.ChevronRight
import net.opatry.lucideicons.CloudCheck
import net.opatry.lucideicons.CloudUpload
import net.opatry.lucideicons.LucideIcons
import org.koin.androidx.compose.koinViewModel

/** The optional row of the preferences step: it opens the sign-in sheet, and tells once the backup is on. */
@Composable
fun SyncBackupRow(
    onDataRestored: () -> Unit,
    onOpenPrivacyPolicy: () -> Unit,
    viewModel: SyncSignInViewModel = koinViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    var isSheetOpen by rememberSaveable { mutableStateOf(false) }

    SyncBackupRowContent(uiState = uiState, onClick = { isSheetOpen = true })
    SyncSignInSheet(
        isOpen = isSheetOpen,
        purpose = SyncSignInPurpose.Backup,
        onDismiss = { isSheetOpen = false },
        onDataRestored = onDataRestored,
        // The row behind the sheet tells it already.
        onBackupTurnedOn = {},
        onOpenPrivacyPolicy = onOpenPrivacyPolicy,
        viewModel = viewModel,
    )
}

@Composable
internal fun SyncBackupRowContent(uiState: SyncSignInUiState, onClick: () -> Unit) {
    // Nothing until the account is known, so that the row does not open with a change.
    if (uiState == SyncSignInUiState.Loading) return
    AnimatedContent(
        targetState = uiState == SyncSignInUiState.BackupOn,
        transitionSpec = { fadeIn(tween(H2GoMotion.SHORT)) togetherWith fadeOut(tween(H2GoMotion.SHORT)) },
        label = "backup",
    ) { isOn ->
        if (isOn) {
            BackupItem(icon = LucideIcons.CloudCheck, title = R.string.onboarding_sync_on_title, onClick = onClick)
        } else {
            BackupItem(
                icon = LucideIcons.CloudUpload,
                title = R.string.onboarding_sync_row_title,
                onClick = onClick,
                supportingContent = { Text(text = stringResource(R.string.onboarding_sync_row_description)) },
            )
        }
    }
}

@Composable
private fun BackupItem(
    icon: ImageVector,
    @StringRes title: Int,
    onClick: () -> Unit,
    supportingContent: (@Composable () -> Unit)? = null,
) {
    H2GoListGroup {
        row { shapes ->
            ListItem(
                onClick = onClick,
                shapes = shapes,
                colors = h2goListItemColors(),
                verticalAlignment = Alignment.CenterVertically,
                leadingContent = { Icon(imageVector = icon, contentDescription = null) },
                trailingContent = { Icon(imageVector = LucideIcons.ChevronRight, contentDescription = null) },
                supportingContent = supportingContent,
            ) {
                Text(text = stringResource(title))
            }
        }
    }
}

private class SyncBackupRowStateProvider : PreviewParameterProvider<SyncSignInUiState> {
    override val values = sequenceOf(SyncSignInUiState.SignedOut, SyncSignInUiState.BackupOn)
}

@PreviewLightDark
@Composable
private fun SyncBackupRowPreview(
    @PreviewParameter(SyncBackupRowStateProvider::class) uiState: SyncSignInUiState,
) {
    H2GoTheme {
        Surface {
            SyncBackupRowContent(uiState = uiState, onClick = {})
        }
    }
}
