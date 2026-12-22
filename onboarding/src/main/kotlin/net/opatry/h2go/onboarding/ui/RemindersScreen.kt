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
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.tooling.preview.PreviewParameterProvider
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import net.opatry.h2go.designsystem.H2GoMotion
import net.opatry.h2go.designsystem.H2GoTheme
import net.opatry.h2go.designsystem.component.H2GoButton
import net.opatry.h2go.designsystem.component.H2GoListGroup
import net.opatry.h2go.designsystem.component.H2GoLoadingIndicator
import net.opatry.h2go.designsystem.component.H2GoScaffold
import net.opatry.h2go.designsystem.component.H2GoSwitchItem
import net.opatry.h2go.designsystem.component.ReminderScheduleItem
import net.opatry.h2go.onboarding.R
import net.opatry.h2go.onboarding.presentation.PreferencesEvent
import net.opatry.h2go.onboarding.presentation.PreferencesUiState
import net.opatry.h2go.onboarding.presentation.PreferencesViewModel
import net.opatry.h2go.onboarding.presentation.previewPreferencesState
import net.opatry.h2go.onboarding.ui.RemindersScreenTestTag.SAVE_BUTTON

@VisibleForTesting
object RemindersScreenTestTag {
    const val SAVE_BUTTON = "REMINDERS_SAVE_BUTTON"
}

@Composable
fun RemindersScreen(
    onNavigateToMain: () -> Unit,
    onRequestNotificationPermission: () -> Unit,
    viewModel: PreferencesViewModel,
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    var error by remember { mutableStateOf<PreferencesEvent.Error?>(null) }

    LaunchedEffect(Unit) {
        viewModel.eventsFlow.collect { event ->
            when (event) {
                is PreferencesEvent.Error -> error = event
                PreferencesEvent.NavigateToMain -> onNavigateToMain()
            }
        }
    }

    error?.let { errorEvent ->
        AlertDialog(
            onDismissRequest = { error = null },
            title = { Text(text = stringResource(R.string.onboarding_error_title)) },
            text = { Text(text = errorEvent.message ?: stringResource(R.string.onboarding_error_unknown)) },
            confirmButton = {
                Button(onClick = { error = null }) {
                    Text(text = stringResource(android.R.string.ok))
                }
            },
        )
    }

    RemindersScreen(
        uiState = uiState,
        onRemindersChanged = { enabled ->
            viewModel.enableNotifications(enabled)
            if (enabled) onRequestNotificationPermission()
        },
        onReminderFrequencyChanged = viewModel::updateNotificationsFrequency,
        onReminderWindowChanged = viewModel::updateReminderWindow,
        onSaveClicked = viewModel::savePreferences,
    )
}

@Composable
internal fun RemindersScreen(
    uiState: PreferencesUiState,
    onRemindersChanged: (Boolean) -> Unit,
    onReminderFrequencyChanged: (Int) -> Unit,
    onReminderWindowChanged: (startHour: Int, endHour: Int) -> Unit,
    onSaveClicked: () -> Unit,
) {
    when (uiState) {
        PreferencesUiState.Idle -> Unit
        is PreferencesUiState.Ready -> RemindersForm(
            state = uiState,
            onRemindersChanged = onRemindersChanged,
            onReminderFrequencyChanged = onReminderFrequencyChanged,
            onReminderWindowChanged = onReminderWindowChanged,
            onSaveClicked = onSaveClicked,
        )
    }
}

