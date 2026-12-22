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

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ListItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import net.opatry.h2go.app.data.DATABASE_NAME
import net.opatry.h2go.app.dev.data.FAKE_DATABASE_NAME
import net.opatry.h2go.app.dev.data.FakeHistory
import net.opatry.h2go.designsystem.component.H2GoListGroup
import net.opatry.h2go.designsystem.component.H2GoSwitchItem
import net.opatry.h2go.designsystem.component.h2goListItemColors

@Suppress("LongParameterList") // the state and actions of each tool
@Composable
internal fun ToolingTab(
    isFakeDataOn: Boolean,
    isBusy: Boolean,
    onSetFakeData: (Boolean) -> Unit,
    onResetOnboarding: () -> Unit,
    onSimulateReminder: () -> Unit,
    bottomPadding: Dp,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(start = 16.dp, top = 16.dp, end = 16.dp, bottom = bottomPadding),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        H2GoListGroup {
            row { shapes ->
                H2GoSwitchItem(
                    checked = isFakeDataOn,
                    onCheckedChange = onSetFakeData,
                    shapes = shapes,
                    enabled = !isBusy,
                    supportingContent = {
                        Text(
                            "${FakeHistory.MONTHS} months of generated history, in its own database. " +
                                "Switch off to get your own data back. The app restarts on each switch.",
                        )
                    },
                ) {
                    Text("Fake data")
                }
            }
            row { shapes ->
                ListItem(
                    supportingContent = { Text("Shows the welcome screens again. The app restarts.") },
                    trailingContent = {
                        OutlinedButton(onClick = onResetOnboarding, enabled = !isBusy) {
                            Text("Reset")
                        }
                    },
                    shapes = shapes,
                    colors = h2goListItemColors(),
                ) {
                    Text("Onboarding")
                }
            }
            row { shapes ->
                ListItem(
                    supportingContent = {
                        Text("Posts the reminder notification now. Needs notifications allowed for H2Go.")
                    },
                    trailingContent = {
                        OutlinedButton(onClick = onSimulateReminder) {
                            Text("Send")
                        }
                    },
                    shapes = shapes,
                    colors = h2goListItemColors(),
                ) {
                    Text("Reminder notification")
                }
            }
        }
        Text(
            text = "Active database: ${if (isFakeDataOn) FAKE_DATABASE_NAME else DATABASE_NAME}",
        )
    }
}
