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

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import net.opatry.h2go.designsystem.H2GoDimens
import net.opatry.h2go.designsystem.R
import net.opatry.lucideicons.LucideIcons
import net.opatry.lucideicons.Minus
import net.opatry.lucideicons.Plus

/** A value between a minus and a plus button, for volumes that move by one step at a time. */
@Suppress("LongParameterList")
@Composable
fun VolumeStepper(
    valueText: String,
    canDecrease: Boolean,
    canIncrease: Boolean,
    onDecrease: () -> Unit,
    onIncrease: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        FilledTonalIconButton(
            onClick = onDecrease,
            modifier = Modifier.size(H2GoDimens.ActionHeight),
            enabled = canDecrease,
            shape = MaterialTheme.shapes.medium,
        ) {
            Icon(
                imageVector = LucideIcons.Minus,
                contentDescription = stringResource(R.string.design_system_decrease),
            )
        }
        Text(
            text = valueText,
            style = MaterialTheme.typography.headlineLarge,
        )
        FilledTonalIconButton(
            onClick = onIncrease,
            modifier = Modifier.size(H2GoDimens.ActionHeight),
            enabled = canIncrease,
            shape = MaterialTheme.shapes.medium,
        ) {
            Icon(
                imageVector = LucideIcons.Plus,
                contentDescription = stringResource(R.string.design_system_increase),
            )
        }
    }
}
