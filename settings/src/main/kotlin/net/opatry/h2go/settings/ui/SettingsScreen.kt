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

@file:Suppress("TooManyFunctions")

package net.opatry.h2go.settings.ui

import androidx.annotation.VisibleForTesting
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.Crossfade
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.tooling.preview.PreviewParameterProvider
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.launch
import net.opatry.h2go.designsystem.H2GoMotion
import net.opatry.h2go.designsystem.H2GoTheme
import net.opatry.h2go.designsystem.component.H2GoBottomSheet
import net.opatry.h2go.designsystem.component.H2GoListGroup
import net.opatry.h2go.designsystem.component.H2GoScaffold
import net.opatry.h2go.designsystem.component.H2GoSegmentedControl
import net.opatry.h2go.designsystem.component.H2GoStateContent
import net.opatry.h2go.designsystem.component.H2GoSwitchItem
import net.opatry.h2go.designsystem.component.H2GoTopBar
import net.opatry.h2go.designsystem.component.ReminderScheduleSection
import net.opatry.h2go.designsystem.component.VeryHighGoalAdvice
import net.opatry.h2go.designsystem.component.VolumeStepper
import net.opatry.h2go.designsystem.component.VolumeUnitChoice
import net.opatry.h2go.designsystem.component.h2goListItemColors
import net.opatry.h2go.designsystem.component.reminderScheduleText
import net.opatry.h2go.designsystem.component.volumeText
import net.opatry.h2go.settings.R
import net.opatry.h2go.settings.presentation.SettingsEvent
import net.opatry.h2go.settings.presentation.SettingsUiState
import net.opatry.h2go.settings.presentation.SettingsViewModel
import net.opatry.h2go.settings.presentation.ThemeChoice
import net.opatry.h2go.settings.presentation.previewSettingsState
import net.opatry.h2go.settings.ui.SettingsScreenTestTag.REMINDERS_SWITCH
import net.opatry.lucideicons.BellOff
import net.opatry.lucideicons.BellRing
import net.opatry.lucideicons.ChevronRight
import net.opatry.lucideicons.Clock
import net.opatry.lucideicons.Copy
import net.opatry.lucideicons.Copyright
import net.opatry.lucideicons.ExternalLink
import net.opatry.lucideicons.GlassWater
import net.opatry.lucideicons.Grid2x2Plus
import net.opatry.lucideicons.Info
import net.opatry.lucideicons.LucideIcons
import net.opatry.lucideicons.Monitor
import net.opatry.lucideicons.Moon
import net.opatry.lucideicons.Ruler
import net.opatry.lucideicons.Shield
import net.opatry.lucideicons.Star
import net.opatry.lucideicons.Sun
import net.opatry.lucideicons.Target
import org.koin.androidx.compose.koinViewModel

@VisibleForTesting
object SettingsScreenTestTag {
    const val REMINDERS_SWITCH = "SETTINGS_REMINDERS_SWITCH"
}

@Suppress("LongParameterList")
@Composable
fun SettingsScreen(
    appVersion: String,
    onBack: () -> Unit,
    onOpenCredits: () -> Unit,
    onOpenPrivacyPolicy: () -> Unit,
    onOpenStoreListing: () -> Unit,
    onRequestNotificationPermission: () -> Unit,
    onOpenNotificationSettings: () -> Unit,
    onCopyText: (String) -> Unit,
    developerSection: DeveloperSection? = null,
    syncSection: (@Composable () -> Unit)? = null,
    viewModel: SettingsViewModel = koinViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    LaunchedEffect(Unit) {
        viewModel.loadSettings()
    }
    LifecycleResumeEffect(Unit) {
        viewModel.refreshNotificationPermission()
        viewModel.refreshWidgetStatus()
        onPauseOrDispose {}
    }

    val snackbarHostState = remember { SnackbarHostState() }
    val widgetAddedMessage = stringResource(R.string.settings_widget_added)
    LaunchedEffect(viewModel) {
        viewModel.events.collect { event ->
            when (event) {
                SettingsEvent.WidgetAdded -> snackbarHostState.showSnackbar(widgetAddedMessage)
            }
        }
    }

    SettingsScreen(
        uiState = uiState,
        appVersion = appVersion,
        onBack = onBack,
        onAddWidget = viewModel::addWidget,
        snackbarHostState = snackbarHostState,
        onDailyTargetStepped = viewModel::stepDailyTarget,
        onGlassVolumeStepped = viewModel::stepGlassVolume,
        onVolumeUnitSelected = viewModel::updateVolumeUnit,
        onRemindersChanged = { enabled ->
            viewModel.enableReminders(enabled)
            if (enabled) onRequestNotificationPermission()
        },
        onReminderFrequencyChanged = viewModel::updateReminderFrequency,
        onReminderWindowChanged = viewModel::updateReminderWindow,
        onThemeSelected = viewModel::updateThemeMode,
        onOpenCredits = onOpenCredits,
        onOpenPrivacyPolicy = onOpenPrivacyPolicy,
        onOpenStoreListing = onOpenStoreListing,
        onOpenNotificationSettings = onOpenNotificationSettings,
        onCopyText = onCopyText,
        developerSection = developerSection,
        syncSection = syncSection,
    )
}

