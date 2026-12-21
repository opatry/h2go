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

import android.content.ClipData
import androidx.annotation.VisibleForTesting
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemColors
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.ListItemShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.ClipEntry
import androidx.compose.ui.platform.LocalClipboard
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.launch
import net.opatry.h2go.designsystem.H2GoTheme
import net.opatry.h2go.designsystem.component.H2GoSegmentedControl
import net.opatry.h2go.designsystem.component.H2GoTopBar
import net.opatry.h2go.designsystem.component.ReminderFrequencySlider
import net.opatry.h2go.designsystem.component.VolumeStepper
import net.opatry.h2go.designsystem.component.VolumeUnitChoice
import net.opatry.h2go.designsystem.component.volumeText
import net.opatry.h2go.settings.R
import net.opatry.h2go.settings.presentation.SettingsUiState
import net.opatry.h2go.settings.presentation.SettingsViewModel
import net.opatry.h2go.settings.presentation.ThemeChoice
import net.opatry.h2go.settings.presentation.previewSettingsState
import net.opatry.h2go.settings.ui.SettingsScreenTestTag.REMINDERS_SWITCH
import net.opatry.lucideicons.BellOff
import net.opatry.lucideicons.BellRing
import net.opatry.lucideicons.ChevronRight
import net.opatry.lucideicons.Copy
import net.opatry.lucideicons.Copyright
import net.opatry.lucideicons.ExternalLink
import net.opatry.lucideicons.GlassWater
import net.opatry.lucideicons.Info
import net.opatry.lucideicons.LucideIcons
import net.opatry.lucideicons.Monitor
import net.opatry.lucideicons.Moon
import net.opatry.lucideicons.Ruler
import net.opatry.lucideicons.Shield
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
    onRequestNotificationPermission: () -> Unit,
    onOpenNotificationSettings: () -> Unit,
    developerSection: DeveloperSection? = null,
    viewModel: SettingsViewModel = koinViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    LaunchedEffect(Unit) {
        viewModel.loadSettings()
    }
    LifecycleResumeEffect(Unit) {
        viewModel.refreshNotificationPermission()
        onPauseOrDispose {}
    }

    SettingsScreen(
        uiState = uiState,
        appVersion = appVersion,
        onBack = onBack,
        onDailyTargetStepped = viewModel::stepDailyTarget,
        onGlassVolumeStepped = viewModel::stepGlassVolume,
        onVolumeUnitSelected = viewModel::updateVolumeUnit,
        onRemindersChanged = { enabled ->
            viewModel.enableReminders(enabled)
            if (enabled) onRequestNotificationPermission()
        },
        onReminderFrequencyChanged = viewModel::updateReminderFrequency,
        onThemeSelected = viewModel::updateThemeMode,
        onOpenCredits = onOpenCredits,
        onOpenPrivacyPolicy = onOpenPrivacyPolicy,
        onOpenNotificationSettings = onOpenNotificationSettings,
        developerSection = developerSection,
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
    onThemeSelected: (ThemeChoice) -> Unit,
    onOpenCredits: () -> Unit,
    onOpenPrivacyPolicy: () -> Unit,
    onOpenNotificationSettings: () -> Unit,
    developerSection: DeveloperSection? = null,
) {
    val snackbarHostState = remember { SnackbarHostState() }
    val clipboard = LocalClipboard.current
    val scope = rememberCoroutineScope()
    val copiedMessage = stringResource(R.string.settings_version_copied)
    var sheet by remember { mutableStateOf<SettingsSheet?>(null) }
    val ready = uiState as? SettingsUiState.Ready
    val scrollState = rememberScrollState()
    val topBarLifted by remember { derivedStateOf { scrollState.value > 0 } }

    Scaffold(
        topBar = {
            H2GoTopBar(
                title = stringResource(R.string.settings_title),
                lifted = topBarLifted,
                onBack = onBack,
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
    ) { innerPadding ->
        if (ready != null) {
            SettingsContent(
                modifier = Modifier.padding(innerPadding),
                scrollState = scrollState,
                ready = ready,
                appVersion = appVersion,
                onShowSheet = { sheet = it },
                onCopyVersion = {
                    scope.launch {
                        clipboard.setClipEntry(ClipEntry(ClipData.newPlainText(null, appVersion)))
                        snackbarHostState.showSnackbar(copiedMessage)
                    }
                },
                onRemindersChanged = onRemindersChanged,
                onReminderFrequencyChanged = onReminderFrequencyChanged,
                onOpenCredits = onOpenCredits,
                onOpenPrivacyPolicy = onOpenPrivacyPolicy,
                onOpenNotificationSettings = onOpenNotificationSettings,
                developerSection = developerSection,
            )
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
            onThemeSelected = onThemeSelected,
        )
    }
}

private enum class SettingsSheet {
    DailyTarget,
    GlassVolume,
    VolumeUnit,
    Theme,
}

@Suppress("LongParameterList")
@Composable
private fun SettingsContent(
    modifier: Modifier,
    ready: SettingsUiState.Ready,
    scrollState: ScrollState,
    appVersion: String,
    onShowSheet: (SettingsSheet) -> Unit,
    onCopyVersion: () -> Unit,
    onRemindersChanged: (Boolean) -> Unit,
    onReminderFrequencyChanged: (Int) -> Unit,
    onOpenCredits: () -> Unit,
    onOpenPrivacyPolicy: () -> Unit,
    onOpenNotificationSettings: () -> Unit,
    developerSection: DeveloperSection?,
) {
    val preferences = ready.preferences
    Column(
        modifier = modifier
            .fillMaxWidth()
            .verticalScroll(scrollState)
            .padding(horizontal = 16.dp, vertical = 8.dp),
    ) {
        SettingsGroup(title = stringResource(R.string.settings_hydration)) {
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

        SettingsGroup(title = stringResource(R.string.settings_reminders)) {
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
                AnimatedVisibility(
                    visible = preferences.areNotificationsEnabled,
                    enter = expandVertically() + fadeIn(),
                    exit = shrinkVertically() + fadeOut(),
                ) {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = shapes.shape,
                        color = MaterialTheme.colorScheme.surfaceContainer,
                    ) {
                        ReminderFrequencySlider(
                            hours = preferences.notificationsFrequency.inWholeHours.toInt(),
                            onHoursChanged = onReminderFrequencyChanged,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                        )
                    }
                }
            }
        }

        SettingsGroup(title = stringResource(R.string.settings_appearance)) {
            row { shapes ->
                SettingsItem(
                    icon = themeIcon(ready.themeChoice),
                    title = stringResource(R.string.settings_theme),
                    supporting = stringResource(ready.themeChoice.nameRes),
                    shapes = shapes,
                    onClick = { onShowSheet(SettingsSheet.Theme) },
                )
            }
        }

        SettingsGroup(title = stringResource(R.string.settings_about)) {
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
            SettingsGroup(title = section.title) {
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

@OptIn(ExperimentalMaterial3Api::class)
@Suppress("LongParameterList")
@Composable
private fun SettingsSheetHost(
    sheet: SettingsSheet?,
    ready: SettingsUiState.Ready,
    onDismiss: () -> Unit,
    onDailyTargetStepped: (direction: Int) -> Unit,
    onGlassVolumeStepped: (direction: Int) -> Unit,
    onVolumeUnitSelected: (VolumeUnitChoice) -> Unit,
    onThemeSelected: (ThemeChoice) -> Unit,
) {
    val preferences = ready.preferences
    when (sheet) {
        null -> Unit
        SettingsSheet.DailyTarget -> ModalBottomSheet(onDismissRequest = onDismiss, dragHandle = null) {
            StepperSheet(
                title = stringResource(R.string.settings_daily_target),
                note = stringResource(R.string.settings_daily_target_note),
                valueText = volumeText(preferences.dailyTarget, ready.isOunce),
                canDecrease = ready.canDecreaseDailyTarget,
                canIncrease = ready.canIncreaseDailyTarget,
                onDecrease = { onDailyTargetStepped(-1) },
                onIncrease = { onDailyTargetStepped(1) },
            )
        }

        SettingsSheet.GlassVolume -> ModalBottomSheet(onDismissRequest = onDismiss, dragHandle = null) {
            StepperSheet(
                title = stringResource(R.string.settings_glass_size),
                note = stringResource(R.string.settings_glass_size_note),
                valueText = volumeText(preferences.glassVolume, ready.isOunce),
                canDecrease = ready.canDecreaseGlassVolume,
                canIncrease = ready.canIncreaseGlassVolume,
                onDecrease = { onGlassVolumeStepped(-1) },
                onIncrease = { onGlassVolumeStepped(1) },
            )
        }

        SettingsSheet.VolumeUnit -> ModalBottomSheet(onDismissRequest = onDismiss, dragHandle = null) {
            ChoiceSheet(
                title = stringResource(R.string.settings_volume_unit),
                selected = ready.volumeUnit,
                options = VolumeUnitChoice.entries,
                labelOf = { stringResource(it.nameRes) },
                onSelected = {
                    onVolumeUnitSelected(it)
                    onDismiss()
                },
            )
        }

        SettingsSheet.Theme -> ModalBottomSheet(onDismissRequest = onDismiss, dragHandle = null) {
            ThemeSheet(
                selected = ready.themeChoice,
                onSelected = {
                    onThemeSelected(it)
                    onDismiss()
                },
            )
        }
    }
}

private fun themeIcon(choice: ThemeChoice): ImageVector = when (choice) {
    ThemeChoice.System -> LucideIcons.Monitor
    ThemeChoice.Light -> LucideIcons.Sun
    ThemeChoice.Dark -> LucideIcons.Moon
}

/** Card colour of the rows in a settings or credits group. */
@Composable
internal fun segmentedRowColors(): ListItemColors =
    ListItemDefaults.segmentedColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)

/** One row of a [SettingsGroup]. A hidden row keeps its slot in the group so it can animate out. */
private data class SegmentedRow(
    val visible: Boolean,
    val content: @Composable (ListItemShapes) -> Unit,
)

/** Collects the rows of a [SettingsGroup]; each row is drawn with the shapes of its position among the visible rows. */
private class SegmentedRows {
    val rows = mutableListOf<SegmentedRow>()

    fun row(visible: Boolean = true, content: @Composable (ListItemShapes) -> Unit) {
        rows.add(SegmentedRow(visible, content))
    }
}

@Composable
private fun SettingsGroup(
    title: String,
    content: SegmentedRows.() -> Unit,
) {
    val rows = SegmentedRows().apply(content).rows
    val visibleRows = rows.filter { it.visible }
    Column(modifier = Modifier.padding(top = 16.dp)) {
        Text(
            text = title,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.primary,
        )
        Column(
            modifier = Modifier.animateContentSize(),
            verticalArrangement = Arrangement.spacedBy(ListItemDefaults.SegmentedGap),
        ) {
            rows.forEach { row ->
                val index = visibleRows.indexOf(row)
                row.content(
                    if (index >= 0) {
                        ListItemDefaults.segmentedShapes(index = index, count = visibleRows.size)
                    } else {
                        ListItemDefaults.segmentedShapes(index = 0, count = 1)
                    },
                )
            }
        }
    }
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
        colors = segmentedRowColors(),
    ) {
        Text(text = title)
    }
}

@Composable
private fun ReminderItem(
    isEnabled: Boolean,
    isBlocked: Boolean,
    shapes: ListItemShapes,
    onRemindersChanged: (Boolean) -> Unit,
    onOpenNotificationSettings: () -> Unit,
) {
    ListItem(
        leadingContent = {
            Icon(
                imageVector = if (isEnabled && !isBlocked) LucideIcons.BellRing else LucideIcons.BellOff,
                contentDescription = null,
            )
        },
        trailingContent = {
            Switch(
                modifier = Modifier.testTag(REMINDERS_SWITCH),
                checked = isEnabled,
                onCheckedChange = onRemindersChanged,
            )
        },
        shapes = shapes,
        colors = segmentedRowColors(),
        supportingContent = {
            Column {
                Text(
                    text = stringResource(
                        when {
                            isBlocked -> R.string.settings_reminders_blocked
                            isEnabled -> R.string.settings_reminders_on
                            else -> R.string.settings_reminders_off
                        },
                    ),
                )
                if (isBlocked) {
                    TextButton(
                        onClick = onOpenNotificationSettings,
                        contentPadding = PaddingValues(horizontal = 0.dp),
                    ) {
                        Text(text = stringResource(R.string.settings_open_system_settings))
                    }
                }
            }
        },
    ) {
        Text(text = stringResource(R.string.settings_reminders_title))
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
    onDecrease: () -> Unit,
    onIncrease: () -> Unit,
) {
    Column(modifier = Modifier.padding(horizontal = 24.dp).padding(top = 24.dp, bottom = 32.dp)) {
        Text(text = title, style = MaterialTheme.typography.titleLarge)
        Spacer(modifier = Modifier.height(16.dp))
        VolumeStepper(
            valueText = valueText,
            canDecrease = canDecrease,
            canIncrease = canIncrease,
            onDecrease = onDecrease,
            onIncrease = onIncrease,
        )
        Spacer(modifier = Modifier.height(16.dp))
        Text(text = note, style = MaterialTheme.typography.bodyMedium)
    }
}

@Composable
private fun <T> ChoiceSheet(
    title: String,
    selected: T,
    options: List<T>,
    labelOf: @Composable (T) -> String,
    onSelected: (T) -> Unit,
) {
    Column(modifier = Modifier.padding(horizontal = 24.dp).padding(top = 24.dp, bottom = 32.dp)) {
        Text(text = title, style = MaterialTheme.typography.titleLarge)
        Spacer(modifier = Modifier.height(16.dp))
        H2GoSegmentedControl(
            options = options,
            selected = selected,
            onSelected = onSelected,
            labelOf = labelOf,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Composable
private fun ThemeSheet(
    selected: ThemeChoice,
    onSelected: (ThemeChoice) -> Unit,
) {
    Column(modifier = Modifier.padding(horizontal = 24.dp).padding(top = 24.dp, bottom = 32.dp)) {
        Text(text = stringResource(R.string.settings_theme), style = MaterialTheme.typography.titleLarge)
        Spacer(modifier = Modifier.height(16.dp))
        Column(verticalArrangement = Arrangement.spacedBy(ListItemDefaults.SegmentedGap)) {
            ThemeChoice.entries.forEachIndexed { index, choice ->
                ListItem(
                    selected = choice == selected,
                    onClick = { onSelected(choice) },
                    leadingContent = { Icon(imageVector = themeIcon(choice), contentDescription = null) },
                    shapes = ListItemDefaults.segmentedShapes(index = index, count = ThemeChoice.entries.size),
                    colors = ListItemDefaults.segmentedColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainer
                    ),
                ) {
                    Text(text = stringResource(choice.nameRes))
                }
            }
        }
    }
}

@PreviewLightDark
@Composable
private fun SettingsScreenPreview() {
    H2GoTheme {
        SettingsScreen(
            uiState = previewSettingsState(),
            appVersion = "0.3.0",
            onBack = {},
            onDailyTargetStepped = {},
            onGlassVolumeStepped = {},
            onVolumeUnitSelected = {},
            onRemindersChanged = {},
            onReminderFrequencyChanged = {},
            onThemeSelected = {},
            onOpenCredits = {},
            onOpenPrivacyPolicy = {},
            onOpenNotificationSettings = {},
        )
    }
}
