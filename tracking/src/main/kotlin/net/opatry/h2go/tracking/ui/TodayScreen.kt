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
import androidx.compose.foundation.layout.Row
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
import androidx.compose.foundation.lazy.grid.LazyGridItemScope
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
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
import net.opatry.h2go.designsystem.H2GoTheme
import net.opatry.h2go.designsystem.component.H2GoButton
import net.opatry.h2go.designsystem.component.H2GoTopBar
import net.opatry.h2go.designsystem.component.volumeText
import net.opatry.h2go.tracking.R
import net.opatry.h2go.tracking.presentation.GlassItem
import net.opatry.h2go.tracking.presentation.TodayUiState
import net.opatry.h2go.tracking.presentation.TodayViewModel
import net.opatry.h2go.tracking.ui.TodayScreenTestTag.ADD_BUTTON
import net.opatry.h2go.tracking.ui.TodayScreenTestTag.EMPTY_GLASS
import net.opatry.h2go.tracking.ui.TodayScreenTestTag.FULL_GLASS
import net.opatry.h2go.tracking.ui.component.GlassIcon
import net.opatry.h2go.tracking.ui.component.WaterBackground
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

/** How long a glass takes to fill or to empty. */
@VisibleForTesting
const val FILL_DURATION_MILLIS = 600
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
) {
    DayScreen(
        uiState = uiState,
        showDate = true,
        topBar = {
            H2GoTopBar(
                title = stringResource(R.string.tracking_today),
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
    topBar: @Composable () -> Unit,
    onAddGlass: () -> Unit,
    onRemoveGlass: (glassId: String) -> Unit,
    snackbarHostState: SnackbarHostState,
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
            topBar = topBar,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            bottomBar = {
                when (uiState) {
                    TodayUiState.Idle -> Unit
                    is TodayUiState.Ready -> AddGlassButton(
                        volume = volumeText(uiState.glassVolume, uiState.isOunce),
                        onClick = onAddGlass,
                    )
                }
            },
            contentWindowInsets = WindowInsets.safeDrawing,
        ) { innerPadding ->
            when (uiState) {
                TodayUiState.Idle -> Box(modifier = Modifier.padding(innerPadding).fillMaxSize())
                is TodayUiState.Ready -> GlassGrid(
                    showDate = showDate,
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
    showDate: Boolean,
    state: TodayUiState.Ready,
    onAddGlass: () -> Unit,
    onRemoveGlass: (glassId: String) -> Unit,
    modifier: Modifier = Modifier,
) {
    // Glasses logged before the day was shown start full; only those added from now on fill up.
    val loggedBeforeShown = remember(state.date) { state.glasses.mapTo(mutableSetOf(), GlassItem::id) }
    LazyVerticalGrid(
        columns = GridCells.Adaptive(GlassCellMinWidth),
        modifier = modifier,
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        // Scrolls with the glasses, so they stay reachable in landscape or with a large font.
        item(key = "progress", span = { GridItemSpan(maxLineSpan) }) {
            DayHeader(state, showDate = showDate)
        }
        items(state.glasses, key = GlassItem::id) { glass ->
            FullGlass(
                volume = volumeText(glass.volume, state.isOunce),
                isNew = glass.id !in loggedBeforeShown,
                onRemove = { onRemoveGlass(glass.id) },
                modifier = Modifier.animateItem(fadeInSpec = null, fadeOutSpec = null),
            )
        }
        items(state.emptyGlassCount, key = { "empty-$it" }) {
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

// A tapped glass drains first; it is removed only once it is empty.
@Composable
private fun LazyGridItemScope.FullGlass(
    volume: String,
    isNew: Boolean,
    onRemove: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val fillLevel = remember { Animatable(if (isNew) 0f else 1f) }
    val scope = rememberCoroutineScope()
    var isRemoving by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        if (isNew) fillLevel.animateTo(1f, tween(FILL_DURATION_MILLIS))
    }
    GlassCell(
        fillLevel = { fillLevel.value },
        volume = volume,
        description = stringResource(R.string.tracking_remove_glass, volume),
        onClick = {
            if (!isRemoving) {
                isRemoving = true
                scope.launch {
                    fillLevel.animateTo(0f, tween(FILL_DURATION_MILLIS))
                    onRemove()
                }
            }
        },
        modifier = modifier.testTag(FULL_GLASS),
    )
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