@Suppress("LongParameterList")
@Composable
internal fun SettingsScreen(
    uiState: SettingsUiState,
    appVersion: String,
    onBack: () -> Unit,
    onDailyTargetStepped: (direction: Int) -> Unit,
    onGlassVolumeStepped: (direction: Int) -> Unit,
    onVolumeUnitSelected: (VolumeUnitChoice) -> Unit,
    onRemindersChanged: (Boolean) -> Unit,
    onReminderFrequencyChanged: (Int) -> Unit,
    onReminderWindowChanged: (startHour: Int, endHour: Int) -> Unit,
    onThemeSelected: (ThemeChoice) -> Unit,
    onOpenCredits: () -> Unit,
    onOpenPrivacyPolicy: () -> Unit,
    onOpenStoreListing: () -> Unit,
    onOpenNotificationSettings: () -> Unit,
    onCopyText: (String) -> Unit,
    developerSection: DeveloperSection? = null,
    syncSection: (@Composable () -> Unit)? = null,
    onAddWidget: () -> Unit = {},
    snackbarHostState: SnackbarHostState = remember { SnackbarHostState() },
) {
    val scope = rememberCoroutineScope()
    val copiedMessage = stringResource(R.string.settings_version_copied)
    var sheet by rememberSaveable { mutableStateOf<SettingsSheet?>(null) }
    val ready = uiState as? SettingsUiState.Ready
    val scrollState = rememberScrollState()
    val topBarLifted by remember { derivedStateOf { scrollState.value > 0 } }

    H2GoScaffold(
        topBar = {
            H2GoTopBar(
                title = stringResource(R.string.settings_title),
                lifted = topBarLifted,
                onBack = onBack,
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
    ) { bottomPadding ->
        H2GoStateContent(state = uiState, modifier = Modifier.fillMaxSize()) { state ->
            when (state) {
                SettingsUiState.Idle -> Box(modifier = Modifier.fillMaxSize())
                is SettingsUiState.Ready -> SettingsContent(
                    bottomPadding = bottomPadding,
                    scrollState = scrollState,
                    ready = state,
                    appVersion = appVersion,
                    onShowSheet = { sheet = it },
                    onCopyVersion = {
                        onCopyText(appVersion)
                        scope.launch { snackbarHostState.showSnackbar(copiedMessage) }
                    },
                    onRemindersChanged = onRemindersChanged,
                    onAddWidget = onAddWidget,
                    onOpenCredits = onOpenCredits,
                    onOpenPrivacyPolicy = onOpenPrivacyPolicy,
                    onOpenStoreListing = onOpenStoreListing,
                    onOpenNotificationSettings = onOpenNotificationSettings,
                    developerSection = developerSection,
                    syncSection = syncSection,
                )
            }
        }
    }

    if (ready != null) {
        SettingsSheetHost(
            sheet = sheet,
            ready = ready,
            onDismiss = { sheet = null },
            onDailyTargetStepped = onDailyTargetStepped,
            onGlassVolumeStepped = onGlassVolumeStepped,
            onVolumeUnitSelected = onVolumeUnitSelected,
            onReminderFrequencyChanged = onReminderFrequencyChanged,
            onReminderWindowChanged = onReminderWindowChanged,
            onThemeSelected = onThemeSelected,
        )
    }
}

private enum class SettingsSheet {
    DailyTarget,
    GlassVolume,
    VolumeUnit,
    Reminders,
    Theme,
}

@Suppress("LongParameterList")
@Composable
private fun SettingsContent(
    bottomPadding: Dp,
    ready: SettingsUiState.Ready,
    scrollState: ScrollState,
    appVersion: String,
    onShowSheet: (SettingsSheet) -> Unit,
    onCopyVersion: () -> Unit,
    onRemindersChanged: (Boolean) -> Unit,
    onAddWidget: () -> Unit,
    onOpenCredits: () -> Unit,
    onOpenPrivacyPolicy: () -> Unit,
    onOpenStoreListing: () -> Unit,
    onOpenNotificationSettings: () -> Unit,
    developerSection: DeveloperSection?,
    syncSection: (@Composable () -> Unit)?,
) {
    val preferences = ready.preferences
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(scrollState)
            .padding(horizontal = 16.dp)
            .padding(top = 8.dp, bottom = bottomPadding),
    ) {
        H2GoListGroup(title = stringResource(R.string.settings_hydration)) {
            row { shapes ->
                SettingsItem(
                    icon = LucideIcons.Target,
                    title = stringResource(R.string.settings_daily_target),
                    supporting = volumeText(preferences.dailyTarget, ready.isOunce),
                    shapes = shapes,
                    onClick = { onShowSheet(SettingsSheet.DailyTarget) },
                )
            }
            row { shapes ->
                SettingsItem(
                    icon = LucideIcons.GlassWater,
                    title = stringResource(R.string.settings_glass_size),
                    supporting = volumeText(preferences.glassVolume, ready.isOunce),
                    shapes = shapes,
                    onClick = { onShowSheet(SettingsSheet.GlassVolume) },
                )
            }
            row { shapes ->
                SettingsItem(
                    icon = LucideIcons.Ruler,
                    title = stringResource(R.string.settings_volume_unit),
                    supporting = stringResource(ready.volumeUnit.nameRes),
                    shapes = shapes,
                    onClick = { onShowSheet(SettingsSheet.VolumeUnit) },
                )
            }
        }

        H2GoListGroup(title = stringResource(R.string.settings_reminders)) {
            row { shapes ->
                ReminderItem(
                    isEnabled = preferences.areNotificationsEnabled,
                    isBlocked = ready.isReminderBlocked,
                    shapes = shapes,
                    onRemindersChanged = onRemindersChanged,
                    onOpenNotificationSettings = onOpenNotificationSettings,
                )
            }
            row(visible = preferences.areNotificationsEnabled) { shapes ->
                ReminderScheduleRow(
                    hours = preferences.notificationsFrequency.inWholeHours.toInt(),
                    startHour = preferences.reminderWindow.startHour,
                    endHour = preferences.reminderWindow.endHour,
                    onChange = { onShowSheet(SettingsSheet.Reminders) },
                    shapes = shapes,
                )
            }
        }

        H2GoListGroup(title = stringResource(R.string.settings_appearance)) {
            row { shapes ->
                SettingsItem(
                    icon = themeIcon(ready.themeChoice),
                    title = stringResource(R.string.settings_theme),
                    supporting = stringResource(ready.themeChoice.nameRes),
                    shapes = shapes,
                    onClick = { onShowSheet(SettingsSheet.Theme) },
                )
            }
            // Leaves once the widget is placed: it has nothing left to offer.
            row(visible = ready.canAddWidget) { shapes ->
                SettingsItem(
                    icon = LucideIcons.Grid2x2Plus,
                    title = stringResource(R.string.settings_widget_add),
                    supporting = stringResource(R.string.settings_widget_missing),
                    shapes = shapes,
                    onClick = onAddWidget,
                )
            }
        }

        syncSection?.invoke()
        H2GoListGroup(title = stringResource(R.string.settings_about)) {
            row { shapes ->
                SettingsItem(
                    icon = LucideIcons.Info,
                    title = stringResource(R.string.settings_version),
                    supporting = appVersion,
                    trailing = LucideIcons.Copy,
                    shapes = shapes,
                    onClick = onCopyVersion,
                )
            }
            row { shapes ->
                SettingsItem(
                    icon = LucideIcons.Star,
                    title = stringResource(R.string.settings_rate),
                    trailing = LucideIcons.ExternalLink,
                    shapes = shapes,
                    onClick = onOpenStoreListing,
                )
            }
            row { shapes ->
                SettingsItem(
                    icon = LucideIcons.Shield,
                    title = stringResource(R.string.settings_privacy_policy),
                    trailing = LucideIcons.ExternalLink,
                    shapes = shapes,
                    onClick = onOpenPrivacyPolicy,
                )
            }
            row { shapes ->
                SettingsItem(
                    icon = LucideIcons.Copyright,
                    title = stringResource(R.string.settings_credits),
                    supporting = stringResource(R.string.settings_credits_subtitle),
                    trailing = LucideIcons.ChevronRight,
                    shapes = shapes,
                    onClick = onOpenCredits,
                )
            }
        }
        developerSection?.let { section ->
            H2GoListGroup(title = section.title) {
                section.items.forEach { item ->
                    row { shapes ->
                        SettingsItem(
                            icon = item.icon,
                            title = item.title,
                            shapes = shapes,
                            onClick = item.onClick,
                            supporting = item.supporting,
                        )
                    }
                }
            }
        }
    }
}

@Suppress("LongParameterList")
@Composable
private fun SettingsSheetHost(
    sheet: SettingsSheet?,
    ready: SettingsUiState.Ready,
    onDismiss: () -> Unit,
    onDailyTargetStepped: (direction: Int) -> Unit,
    onGlassVolumeStepped: (direction: Int) -> Unit,
    onVolumeUnitSelected: (VolumeUnitChoice) -> Unit,
    onReminderFrequencyChanged: (Int) -> Unit,
    onReminderWindowChanged: (startHour: Int, endHour: Int) -> Unit,
    onThemeSelected: (ThemeChoice) -> Unit,
) {
    val preferences = ready.preferences
    when (sheet) {
        null -> Unit
        SettingsSheet.DailyTarget -> DailyTargetSheet(
            title = stringResource(R.string.settings_daily_target),
            note = stringResource(R.string.settings_daily_target_note),
            valueText = volumeText(preferences.dailyTarget, ready.isOunce),
            canDecrease = ready.canDecreaseDailyTarget,
            canIncrease = ready.canIncreaseDailyTarget,
            isVeryHigh = ready.isVeryHighDailyTarget,
            onStepped = onDailyTargetStepped,
            onDismiss = onDismiss,
        )

        SettingsSheet.GlassVolume -> StepperSheet(
            title = stringResource(R.string.settings_glass_size),
            note = stringResource(R.string.settings_glass_size_note),
            valueText = volumeText(preferences.glassVolume, ready.isOunce),
            canDecrease = ready.canDecreaseGlassVolume,
            canIncrease = ready.canIncreaseGlassVolume,
            onStepped = onGlassVolumeStepped,
            onDismiss = onDismiss,
        )

        SettingsSheet.VolumeUnit -> VolumeUnitSheet(
            selected = ready.volumeUnit,
            onSelected = onVolumeUnitSelected,
            onDismiss = onDismiss,
        )

        SettingsSheet.Reminders -> ReminderScheduleSheet(
            hours = preferences.notificationsFrequency.inWholeHours.toInt(),
            startHour = preferences.reminderWindow.startHour,
            endHour = preferences.reminderWindow.endHour,
            onHoursChanged = onReminderFrequencyChanged,
            onWindowChanged = onReminderWindowChanged,
            onDismiss = onDismiss,
        )

        SettingsSheet.Theme -> ThemeSheet(
            selected = ready.themeChoice,
            onSelected = onThemeSelected,
            onDismiss = onDismiss,
        )
    }
}

private fun themeIcon(choice: ThemeChoice): ImageVector = when (choice) {
    ThemeChoice.System -> LucideIcons.Monitor
    ThemeChoice.Light -> LucideIcons.Sun
    ThemeChoice.Dark -> LucideIcons.Moon
}

@Suppress("LongParameterList")
@Composable
private fun SettingsItem(
    icon: ImageVector,
    title: String,
    shapes: ListItemShapes,
    onClick: () -> Unit,
    supporting: String? = null,
    trailing: ImageVector? = null,
) {
    ListItem(
        onClick = onClick,
        leadingContent = { Icon(imageVector = icon, contentDescription = null) },
        supportingContent = supporting?.let { { Text(text = it) } },
        trailingContent = trailing?.let { { Icon(imageVector = it, contentDescription = null) } },
        shapes = shapes,
        colors = h2goListItemColors(),
    ) {
        Text(text = title)
    }
}

private enum class ReminderStatus { On, Off, Blocked }

@Composable
private fun ReminderItem(
    isEnabled: Boolean,
    isBlocked: Boolean,
    shapes: ListItemShapes,
    onRemindersChanged: (Boolean) -> Unit,
    onOpenNotificationSettings: () -> Unit,
) {
    val status = when {
        isBlocked -> ReminderStatus.Blocked
        isEnabled -> ReminderStatus.On
        else -> ReminderStatus.Off
    }
    H2GoSwitchItem(
        checked = isEnabled,
        onCheckedChange = onRemindersChanged,
        shapes = shapes,
        modifier = Modifier.testTag(REMINDERS_SWITCH),
        leadingContent = {
            Crossfade(
                targetState = status == ReminderStatus.On,
                animationSpec = tween(H2GoMotion.SHORT),
                label = "reminderIcon",
            ) { isRinging ->
                Icon(
                    imageVector = if (isRinging) LucideIcons.BellRing else LucideIcons.BellOff,
                    contentDescription = null,
                )
            }
        },
        supportingContent = {
            AnimatedContent(
                targetState = status,
                transitionSpec = {
                    fadeIn(tween(H2GoMotion.SHORT)) togetherWith fadeOut(tween(H2GoMotion.SHORT)) using
                        SizeTransform { _, _ -> tween(H2GoMotion.SHORT) }
                },
                label = "reminderStatus",
            ) { shown ->
                ReminderStatusText(shown, onOpenNotificationSettings)
            }
        },
    ) {
        Text(text = stringResource(R.string.settings_reminders_title))
    }
}

@Composable
private fun ReminderScheduleRow(
    hours: Int,
    startHour: Int,
    endHour: Int,
    onChange: () -> Unit,
    shapes: ListItemShapes,
) {
    ListItem(
        leadingContent = { Icon(imageVector = LucideIcons.Clock, contentDescription = null) },
        supportingContent = { Text(text = reminderScheduleText(hours, startHour, endHour)) },
        trailingContent = {
            TextButton(onClick = onChange) {
                Text(text = stringResource(R.string.settings_reminders_change))
            }
        },
        shapes = shapes,
        colors = h2goListItemColors(),
    ) {
        Text(text = stringResource(R.string.settings_reminders_schedule))
    }
}

@Suppress("LongParameterList")
@Composable
private fun ReminderScheduleSheet(
    hours: Int,
    startHour: Int,
    endHour: Int,
    onHoursChanged: (Int) -> Unit,
    onWindowChanged: (startHour: Int, endHour: Int) -> Unit,
    onDismiss: () -> Unit,
) {
    H2GoBottomSheet(title = stringResource(R.string.settings_reminders_schedule), onDismiss = onDismiss) {
        ReminderScheduleSection(
            hours = hours,
            onHoursChanged = onHoursChanged,
            startHour = startHour,
            endHour = endHour,
            onWindowChanged = onWindowChanged,
        )
    }
}

@Composable
private fun ReminderStatusText(
    status: ReminderStatus,
    onOpenNotificationSettings: () -> Unit,
) {
    Column {
        Text(
            text = stringResource(
                when (status) {
                    ReminderStatus.Blocked -> R.string.settings_reminders_blocked
                    ReminderStatus.On -> R.string.settings_reminders_on
                    ReminderStatus.Off -> R.string.settings_reminders_off
                },
            ),
        )
        if (status == ReminderStatus.Blocked) {
            TextButton(
                onClick = onOpenNotificationSettings,
                contentPadding = PaddingValues(horizontal = 0.dp),
            ) {
                Text(text = stringResource(R.string.settings_open_system_settings))
            }
        }
    }
}

@Suppress("LongParameterList")
@Composable
private fun StepperSheet(
    title: String,
    note: String,
    valueText: String,
    canDecrease: Boolean,
    canIncrease: Boolean,
    onStepped: (direction: Int) -> Unit,
    onDismiss: () -> Unit,
) {
    H2GoBottomSheet(title = title, onDismiss = onDismiss) {
        VolumeStepper(
            valueText = valueText,
            canDecrease = canDecrease,
            canIncrease = canIncrease,
            onDecrease = { onStepped(-1) },
            onIncrease = { onStepped(1) },
        )
        Spacer(modifier = Modifier.height(16.dp))
        Text(text = note, style = MaterialTheme.typography.bodyMedium)
    }
}

@Suppress("LongParameterList")
@Composable
private fun DailyTargetSheet(
    title: String,
    note: String,
    valueText: String,
    canDecrease: Boolean,
    canIncrease: Boolean,
    isVeryHigh: Boolean,
    onStepped: (direction: Int) -> Unit,
    onDismiss: () -> Unit,
) {
    H2GoBottomSheet(title = title, onDismiss = onDismiss) {
        VolumeStepper(
            valueText = valueText,
            canDecrease = canDecrease,
            canIncrease = canIncrease,
            onDecrease = { onStepped(-1) },
            onIncrease = { onStepped(1) },
        )
        Spacer(modifier = Modifier.height(16.dp))
        Text(text = note, style = MaterialTheme.typography.bodyMedium)
        VeryHighGoalAdvice(visible = isVeryHigh, showsInfoButton = false)
    }
}

@Composable
private fun VolumeUnitSheet(
    selected: VolumeUnitChoice,
    onSelected: (VolumeUnitChoice) -> Unit,
    onDismiss: () -> Unit,
) {
    H2GoBottomSheet(title = stringResource(R.string.settings_volume_unit), onDismiss = onDismiss) { close ->
        H2GoSegmentedControl(
            options = VolumeUnitChoice.entries,
            selected = selected,
            onSelected = {
                onSelected(it)
                close()
            },
            labelOf = { stringResource(it.nameRes) },
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Composable
private fun ThemeSheet(
    selected: ThemeChoice,
    onSelected: (ThemeChoice) -> Unit,
    onDismiss: () -> Unit,
) {
    H2GoBottomSheet(title = stringResource(R.string.settings_theme), onDismiss = onDismiss) { close ->
        H2GoListGroup {
            ThemeChoice.entries.forEach { choice ->
                row { shapes ->
                    ListItem(
                        selected = choice == selected,
                        onClick = {
                            onSelected(choice)
                            close()
                        },
                        leadingContent = { Icon(imageVector = themeIcon(choice), contentDescription = null) },
                        shapes = shapes,
                        colors = h2goListItemColors(),
                    ) {
                        Text(text = stringResource(choice.nameRes))
                    }
                }
            }
        }
    }
}

private class SettingsUiStateProvider : PreviewParameterProvider<SettingsUiState> {
    override val values: Sequence<SettingsUiState> = sequenceOf(
        SettingsUiState.Idle,
        previewSettingsState(),
        previewSettingsState(isReminderBlocked = false),
        previewSettingsState(areRemindersEnabled = false, isReminderBlocked = false, isOunce = true),
    )
}

@PreviewLightDark
@Composable
private fun SettingsScreenPreview(
    @PreviewParameter(SettingsUiStateProvider::class) uiState: SettingsUiState,
) {
    H2GoTheme {
        SettingsScreen(
            uiState = uiState,
            appVersion = "1.0.0",
            onBack = {},
            onDailyTargetStepped = {},
            onGlassVolumeStepped = {},
            onVolumeUnitSelected = {},
            onRemindersChanged = {},
            onReminderFrequencyChanged = {},
            onReminderWindowChanged = { _, _ -> },
            onThemeSelected = {},
            onOpenCredits = {},
            onOpenPrivacyPolicy = {},
            onOpenStoreListing = {},
            onOpenNotificationSettings = {},
            onCopyText = {},
        )
    }
}
