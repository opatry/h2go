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

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import net.opatry.h2go.R
import net.opatry.h2go.designsystem.H2GoTheme
import net.opatry.h2go.designsystem.component.H2GoButton
import net.opatry.h2go.designsystem.component.H2GoEmptyState
import net.opatry.h2go.designsystem.component.H2GoScaffold
import net.opatry.lucideicons.CloudCheck
import net.opatry.lucideicons.LucideIcons

/** Ends the onboarding of a returning user, whose data was found and restored. */
@Composable
fun WelcomeBackScreen(onContinue: () -> Unit) {
    H2GoScaffold(
        bottomAction = {
            H2GoButton(onClick = onContinue, modifier = Modifier.padding(horizontal = 24.dp).fillMaxWidth()) {
                Text(stringResource(R.string.onboarding_sync_continue))
            }
        },
    ) { bottomPadding ->
        Box(
            modifier = Modifier.fillMaxSize().padding(bottom = bottomPadding),
            contentAlignment = Alignment.Center,
        ) {
            H2GoEmptyState(
                icon = LucideIcons.CloudCheck,
                title = stringResource(R.string.onboarding_sync_restored_title),
                description = stringResource(R.string.onboarding_sync_restored_message),
                modifier = Modifier.verticalScroll(rememberScrollState()),
            )
        }
    }
}

@PreviewLightDark
@Composable
private fun WelcomeBackScreenPreview() {
    H2GoTheme {
        WelcomeBackScreen(onContinue = {})
    }
}
