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

package net.opatry.h2go.app.dev

import android.content.Context
import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavBackStack
import androidx.navigation3.runtime.NavKey
import net.opatry.h2go.app.data.DATABASE_NAME
import net.opatry.h2go.app.dev.data.DevDataSets
import net.opatry.h2go.app.dev.data.FAKE_DATABASE_NAME
import net.opatry.h2go.app.dev.data.isFakeDataEnabled
import net.opatry.h2go.app.dev.ui.DevMenuScreen
import net.opatry.h2go.settings.ui.DeveloperItem
import net.opatry.h2go.settings.ui.DeveloperSection
import net.opatry.lucideicons.LucideIcons
import net.opatry.lucideicons.Settings
import org.koin.android.ext.koin.androidContext
import org.koin.core.module.Module
import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.module

// Debug builds only. The developer tools are wired into the app by the same names in the release source set,
// which provides nothing.

val devToolsModules: List<Module> = listOf(
    module {
        single { DevDataSets(androidContext()) }
        viewModelOf(::DevMenuViewModel)
    },
)

/** The database of the active data set: the user's own, or the fake one when fake data is on. */
internal fun databaseName(context: Context): String =
    if (isFakeDataEnabled(context)) FAKE_DATABASE_NAME else DATABASE_NAME

fun EntryProviderScope<NavKey>.devToolsEntries(backStack: NavBackStack<NavKey>) {
    entry<DevMenuRoute> {
        DevMenuScreen(onBack = { backStack.removeLastOrNull() })
    }
}

fun devToolsSettingsSection(backStack: NavBackStack<NavKey>): DeveloperSection = DeveloperSection(
    title = "Development",
    items = listOf(
        DeveloperItem(
            icon = LucideIcons.Settings,
            title = "Developer tools",
            supporting = "Fake data and design system",
            onClick = { backStack.add(DevMenuRoute) },
        ),
    ),
)
