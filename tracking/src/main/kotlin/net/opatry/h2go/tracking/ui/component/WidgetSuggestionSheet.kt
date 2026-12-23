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

package net.opatry.h2go.tracking.ui.component

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import net.opatry.h2go.designsystem.component.H2GoBottomSheet
import net.opatry.h2go.designsystem.component.H2GoButton
import net.opatry.h2go.tracking.R

/** Offers to add the home screen widget. Swiping it away is the same as "Not now". */
@Composable
internal fun WidgetSuggestionSheet(
    onAdd: () -> Unit,
    onDismiss: () -> Unit,
) {
    H2GoBottomSheet(title = stringResource(R.string.tracking_widget_title), onDismiss = onDismiss) { close ->
        Text(
            text = stringResource(R.string.tracking_widget_body),
            style = MaterialTheme.typography.bodyMedium,
        )
        Spacer(modifier = Modifier.height(24.dp))
        H2GoButton(onClick = onAdd, modifier = Modifier.fillMaxWidth()) {
            Text(text = stringResource(R.string.tracking_widget_add))
        }
        TextButton(onClick = close, modifier = Modifier.fillMaxWidth()) {
            Text(text = stringResource(R.string.tracking_widget_later))
        }
    }
}
