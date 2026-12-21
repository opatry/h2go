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

package net.opatry.h2go.app.dev.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import net.opatry.h2go.designsystem.H2GoTheme
import net.opatry.h2go.designsystem.chartSelection
import net.opatry.h2go.designsystem.component.H2GoBottomSheet
import net.opatry.h2go.designsystem.component.H2GoButton
import net.opatry.h2go.designsystem.component.H2GoEmptyState
import net.opatry.h2go.designsystem.component.H2GoImmersive
import net.opatry.h2go.designsystem.component.H2GoListGroup
import net.opatry.h2go.designsystem.component.H2GoSegmentedControl
import net.opatry.h2go.designsystem.component.H2GoSwitchItem
import net.opatry.h2go.designsystem.component.ReminderFrequencySlider
import net.opatry.h2go.designsystem.component.VolumeStepper
import net.opatry.h2go.designsystem.component.h2goListItemColors
import net.opatry.h2go.designsystem.component.volumeText
import net.opatry.h2go.designsystem.progress
import net.opatry.h2go.designsystem.targetReached
import net.opatry.h2go.designsystem.water
import net.opatry.lucideicons.ChartColumnLight
import net.opatry.lucideicons.LucideIcons

/**
 * Every shared component in its states, in the light or dark theme whatever the theme of the app. Its labels are
 * English; the components show their own translated text.
 */
@Composable
internal fun DesignSystemTab(isDark: Boolean, bottomPadding: Dp, modifier: Modifier = Modifier) {
    H2GoTheme(darkTheme = isDark) {
        Surface(modifier = modifier.fillMaxSize()) {
            Catalogue(bottomPadding = bottomPadding)
        }
    }
}

@Composable
private fun Catalogue(bottomPadding: Dp) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(start = 16.dp, top = 16.dp, end = 16.dp, bottom = bottomPadding),
        verticalArrangement = Arrangement.spacedBy(24.dp),
    ) {
        CatalogueSection("Colours") { ColourSwatches() }
        CatalogueSection("Typography") {
            Text("Headline medium", style = MaterialTheme.typography.headlineMedium)
            Text("Title large", style = MaterialTheme.typography.titleLarge)
            Text("Body large", style = MaterialTheme.typography.bodyLarge)
            Text("Label small", style = MaterialTheme.typography.labelSmall)
        }
        CatalogueSection("H2GoButton") {
            H2GoButton(onClick = {}) { Text("Add a glass") }
            H2GoButton(onClick = {}, enabled = false) { Text("Disabled") }
        }
        CatalogueSection("H2GoLoadingIndicator") { LoadingIndicatorShowcase() }
        CatalogueSection("H2GoSegmentedControl") {
            var range by remember { mutableStateOf("Week") }
            H2GoSegmentedControl(
                options = listOf("Week", "Month", "Year"),
                selected = range,
                onSelected = { range = it },
                labelOf = { it },
            )
        }
        CatalogueSection("VolumeStepper") {
            var target by remember { mutableIntStateOf(CATALOGUE_TARGET) }
            VolumeStepper(
                valueText = volumeText(target, isOunce = false),
                canDecrease = target > MIN_TARGET,
                canIncrease = target < MAX_TARGET,
                onDecrease = { target -= STEP },
                onIncrease = { target += STEP },
            )
        }
        CatalogueSection("ReminderFrequencySlider") {
            var hours by remember { mutableIntStateOf(2) }
            ReminderFrequencySlider(hours = hours, onHoursChanged = { hours = it })
            Text("Every $hours hours")
        }
        CatalogueSection("H2GoListGroup") {
            H2GoListGroup {
                listOf("First", "Middle", "Last").forEach { name ->
                    row { shapes ->
                        ListItem(onClick = {}, shapes = shapes, colors = h2goListItemColors()) { Text(name) }
                    }
                }
            }
        }
        CatalogueSection("H2GoSwitchItem") {
            var isOn by remember { mutableStateOf(true) }
            H2GoListGroup {
                row { shapes ->
                    H2GoSwitchItem(checked = isOn, onCheckedChange = { isOn = it }, shapes = shapes) {
                        Text("The whole row is the switch")
                    }
                }
                row(visible = isOn) { shapes ->
                    ListItem(shapes = shapes, colors = h2goListItemColors()) { Text("Shown when it is on") }
                }
            }
        }
        CatalogueSection("H2GoBottomSheet") {
            var isOpen by remember { mutableStateOf(false) }
            H2GoButton(onClick = { isOpen = true }) { Text("Open") }
            if (isOpen) {
                H2GoBottomSheet(title = "Title", onDismiss = { isOpen = false }) { close ->
                    H2GoButton(onClick = close, modifier = Modifier.fillMaxWidth()) { Text("Close") }
                }
            }
        }
        CatalogueSection("H2GoImmersive") {
            H2GoImmersive(modifier = Modifier.height(96.dp)) {
                Text("Same colours in both themes", modifier = Modifier.padding(16.dp))
            }
        }
        CatalogueSection("H2GoEmptyState") {
            H2GoEmptyState(
                icon = LucideIcons.ChartColumnLight,
                title = "Nothing logged in this period",
                description = "Log a glass today and your history appears here.",
            )
        }
    }
}

@Composable
private fun CatalogueSection(title: String, content: @Composable () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(title, style = MaterialTheme.typography.titleMedium)
        content()
    }
}

@Composable
private fun ColourSwatches() {
    val scheme = MaterialTheme.colorScheme
    val swatches = listOf(
        "primary" to scheme.primary,
        "primaryContainer" to scheme.primaryContainer,
        "secondary" to scheme.secondary,
        "tertiary" to scheme.tertiary,
        "water" to scheme.water,
        "progress" to scheme.progress,
        "targetReached" to scheme.targetReached,
        "chartSelection" to scheme.chartSelection,
        "surface" to scheme.surface,
        "surfaceContainer" to scheme.surfaceContainer,
        "surfaceVariant" to scheme.surfaceVariant,
        "error" to scheme.error,
    )
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        swatches.forEach { (name, color) -> Swatch(name = name, color = color) }
    }
}

@Composable
private fun Swatch(name: String, color: Color) {
    Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(width = 56.dp, height = 32.dp)
                .background(color, RoundedCornerShape(8.dp)),
        )
        Text(name, modifier = Modifier.padding(start = 12.dp))
    }
}

private const val MIN_TARGET = 500
private const val MAX_TARGET = 4000
private const val STEP = 250

private const val CATALOGUE_TARGET = 2000
