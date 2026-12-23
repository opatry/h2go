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

package net.opatry.h2go.tracking.ui

import android.text.format.DateFormat
import androidx.annotation.VisibleForTesting
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.launch
import kotlinx.datetime.LocalDate
import kotlinx.datetime.toJavaLocalDate
import net.opatry.h2go.designsystem.H2GoMotion
import net.opatry.h2go.designsystem.H2GoTheme
import net.opatry.h2go.designsystem.component.H2GoButton
import net.opatry.h2go.designsystem.component.H2GoScaffold
import net.opatry.h2go.designsystem.component.H2GoStateContent
import net.opatry.h2go.designsystem.component.H2GoTopBar
import net.opatry.h2go.designsystem.component.volumeText
import net.opatry.h2go.tracking.R
import net.opatry.h2go.tracking.presentation.TodayUiState
import net.opatry.h2go.tracking.presentation.TodayViewModel
import net.opatry.h2go.tracking.ui.TodayScreenTestTag.ADD_BUTTON
import net.opatry.h2go.tracking.ui.TodayScreenTestTag.EMPTY_GLASS
import net.opatry.h2go.tracking.ui.TodayScreenTestTag.FULL_GLASS
import net.opatry.h2go.tracking.ui.component.GlassGridState
import net.opatry.h2go.tracking.ui.component.GlassIcon
import net.opatry.h2go.tracking.ui.component.MotivationLine
import net.opatry.h2go.tracking.ui.component.WaterBackground
import net.opatry.h2go.tracking.ui.component.WidgetSuggestionSheet
import net.opatry.h2go.tracking.ui.component.withDraining
import net.opatry.lucideicons.ChartColumn
import net.opatry.lucideicons.LucideIcons
import net.opatry.lucideicons.Plus
import net.opatry.lucideicons.Settings
import org.koin.androidx.compose.koinViewModel
import java.time.format.DateTimeFormatter

@VisibleForTesting
object TodayScreenTestTag {
    const val ADD_BUTTON = "TODAY_ADD_BUTTON"
    const val FULL_GLASS = "TODAY_FULL_GLASS"
    const val EMPTY_GLASS = "TODAY_EMPTY_GLASS"
}

private val GlassCellMinWidth = 76.dp
private val GlassCellMinHeight = 96.dp

@Composable
fun TodayScreen(
    onOpenHistory: () -> Unit,
    onOpenSettings: () -> Unit,
    viewModel: TodayViewModel = koinViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    ShowDayEvents(events = viewModel.events, snackbarHostState = snackbarHostState)

    LifecycleResumeEffect(Unit) {
        viewModel.loadToday()
        onPauseOrDispose {}
    }

    TodayScreen(
        uiState = uiState,
        onAddGlass = viewModel::addGlass,
        onRemoveGlass = viewModel::removeGlass,
        onOpenHistory = onOpenHistory,
        onOpenSettings = onOpenSettings,
        snackbarHostState = snackbarHostState,
        onAddWidget = viewModel::addWidget,
        onDismissWidgetSuggestion = viewModel::dismissWidgetSuggestion,
    )
}

@Suppress("LongParameterList") // one callback per action, as the other screens
@Composable
internal fun TodayScreen(
    uiState: TodayUiState,
    onAddGlass: () -> Unit,
    onRemoveGlass: (glassId: String) -> Unit,
    onOpenHistory: () -> Unit,
    onOpenSettings: () -> Unit,
    snackbarHostState: SnackbarHostState = remember { SnackbarHostState() },
    onAddWidget: () -> Unit = {},
    onDismissWidgetSuggestion: () -> Unit = {},
) {
    if ((uiState as? TodayUiState.Ready)?.isWidgetSuggested == true) {
        WidgetSuggestionSheet(onAdd = onAddWidget, onDismiss = onDismissWidgetSuggestion)
    }
    DayScreen(
        uiState = uiState,
        showDate = true,
        topBar = { lifted ->
            H2GoTopBar(
                title = stringResource(R.string.tracking_today),
                lifted = lifted,
                actions = {
                    IconButton(onClick = onOpenHistory) {
                        Icon(
                            imageVector = LucideIcons.ChartColumn,
                            contentDescription = stringResource(R.string.tracking_open_history),
                        )
                    }
                    IconButton(onClick = onOpenSettings) {
                        Icon(
                            imageVector = LucideIcons.Settings,
                            contentDescription = stringResource(R.string.tracking_open_settings),
                        )
                    }
                },
            )
        },
        onAddGlass = onAddGlass,
        onRemoveGlass = onRemoveGlass,
        snackbarHostState = snackbarHostState,
    )
}

