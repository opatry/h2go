/*
 * Copyright (c) 2026 Olivier Patry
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

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import net.opatry.h2go.designsystem.H2GoMotion
import net.opatry.h2go.designsystem.component.H2GoButton
import net.opatry.h2go.designsystem.component.H2GoLoadingIndicator

/** Each loading indicator in the place it is meant for, in its color variants. */
@Composable
internal fun LoadingIndicatorShowcase() {
    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        FallingDropsShowcase()
        RockingGlassShowcase()
        DropRippleShowcase()
        FillingDropletShowcase()
    }
}

@Composable
private fun FallingDropsShowcase() {
    var isSaving by remember { mutableStateOf(true) }
    Showcase("FallingDrops: buttons, rows and small spots") {
        H2GoButton(onClick = { isSaving = !isSaving }) {
            LabelWithDrops(label = "Tap to toggle", isLoading = isSaving)
        }
        H2GoButton(onClick = {}, enabled = false) { LabelWithDrops(label = "Saving, disabled") }
        OutlinedButton(onClick = {}) { LabelWithDrops(label = "Outlined button") }
        LabelWithDrops(label = "In a row of text")
    }
}

@Composable
private fun LabelWithDrops(label: String, isLoading: Boolean = true) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label)
        AnimatedVisibility(
            visible = isLoading,
            enter = fadeIn(tween(H2GoMotion.SHORT)) + expandHorizontally(tween(H2GoMotion.SHORT)),
            exit = fadeOut(tween(H2GoMotion.SHORT)) + shrinkHorizontally(tween(H2GoMotion.SHORT)),
        ) {
            H2GoLoadingIndicator.FallingDrops()
        }
    }
}

@Composable
private fun RockingGlassShowcase() {
    Showcase("RockingGlass: a screen or a large area, multi and mono color") {
        LargeArea { H2GoLoadingIndicator.RockingGlass(modifier = Modifier.size(96.dp)) }
        LargeArea(color = MaterialTheme.colorScheme.primary) {
            H2GoLoadingIndicator.RockingGlass(
                modifier = Modifier.size(96.dp),
                colors = H2GoLoadingIndicator.monoColor(),
            )
        }
    }
}

@Composable
private fun DropRippleShowcase() {
    Showcase("DropRipple: a calm wait in an empty area") {
        LargeArea { H2GoLoadingIndicator.DropRipple(modifier = Modifier.size(96.dp)) }
    }
}

@Composable
private fun FillingDropletShowcase() {
    var progress by remember { mutableFloatStateOf(INITIAL_PROGRESS) }
    Showcase("FillingDroplet: known progress only, multi and mono color") {
        LargeArea {
            H2GoLoadingIndicator.FillingDroplet(progress = { progress }, modifier = Modifier.size(96.dp))
        }
        LargeArea(color = MaterialTheme.colorScheme.primary) {
            H2GoLoadingIndicator.FillingDroplet(
                progress = { progress },
                modifier = Modifier.size(96.dp),
                colors = H2GoLoadingIndicator.monoColor(),
            )
        }
        Slider(value = progress, onValueChange = { progress = it })
    }
}

@Composable
private fun Showcase(title: String, content: @Composable () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(title, style = MaterialTheme.typography.bodyMedium)
        content()
    }
}

@Composable
private fun LargeArea(
    color: Color = MaterialTheme.colorScheme.surfaceContainer,
    content: @Composable () -> Unit,
) {
    Surface(color = color, shape = MaterialTheme.shapes.large) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(160.dp),
            contentAlignment = Alignment.Center,
        ) {
            content()
        }
    }
}

private const val INITIAL_PROGRESS = 0.6f
