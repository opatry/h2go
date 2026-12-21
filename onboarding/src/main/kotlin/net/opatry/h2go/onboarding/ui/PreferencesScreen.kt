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
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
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
import androidx.compose.material3.Switch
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
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import net.opatry.h2go.designsystem.H2GoMotion
import net.opatry.h2go.designsystem.H2GoTheme
import net.opatry.h2go.designsystem.component.H2GoButton
import net.opatry.h2go.designsystem.component.H2GoLoadingIndicator
import net.opatry.h2go.designsystem.component.H2GoScaffold
import net.opatry.h2go.designsystem.component.H2GoSegmentedControl
import net.opatry.h2go.designsystem.component.ReminderFrequencySlider
import net.opatry.h2go.designsystem.component.VolumeStepper
import net.opatry.h2go.designsystem.component.VolumeUnitChoice
import net.opatry.h2go.designsystem.component.volumeText
import net.opatry.h2go.onboarding.R
import net.opatry.h2go.onboarding.presentation.PreferencesEvent
import net.opatry.h2go.onboarding.presentation.PreferencesUiState
import net.opatry.h2go.onboarding.presentation.PreferencesViewModel
import net.opatry.h2go.onboarding.presentation.previewPreferencesState
import net.opatry.h2go.onboarding.ui.PreferencesScreenTestTag.SAVE_BUTTON
import org.koin.androidx.compose.koinViewModel

private const val SAVING_INDICATOR_DELAY_MILLIS = 200

@VisibleForTesting
object PreferencesScreenTestTag {
    const val SAVE_BUTTON = "PREFERENCES_SAVE_BUTTON"
}

@Composable
fun PreferencesScreen(
    onNavigateToMain: () -> Unit,
    onRequestNotificationPermission: () -> Unit,
    viewModel: PreferencesViewModel = koinViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    var error by remember { mutableStateOf<PreferencesEvent.Error?>(null) }

    LaunchedEffect(Unit) {
        viewModel.loadPreferences()
    }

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

    PreferencesScreen(
        uiState = uiState,
        onVolumeUnitSelected = viewModel::updateVolumeUnit,
        onDailyTargetStepped = viewModel::stepDailyTarget,
        onGlassVolumeStepped = viewModel::stepGlassVolume,
        onRemindersChanged = { enabled ->
            viewModel.enableNotifications(enabled)
            if (enabled) onRequestNotificationPermission()
        },
        onReminderFrequencyChanged = viewModel::updateNotificationsFrequency,
        onSaveClicked = viewModel::savePreferences,
    )
}

@Suppress("LongParameterList")
@Composable
internal fun PreferencesScreen(
    uiState: PreferencesUiState,
    onVolumeUnitSelected: (VolumeUnitChoice) -> Unit,
    onDailyTargetStepped: (direction: Int) -> Unit,
    onGlassVolumeStepped: (direction: Int) -> Unit,
    onRemindersChanged: (Boolean) -> Unit,
    onReminderFrequencyChanged: (Int) -> Unit,
    onSaveClicked: () -> Unit,
) {
    when (uiState) {
        PreferencesUiState.Idle -> Unit
        is PreferencesUiState.Ready -> PreferencesForm(
            state = uiState,
            onVolumeUnitSelected = onVolumeUnitSelected,
            onDailyTargetStepped = onDailyTargetStepped,
            onGlassVolumeStepped = onGlassVolumeStepped,
            onRemindersChanged = onRemindersChanged,
            onReminderFrequencyChanged = onReminderFrequencyChanged,
            onSaveClicked = onSaveClicked,
        )
    }
}