@Suppress("LongParameterList") // the top bar is the only part that differs between Today and a past day
@Composable
internal fun DayScreen(
    uiState: TodayUiState,
    showDate: Boolean,
    topBar: @Composable (lifted: Boolean) -> Unit,
    onAddGlass: () -> Unit,
    onRemoveGlass: (glassId: String) -> Unit,
    snackbarHostState: SnackbarHostState,
) {
    val waterLevel = when (uiState) {
        TodayUiState.Idle -> 0f
        is TodayUiState.Ready -> uiState.waterLevel
    }
    val lazyGridState = rememberLazyGridState()
    val topBarLifted by remember { derivedStateOf { lazyGridState.canScrollBackward } }
    Box(modifier = Modifier.background(MaterialTheme.colorScheme.surface)) {
        WaterBackground(level = waterLevel, modifier = Modifier.matchParentSize())
        H2GoScaffold(
            containerColor = Color.Transparent,
            contentColor = MaterialTheme.colorScheme.onSurface,
            topBar = { topBar(topBarLifted) },
            snackbarHost = { SnackbarHost(snackbarHostState) },
            bottomAction = {
                val ready = uiState as? TodayUiState.Ready
                AnimatedVisibility(
                    visible = ready != null,
                    enter = fadeIn(tween(H2GoMotion.SHORT)),
                    exit = fadeOut(tween(H2GoMotion.SHORT)),
                ) {
                    if (ready != null) {
                        AddGlassButton(
                            volume = volumeText(ready.glassVolume, ready.isOunce),
                            onClick = onAddGlass,
                        )
                    }
                }
            },
        ) { bottomPadding ->
            H2GoStateContent(state = uiState, modifier = Modifier.fillMaxSize()) { state ->
                when (state) {
                    TodayUiState.Idle -> Box(modifier = Modifier.fillMaxSize())
                    is TodayUiState.Ready -> GlassGrid(
                        showDate = showDate,
                        lazyGridState = lazyGridState,
                        state = state,
                        onAddGlass = onAddGlass,
                        onRemoveGlass = onRemoveGlass,
                        modifier = Modifier.padding(bottom = bottomPadding).fillMaxSize(),
                    )
                }
            }
        }
    }
}

@Composable
private fun AddGlassButton(
    volume: String,
    onClick: () -> Unit,
) {
    H2GoButton(
        onClick = onClick,
        modifier = Modifier
            .padding(horizontal = 16.dp)
            .fillMaxWidth()
            .testTag(ADD_BUTTON),
    ) {
        Icon(imageVector = LucideIcons.Plus, contentDescription = null)
        Spacer(modifier = Modifier.width(10.dp))
        Text(text = stringResource(R.string.tracking_add_glass, volume))
    }
}

