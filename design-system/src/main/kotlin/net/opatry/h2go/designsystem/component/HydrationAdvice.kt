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

package net.opatry.h2go.designsystem.component

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import net.opatry.h2go.designsystem.R
import net.opatry.lucideicons.ExternalLink
import net.opatry.lucideicons.Info
import net.opatry.lucideicons.LucideIcons

/**
 * A hydration message: its icon and text start on the left, and the info button, when asked, ends on the right.
 * The text takes the free width, so the button is never pushed off the screen.
 */
@Composable
fun HydrationMessage(
    text: String,
    icon: ImageVector,
    showsInfoButton: Boolean,
    modifier: Modifier = Modifier,
) {
    Row(modifier = modifier.fillMaxWidth(), verticalAlignment = Alignment.Top) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            modifier = Modifier.size(20.dp),
            tint = MaterialTheme.colorScheme.primary,
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = text,
            modifier = Modifier.weight(1f),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        if (showsInfoButton) {
            HydrationAdviceInfoButton()
        }
    }
}

/** Info icon next to a piece of hydration advice: opens [HydrationAdviceSheet]. */
@Composable
fun HydrationAdviceInfoButton(modifier: Modifier = Modifier) {
    var isShown by rememberSaveable { mutableStateOf(false) }
    IconButton(onClick = { isShown = true }, modifier = modifier) {
        Icon(
            imageVector = LucideIcons.Info,
            contentDescription = stringResource(R.string.design_system_advice_info_description),
        )
    }
    if (isShown) {
        HydrationAdviceSheet(onDismiss = { isShown = false })
    }
}

/** Short general explanation of the advice, with a reference to read more. Shared by every screen that gives it. */
@Composable
fun HydrationAdviceSheet(onDismiss: () -> Unit) {
    val openUrl = LocalOpenUrl.current
    val referenceUrl = stringResource(R.string.design_system_advice_reference_url)
    H2GoBottomSheet(title = stringResource(R.string.design_system_advice_title), onDismiss = onDismiss) {
        Text(
            text = stringResource(R.string.design_system_advice_text),
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.padding(bottom = 16.dp),
        )
        H2GoListGroup {
            row { shapes ->
                ListItem(
                    onClick = { openUrl(referenceUrl) },
                    trailingContent = {
                        Icon(imageVector = LucideIcons.ExternalLink, contentDescription = null)
                    },
                    shapes = shapes,
                ) {
                    Text(text = stringResource(R.string.design_system_advice_reference_title))
                }
            }
        }
    }
}
