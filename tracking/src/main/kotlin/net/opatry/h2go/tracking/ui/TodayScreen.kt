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
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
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
import kotlinx.coroutines.flow.collectLatest
import kotlinx.datetime.LocalDate
import kotlinx.datetime.toJavaLocalDate
import net.opatry.h2go.designsystem.H2GoTheme
import net.opatry.h2go.designsystem.component.H2GoButton
import net.opatry.h2go.designsystem.component.H2GoTopBar
import net.opatry.h2go.designsystem.component.volumeText
import net.opatry.h2go.tracking.R
import net.opatry.h2go.tracking.presentation.GlassItem
import net.opatry.h2go.tracking.presentation.TodayEvent
import net.opatry.h2go.tracking.presentation.TodayUiState
import net.opatry.h2go.tracking.presentation.TodayViewModel
import net.opatry.h2go.tracking.ui.TodayScreenTestTag.ADD_BUTTON
import net.opatry.h2go.tracking.ui.TodayScreenTestTag.EMPTY_GLASS
import net.opatry.h2go.tracking.ui.TodayScreenTestTag.FULL_GLASS
import net.opatry.h2go.tracking.ui.component.GlassIcon
import net.opatry.h2go.tracking.ui.component.WaterBackground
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

private const val FILL_DURATION_MILLIS = 600
private val GlassCellMinWidth = 76.dp
private val GlassCellMinHeight = 96.dp

@Composable
fun TodayScreen(
    onOpenSettings: () -> Unit,
    viewModel: TodayViewModel = koinViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val removedMessage = stringResource(R.string.tracking_glass_removed)
    val undoLabel = stringResource(R.string.tracking_undo)

    LifecycleResumeEffect(Unit) {
        viewModel.loadToday()
        onPauseOrDispose {}
    }

    LaunchedEffect(viewModel, removedMessage, undoLabel) {
        // A new removal replaces the snackbar of the previous one, so Undo always matches the last tap.
        viewModel.eventsFlow.collectLatest { event ->
            when (event) {
                is TodayEvent.GlassRemoved -> {
                    val result = snackbarHostState.showSnackbar(
                        message = removedMessage,
                        actionLabel = undoLabel,
                        duration = SnackbarDuration.Short,
                    )
                    if (result == SnackbarResult.ActionPerformed) viewModel.restoreGlass(event.glassId)
                }
            }
        }
    }

    TodayScreen(
        uiState = uiState,
        snackbarHostState = snackbarHostState,
        onAddGlass = {
            snackbarHostState.currentSnackbarData?.dismiss()
            viewModel.addGlass()
        },
        onRemoveGlass = viewModel::removeGlass,
        onOpenSettings = onOpenSettings,
    )
}

