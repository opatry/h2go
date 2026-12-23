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

package net.opatry.h2go.app.sync.ui

import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import net.opatry.h2go.R
import net.opatry.h2go.app.sync.presentation.RestoreRecapUiState
import net.opatry.h2go.app.sync.presentation.RestoreRecapViewModel
import net.opatry.h2go.designsystem.H2GoTheme
import org.koin.androidx.compose.koinViewModel

/** Shows the restored preferences once, over Today. Settings is one tap away. */
@Composable
fun RestoreRecapDialog(
    onOpenSettings: () -> Unit,
    viewModel: RestoreRecapViewModel = koinViewModel(),
) {
    LaunchedEffect(viewModel) {
        viewModel.loadRestoreRecap()
    }
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val shown = uiState as? RestoreRecapUiState.Shown ?: return
    RestoreRecapContent(
        state = shown,
        onDismiss = viewModel::dismiss,
        onOpenSettings = {
            viewModel.dismiss()
            onOpenSettings()
        },
    )
}

@Composable
internal fun RestoreRecapContent(
    state: RestoreRecapUiState.Shown,
    onDismiss: () -> Unit,
    onOpenSettings: () -> Unit,
) {
    val unitFormat = if (state.isOunce) R.string.widget_volume_oz else R.string.widget_volume_ml
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.restore_recap_title)) },
        text = {
            Text(
                text = listOf(
                    stringResource(R.string.restore_recap_message),
                    stringResource(
                        R.string.restore_recap_target,
                        stringResource(unitFormat, state.dailyTarget.toString())
                    ),
                    stringResource(
                        R.string.restore_recap_glass,
                        stringResource(unitFormat, state.glassVolume.toString())
                    ),
                ).joinToString(separator = "\n\n"),
            )
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.restore_recap_dismiss)) }
        },
        dismissButton = {
            TextButton(onClick = onOpenSettings) { Text(stringResource(R.string.restore_recap_settings)) }
        },
    )
}

@PreviewLightDark
@Composable
private fun RestoreRecapContentPreview() {
    H2GoTheme {
        RestoreRecapContent(
            state = RestoreRecapUiState.Shown(
                dailyTarget = 2000,
                glassVolume = 250,
                isOunce = false
            ),
            onDismiss = {},
            onOpenSettings = {},
        )
    }
}
