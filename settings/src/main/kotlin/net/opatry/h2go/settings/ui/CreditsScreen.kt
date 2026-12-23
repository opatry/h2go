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

package net.opatry.h2go.settings.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.tooling.preview.PreviewParameterProvider
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import net.opatry.h2go.designsystem.H2GoTheme
import net.opatry.h2go.designsystem.component.H2GoListGroup
import net.opatry.h2go.designsystem.component.H2GoLoadingArea
import net.opatry.h2go.designsystem.component.H2GoScaffold
import net.opatry.h2go.designsystem.component.H2GoStateContent
import net.opatry.h2go.designsystem.component.H2GoTopBar
import net.opatry.h2go.designsystem.component.h2goListItemColors
import net.opatry.h2go.settings.R
import net.opatry.h2go.settings.presentation.Credit
import net.opatry.h2go.settings.presentation.CreditGroup
import net.opatry.h2go.settings.presentation.CreditsUiState
import net.opatry.h2go.settings.presentation.CreditsViewModel
import net.opatry.lucideicons.ExternalLink
import net.opatry.lucideicons.LucideIcons
import org.koin.androidx.compose.koinViewModel

/** Open source libraries and assets H2Go is built with. Each row opens the project page. */
@Composable
fun CreditsScreen(
    onBack: () -> Unit,
    onOpenUrl: (String) -> Unit,
    viewModel: CreditsViewModel = koinViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    LaunchedEffect(Unit) {
        viewModel.loadCredits()
    }

    CreditsScreen(
        uiState = uiState,
        onBack = onBack,
        onOpenUrl = onOpenUrl,
    )
}

@Composable
internal fun CreditsScreen(
    uiState: CreditsUiState,
    onBack: () -> Unit,
    onOpenUrl: (String) -> Unit,
) {
    val listState = rememberLazyListState()
    val topBarLifted by remember { derivedStateOf { listState.canScrollBackward } }

    H2GoScaffold(
        topBar = {
            H2GoTopBar(
                title = stringResource(R.string.credits_title),
                lifted = topBarLifted,
                onBack = onBack,
            )
        },
    ) { bottomPadding ->
        H2GoStateContent(state = uiState, modifier = Modifier.fillMaxSize()) { state ->
            when (state) {
                CreditsUiState.Idle -> Box(modifier = Modifier.fillMaxSize())
                CreditsUiState.Loading -> H2GoLoadingArea(modifier = Modifier.padding(bottom = bottomPadding))
                is CreditsUiState.Ready -> LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    state = listState,
                    contentPadding = PaddingValues(start = 16.dp, top = 8.dp, end = 16.dp, bottom = bottomPadding),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    items(state.groups, key = { it.maker }) { group ->
                        CreditGroupCard(group = group, onOpenUrl = onOpenUrl)
                    }
                }
            }
        }
    }
}

@Composable
private fun CreditGroupCard(
    group: CreditGroup,
    onOpenUrl: (String) -> Unit,
) {
    Column(modifier = Modifier.fillMaxWidth().padding(top = 16.dp)) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.secondaryContainer),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = group.initial.toString(),
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                )
            }
            Text(text = group.maker, style = MaterialTheme.typography.titleSmall)
        }
        H2GoListGroup {
            group.credits.forEach { credit ->
                row { shapes ->
                    ListItem(
                        onClick = { onOpenUrl(credit.url) },
                        supportingContent = {
                            Text(text = credit.description, maxLines = 3, overflow = TextOverflow.Ellipsis)
                        },
                        overlineContent = { Text(text = credit.license) },
                        trailingContent = {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                credit.version?.let { Text(text = it, style = MaterialTheme.typography.bodySmall) }
                                Icon(imageVector = LucideIcons.ExternalLink, contentDescription = null)
                            }
                        },
                        shapes = shapes,
                        colors = h2goListItemColors(),
                    ) {
                        Text(text = credit.name)
                    }
                }
            }
        }
    }
}

private class CreditsUiStateProvider : PreviewParameterProvider<CreditsUiState> {
    private val lucide = Credit(
        name = "Lucide",
        description = "Icons",
        version = null,
        license = "ISC License",
        url = "https://lucide.dev",
    )

    override val values: Sequence<CreditsUiState> = sequenceOf(
        CreditsUiState.Idle,
        CreditsUiState.Loading,
        CreditsUiState.Ready(groups = listOf(CreditGroup(maker = "Lucide", initial = 'L', credits = listOf(lucide)))),
    )
}

@PreviewLightDark
@Composable
private fun CreditsScreenPreview(
    @PreviewParameter(CreditsUiStateProvider::class) uiState: CreditsUiState,
) {
    H2GoTheme {
        CreditsScreen(
            uiState = uiState,
            onBack = {},
            onOpenUrl = {},
        )
    }
}