@Suppress("LongParameterList")
@Composable
private fun PreferencesForm(
    state: PreferencesUiState.Ready,
    onVolumeUnitSelected: (VolumeUnitChoice) -> Unit,
    onDailyTargetStepped: (direction: Int) -> Unit,
    onGlassVolumeStepped: (direction: Int) -> Unit,
    onRemindersChanged: (Boolean) -> Unit,
    onReminderFrequencyChanged: (Int) -> Unit,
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
                        enter = fadeIn(tween(H2GoMotion.SHORT, delayMillis = SAVING_INDICATOR_DELAY_MILLIS)) +
                            expandHorizontally(tween(H2GoMotion.SHORT, delayMillis = SAVING_INDICATOR_DELAY_MILLIS)),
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
                text = stringResource(R.string.onboarding_preferences_title),
                style = MaterialTheme.typography.headlineMedium,
            )
            Spacer(modifier = Modifier.height(32.dp))

            Text(
                text = stringResource(R.string.onboarding_preferences_volume_unit_title),
                style = MaterialTheme.typography.titleMedium,
            )
            Spacer(modifier = Modifier.height(12.dp))
            VolumeUnitChoiceRow(
                selected = state.volumeUnit,
                onSelected = onVolumeUnitSelected,
            )

            Spacer(modifier = Modifier.height(32.dp))
            Text(
                text = stringResource(R.string.onboarding_preferences_daily_target_title),
                style = MaterialTheme.typography.titleMedium,
            )
            Spacer(modifier = Modifier.height(12.dp))
            VolumeStepper(
                valueText = volumeText(state.preferences.dailyTarget, state.isOunce),
                canDecrease = state.canDecreaseDailyTarget,
                canIncrease = state.canIncreaseDailyTarget,
                onDecrease = { onDailyTargetStepped(-1) },
                onIncrease = { onDailyTargetStepped(1) },
            )

            Spacer(modifier = Modifier.height(32.dp))
            Text(
                text = stringResource(R.string.onboarding_preferences_glass_volume_title),
                style = MaterialTheme.typography.titleMedium,
            )
            Spacer(modifier = Modifier.height(12.dp))
            VolumeStepper(
                valueText = volumeText(state.preferences.glassVolume, state.isOunce),
                canDecrease = state.canDecreaseGlassVolume,
                canIncrease = state.canIncreaseGlassVolume,
                onDecrease = { onGlassVolumeStepped(-1) },
                onIncrease = { onGlassVolumeStepped(1) },
            )

            Spacer(modifier = Modifier.height(32.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.onboarding_preferences_reminders_title),
                        style = MaterialTheme.typography.titleMedium,
                    )
                    if (!state.preferences.areNotificationsEnabled) {
                        Text(
                            text = stringResource(R.string.onboarding_preferences_reminders_later),
                            style = MaterialTheme.typography.bodyMedium,
                        )
                    }
                }
                Switch(
                    checked = state.preferences.areNotificationsEnabled,
                    onCheckedChange = onRemindersChanged,
                )
            }
            AnimatedVisibility(visible = state.preferences.areNotificationsEnabled) {
                ReminderFrequencySlider(
                    hours = state.reminderHours,
                    onHoursChanged = onReminderFrequencyChanged,
                    modifier = Modifier.padding(top = 8.dp),
                )
            }
        }
    }
}

@Composable
private fun VolumeUnitChoiceRow(
    selected: VolumeUnitChoice,
    onSelected: (VolumeUnitChoice) -> Unit,
) {
    H2GoSegmentedControl(
        options = VolumeUnitChoice.entries,
        selected = selected,
        onSelected = onSelected,
        labelOf = { stringResource(it.nameRes) },
        modifier = Modifier.fillMaxWidth(),
    )
}

@PreviewLightDark
@Composable
private fun PreferencesScreenPreview() {
    H2GoTheme {
        Surface {
            PreferencesScreen(
                uiState = previewPreferencesState(),
                onVolumeUnitSelected = {},
                onDailyTargetStepped = {},
                onGlassVolumeStepped = {},
                onRemindersChanged = {},
                onReminderFrequencyChanged = {},
                onSaveClicked = {},
            )
        }
    }
}