@Composable
internal fun TodayScreen(
    uiState: TodayUiState,
    snackbarHostState: SnackbarHostState,
    onAddGlass: () -> Unit,
    onRemoveGlass: (glassId: String) -> Unit,
    onOpenSettings: () -> Unit,
) {
    val waterLevel = when (uiState) {
        TodayUiState.Idle -> 0f
        is TodayUiState.Ready -> uiState.waterLevel
    }
    Box(modifier = Modifier.background(MaterialTheme.colorScheme.surface)) {
        WaterBackground(level = waterLevel, modifier = Modifier.matchParentSize())
        Scaffold(
            containerColor = Color.Transparent,
            contentColor = MaterialTheme.colorScheme.onSurface,
            topBar = {
                H2GoTopBar(
                    title = stringResource(R.string.tracking_today),
                    actions = {
                        IconButton(onClick = onOpenSettings) {
                            Icon(
                                imageVector = LucideIcons.Settings,
                                contentDescription = stringResource(R.string.tracking_open_settings),
                            )
                        }
                    },
                )
            },
            bottomBar = {
                when (uiState) {
                    TodayUiState.Idle -> Unit
                    is TodayUiState.Ready -> AddGlassButton(
                        volume = volumeText(uiState.glassVolume, uiState.isOunce),
                        onClick = onAddGlass,
                    )
                }
            },
            snackbarHost = { SnackbarHost(snackbarHostState) },
            contentWindowInsets = WindowInsets.safeDrawing,
        ) { innerPadding ->
            when (uiState) {
                TodayUiState.Idle -> Box(modifier = Modifier.padding(innerPadding).fillMaxSize())
                is TodayUiState.Ready -> GlassGrid(
                    state = uiState,
                    onAddGlass = onAddGlass,
                    onRemoveGlass = onRemoveGlass,
                    modifier = Modifier.padding(innerPadding).fillMaxSize(),
                )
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
            .windowInsetsPadding(
                WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom)
            )
            .padding(horizontal = 16.dp, vertical = 12.dp)
            .fillMaxWidth()
            .testTag(ADD_BUTTON),
    ) {
        Icon(imageVector = LucideIcons.Plus, contentDescription = null)
        Spacer(modifier = Modifier.width(10.dp))
        Text(text = stringResource(R.string.tracking_add_glass, volume))
    }
}

@Composable
private fun GlassGrid(
    state: TodayUiState.Ready,
    onAddGlass: () -> Unit,
    onRemoveGlass: (glassId: String) -> Unit,
    modifier: Modifier = Modifier,
) {
    // Glasses already there when a day is shown do not animate, only those filled or emptied afterwards.
    val shownGlassIds = remember(state.date) { state.glasses.mapTo(mutableSetOf(), GlassItem::id) }
    val fullSlots = remember(state.date) { mutableSetOf<Int>() }
    LazyVerticalGrid(
        columns = GridCells.Adaptive(GlassCellMinWidth),
        modifier = modifier,
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        // Scrolls with the glasses, so they stay reachable in landscape or with a large font.
        item(key = "progress", span = { GridItemSpan(maxLineSpan) }) {
            DayHeader(state)
        }
        itemsIndexed(state.glasses, key = { _, glass -> "full-${glass.id}" }) { slot, glass ->
            val isNew = remember { shownGlassIds.add(glass.id) }
            SideEffect { fullSlots.add(slot) }
            val volume = volumeText(glass.volume, state.isOunce)
            GlassCell(
                fillLevel = rememberFillLevel(from = if (isNew) 0f else 1f, to = 1f),
                volume = volume,
                description = stringResource(R.string.tracking_remove_glass, volume),
                onClick = {
                    shownGlassIds.remove(glass.id)
                    onRemoveGlass(glass.id)
                },
                modifier = Modifier.animateItem(fadeInSpec = null, fadeOutSpec = null).testTag(FULL_GLASS),
            )
        }
        // keyed by position in the grid: the slot of a removed glass is a new item, which drains when it appears
        items(state.emptyGlassCount, key = { "empty-${state.glasses.size + it}" }) { index ->
            val wasFull = remember { fullSlots.remove(state.glasses.size + index) }
            GlassCell(
                fillLevel = rememberFillLevel(from = if (wasFull) 1f else 0f, to = 0f),
                volume = null,
                description = stringResource(R.string.tracking_fill_glass),
                onClick = onAddGlass,
                modifier = Modifier.testTag(EMPTY_GLASS),
            )
        }
    }
}

@Composable
private fun DayHeader(state: TodayUiState.Ready) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = dateText(state.date),
            style = MaterialTheme.typography.titleMedium,
        )
        // read as one sentence, again each time a glass is added or removed
        Column(
            modifier = Modifier
                .padding(top = 8.dp)
                .semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Polite },
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = "${state.consumedVolume}",
                style = MaterialTheme.typography.displayLarge,
            )
            Text(
                text = stringResource(R.string.tracking_of_target, volumeText(state.target, state.isOunce)),
                style = MaterialTheme.typography.titleMedium,
            )
        }
    }
}

@Composable
private fun dateText(date: LocalDate): String {
    val locale = LocalConfiguration.current.locales[0]
    val formatter = remember(locale) {
        DateTimeFormatter.ofPattern(DateFormat.getBestDateTimePattern(locale, "EEEEdMMMM"), locale)
    }
    return formatter.format(date.toJavaLocalDate())
}

@Composable
private fun rememberFillLevel(from: Float, to: Float): () -> Float {
    val level = remember { Animatable(from) }
    LaunchedEffect(to) {
        level.animateTo(to, tween(FILL_DURATION_MILLIS))
    }
    return level::value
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
            snackbarHostState = remember { SnackbarHostState() },
            onAddGlass = {},
            onRemoveGlass = {},
            onOpenSettings = {},
        )
    }
}