@Composable
private fun RemindersForm(
    state: PreferencesUiState.Ready,
    onRemindersChanged: (Boolean) -> Unit,
    onReminderFrequencyChanged: (Int) -> Unit,
    onReminderWindowChanged: (startHour: Int, endHour: Int) -> Unit,
    onSaveClicked: () -> Unit,
) {
    H2GoScaffold(
        bottomAction = {
            H2GoButton(
                onClick = onSaveClicked,
                modifier = Modifier
                    .padding(horizontal = 24.dp)
                    .fillMaxWidth()
                    .testTag(SAVE_BUTTON),
                enabled = !state.isSaving,
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(text = stringResource(R.string.onboarding_preferences_start_button))
                    AnimatedVisibility(
                        visible = state.isSaving,
                        // a fast save must not flash the indicator
                        enter = fadeIn(tween(H2GoMotion.SHORT, delayMillis = H2GoMotion.INDICATOR_DELAY)) +
                            expandHorizontally(tween(H2GoMotion.SHORT, delayMillis = H2GoMotion.INDICATOR_DELAY)),
                        exit = fadeOut(tween(H2GoMotion.SHORT)) + shrinkHorizontally(tween(H2GoMotion.SHORT)),
                    ) {
                        H2GoLoadingIndicator.FallingDrops()
                    }
                }
            }
        },
    ) { bottomPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp)
                .padding(top = 16.dp, bottom = bottomPadding),
        ) {
            Text(
                text = stringResource(R.string.onboarding_reminders_title),
                style = MaterialTheme.typography.headlineMedium,
            )
            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = stringResource(R.string.onboarding_reminders_message),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            Spacer(modifier = Modifier.height(32.dp))
            ReminderRows(
                areRemindersEnabled = state.preferences.areNotificationsEnabled,
                reminderHours = state.reminderHours,
                reminderStartHour = state.preferences.reminderWindow.startHour,
                reminderEndHour = state.preferences.reminderWindow.endHour,
                onRemindersChanged = onRemindersChanged,
                onReminderFrequencyChanged = onReminderFrequencyChanged,
                onReminderWindowChanged = onReminderWindowChanged,
            )

            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = stringResource(R.string.onboarding_reminders_settings_note),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Suppress("LongParameterList")
@Composable
private fun ReminderRows(
    areRemindersEnabled: Boolean,
    reminderHours: Int,
    reminderStartHour: Int,
    reminderEndHour: Int,
    onRemindersChanged: (Boolean) -> Unit,
    onReminderFrequencyChanged: (Int) -> Unit,
    onReminderWindowChanged: (startHour: Int, endHour: Int) -> Unit,
) {
    H2GoListGroup {
        row { shapes ->
            H2GoSwitchItem(
                checked = areRemindersEnabled,
                onCheckedChange = onRemindersChanged,
                shapes = shapes,
                supportingContent = {
                    AnimatedVisibility(
                        visible = !areRemindersEnabled,
                        enter = fadeIn(tween(H2GoMotion.SHORT)) + expandVertically(tween(H2GoMotion.SHORT)),
                        exit = fadeOut(tween(H2GoMotion.SHORT)) + shrinkVertically(tween(H2GoMotion.SHORT)),
                    ) {
                        Text(text = stringResource(R.string.onboarding_preferences_reminders_later))
                    }
                },
            ) {
                Text(text = stringResource(R.string.onboarding_preferences_reminders_title))
            }
        }
        row(visible = areRemindersEnabled) { shapes ->
            ReminderScheduleItem(
                hours = reminderHours,
                onHoursChanged = onReminderFrequencyChanged,
                startHour = reminderStartHour,
                endHour = reminderEndHour,
                onWindowChanged = onReminderWindowChanged,
                shapes = shapes,
            )
        }
    }
}

private class RemindersUiStateProvider : PreviewParameterProvider<PreferencesUiState> {
    override val values: Sequence<PreferencesUiState> = sequenceOf(
        PreferencesUiState.Idle,
        previewPreferencesState(areRemindersEnabled = false),
        previewPreferencesState(areRemindersEnabled = true),
        previewPreferencesState(areRemindersEnabled = false).copy(isSaving = true),
    )
}

@PreviewLightDark
@Composable
private fun RemindersScreenPreview(
    @PreviewParameter(RemindersUiStateProvider::class) uiState: PreferencesUiState,
) {
    H2GoTheme {
        Surface {
            RemindersScreen(
                uiState = uiState,
                onRemindersChanged = {},
                onReminderFrequencyChanged = {},
                onReminderWindowChanged = { _, _ -> },
                onSaveClicked = {},
            )
        }
    }
}
