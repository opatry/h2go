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
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.tooling.preview.PreviewParameterProvider
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import net.opatry.h2go.R
import net.opatry.h2go.app.sync.presentation.RestoreRecapUiState
import net.opatry.h2go.app.sync.presentation.RestoreRecapViewModel
import net.opatry.h2go.app.sync.presentation.RestoredReminders
import net.opatry.h2go.designsystem.H2GoTheme
import net.opatry.h2go.designsystem.component.reminderScheduleText
import net.opatry.h2go.designsystem.component.volumeText
import org.koin.androidx.compose.koinViewModel

/**
 * Shows the restored preferences once, over Today. Settings is one tap away.
 * Closing it asks for the notification permission when the restored reminders need it.
 */
@Composable
fun RestoreRecapDialog(
    onOpenSettings: () -> Unit,
    onRequestNotificationPermission: () -> Unit,
    viewModel: RestoreRecapViewModel = koinViewModel(),
) {
    LaunchedEffect(viewModel) {
        viewModel.loadRestoreRecap()
    }
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val shown = uiState as? RestoreRecapUiState.Shown ?: return
    val dismiss = {
        viewModel.dismiss()
        if (shown.reminders?.isPermissionMissing == true) onRequestNotificationPermission()
    }
    RestoreRecapContent(
        state = shown,
        onDismiss = dismiss,
        onOpenSettings = {
            dismiss()
            onOpenSettings()
        },
    )
}

@Composable
internal fun RestoreRecapContent(
    state: RestoreRecapUiState.Shown,
    onDismiss: () -> Unit,
    onOpenSettings: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.restore_recap_title)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = stringResource(R.string.restore_recap_message),
                    modifier = Modifier.padding(bottom = 8.dp),
                )
                RecapItem(R.string.restore_recap_target, volumeText(state.dailyTarget, state.isOunce))
                RecapItem(R.string.restore_recap_glass, volumeText(state.glassVolume, state.isOunce))
                state.reminders?.let { reminders ->
                    val schedule = reminderScheduleText(reminders.hours, reminders.startHour, reminders.endHour)
                    // The schedule starts a sentence elsewhere, here it follows a colon.
                    RecapItem(R.string.restore_recap_reminders, schedule.replaceFirstChar(Char::lowercase))
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.restore_recap_dismiss)) }
        },
        dismissButton = {
            TextButton(onClick = onOpenSettings) { Text(stringResource(R.string.restore_recap_settings)) }
        },
    )
}

@Composable
private fun RecapItem(@StringRes label: Int, value: String) {
    val text = stringResource(label, value)
    val valueStart = text.lastIndexOf(value)
    val emphasis = SpanStyle(color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.Bold)
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(text = "•", modifier = Modifier.clearAndSetSemantics {})
        Text(
            text = buildAnnotatedString {
                append(text)
                addStyle(emphasis, start = valueStart, end = valueStart + value.length)
            },
        )
    }
}

private class RestoreRecapPreviewProvider : PreviewParameterProvider<RestoreRecapUiState.Shown> {
    private val withoutReminders = RestoreRecapUiState.Shown(dailyTarget = 2000, glassVolume = 250, isOunce = false)

    override val values = sequenceOf(
        withoutReminders,
        withoutReminders.copy(reminders = RestoredReminders(hours = 2, startHour = 8, endHour = 22)),
    )
}

@PreviewLightDark
@Composable
private fun RestoreRecapContentPreview(
    @PreviewParameter(RestoreRecapPreviewProvider::class) state: RestoreRecapUiState.Shown,
) {
    H2GoTheme {
        RestoreRecapContent(
            state = state,
            onDismiss = {},
            onOpenSettings = {},
        )
    }
}
