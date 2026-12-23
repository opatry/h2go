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

package net.opatry.h2go.designsystem.component

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ListItemColors
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.ListItemShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import net.opatry.h2go.designsystem.H2GoMotion

/** Colors of the `ListItem`s of an [H2GoListGroup]. A [destructive] row, such as a delete, reads in the error color. */
@Composable
fun h2goListItemColors(destructive: Boolean = false): ListItemColors {
    val colors = ListItemDefaults.segmentedColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)
    if (!destructive) return colors
    val error = MaterialTheme.colorScheme.error
    return colors.copy(headlineColor = error, leadingIconColor = error)
}

private data class ListGroupRow(
    val visible: Boolean,
    val content: @Composable (ListItemShapes) -> Unit,
)

/** Collects the rows of an [H2GoListGroup]. */
class H2GoListGroupScope internal constructor() {
    private val rows = mutableListOf<ListGroupRow>()

    /**
     * Adds a row, usually a `ListItem` with the given shapes and [h2goListItemColors]. The row slides in and out when
     * [visible] changes.
     */
    fun row(visible: Boolean = true, content: @Composable (ListItemShapes) -> Unit) {
        rows.add(ListGroupRow(visible, content))
    }

    @Composable
    internal fun Rows() {
        val visibleRows = rows.filter { it.visible }
        rows.forEach { row ->
            val index = visibleRows.indexOf(row)
            AnimatedVisibility(
                visible = row.visible,
                enter = fadeIn(tween(H2GoMotion.SHORT)) + expandVertically(tween(H2GoMotion.SHORT)),
                exit = fadeOut(tween(H2GoMotion.SHORT)) + shrinkVertically(tween(H2GoMotion.SHORT)),
            ) {
                // The gap belongs to the row, so that it opens and closes with it.
                Box(modifier = Modifier.padding(top = if (index == 0) 0.dp else ListItemDefaults.SegmentedGap)) {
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
}

/** Rows in the segmented style: each row gets the shapes of its position among the visible rows. */
@Composable
fun H2GoListGroup(
    modifier: Modifier = Modifier,
    content: H2GoListGroupScope.() -> Unit,
) {
    Column(modifier = modifier) {
        H2GoListGroupScope().apply(content).Rows()
    }
}

/** An [H2GoListGroup] under a [title], as a section of a screen. */
@Composable
fun H2GoListGroup(
    title: String,
    modifier: Modifier = Modifier,
    content: H2GoListGroupScope.() -> Unit,
) {
    Column(modifier = modifier.padding(top = 16.dp)) {
        Text(
            text = title,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.primary,
        )
        H2GoListGroup(content = content)
    }
}