@Suppress("LongParameterList") // the grid state belongs to the screen, which lifts the top bar from it
@Composable
private fun GlassGrid(
    showDate: Boolean,
    state: TodayUiState.Ready,
    onAddGlass: () -> Unit,
    onRemoveGlass: (glassId: String) -> Unit,
    lazyGridState: LazyGridState,
    modifier: Modifier = Modifier,
) {
    val gridState = remember(state.date) { GlassGridState(state.glasses) }
    // Belongs to the grid: a glass keeps draining when its cell scrolls out of view.
    val scope = rememberCoroutineScope()
    val shownGlasses = state.glasses.withDraining(gridState.draining)
    // A draining glass still takes the place of the empty one that follows its removal.
    val emptyGlassCount = (state.emptyGlassCount - (shownGlasses.size - state.glasses.size)).coerceAtLeast(0)
    LazyVerticalGrid(
        columns = GridCells.Adaptive(GlassCellMinWidth),
        state = lazyGridState,
        modifier = modifier,
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        // Scrolls with the glasses, so they stay reachable in landscape or with a large font.
        item(key = "progress", span = { GridItemSpan(maxLineSpan) }) {
            DayHeader(state, showDate = showDate)
        }
        itemsIndexed(shownGlasses, key = { _, glass -> glass.id }) { index, glass ->
            LaunchedEffect(gridState) { gridState.fill(glass.id) }
            GlassCell(
                fillLevel = { gridState.level(glass.id).value },
                volume = volumeText(glass.volume, state.isOunce),
                description = stringResource(R.string.tracking_remove_glass, volumeText(glass.volume, state.isOunce)),
                onClick = {
                    // Removed at once, so that leaving the screen cannot lose it; only the water takes its time.
                    if (!gridState.isDraining(glass.id)) {
                        scope.launch { gridState.drain(glass, index) }
                        onRemoveGlass(glass.id)
                    }
                },
                modifier = Modifier
                    .animateItem(fadeInSpec = null, fadeOutSpec = null)
                    .testTag(FULL_GLASS),
            )
        }
        items(emptyGlassCount, key = { "empty-$it" }) {
            GlassCell(
                fillLevel = { 0f },
                volume = null,
                description = stringResource(R.string.tracking_fill_glass),
                onClick = onAddGlass,
                modifier = Modifier.testTag(EMPTY_GLASS),
            )
        }
    }
}

@Composable
private fun DayHeader(state: TodayUiState.Ready, showDate: Boolean) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        if (showDate) {
            Text(
                text = dateText(state.date),
                style = MaterialTheme.typography.titleMedium,
            )
        }
        // read as one sentence, again each time a glass is added or removed
        Row(
            modifier = Modifier
                .padding(top = 8.dp)
                .semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Polite },
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.Bottom,
        ) {
            Text(
                text = volumeText(state.consumedVolume, state.isOunce),
                style = MaterialTheme.typography.headlineMedium,
                modifier = Modifier.alignByBaseline(),
            )
            Spacer(modifier = Modifier.width(ValueTargetSpacing))
            Text(
                text = stringResource(R.string.tracking_of_target, volumeText(state.target, state.isOunce)),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.alignByBaseline(),
            )
        }
        MotivationLine(motivation = state.motivation)
    }
}

private val ValueTargetSpacing = 6.dp

@Composable
internal fun dateText(date: LocalDate): String {
    val locale = LocalConfiguration.current.locales[0]
    val formatter = remember(locale) {
        DateTimeFormatter.ofPattern(DateFormat.getBestDateTimePattern(locale, "EEEEdMMMM"), locale)
    }
    return formatter.format(date.toJavaLocalDate())
}

@Composable
private fun GlassCell(
    fillLevel: () -> Float,
    volume: String?,
    description: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .clip(MaterialTheme.shapes.medium)
            .clickable(role = Role.Button, onClick = onClick)
            .semantics { contentDescription = description }
            .heightIn(min = GlassCellMinHeight)
            .padding(vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        GlassIcon(fillLevel = fillLevel)
        if (volume != null) {
            Text(
                text = volume,
                style = MaterialTheme.typography.labelLarge,
                textAlign = TextAlign.Center,
            )
        }
    }
}

@PreviewLightDark
@Composable
private fun TodayScreenPreview(
    @PreviewParameter(TodayUiStateProvider::class) uiState: TodayUiState,
) {
    H2GoTheme {
        TodayScreen(
            uiState = uiState,
            onAddGlass = {},
            onRemoveGlass = {},
            onOpenHistory = {},
            onOpenSettings = {},
        )
    }
}
