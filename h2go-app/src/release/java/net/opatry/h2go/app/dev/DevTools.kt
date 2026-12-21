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

// Same signatures as in debug builds, which use these parameters.
@file:Suppress(
    "UnusedParameter",
    "FunctionOnlyReturningConstant",
    "EmptyFunctionBlock",
)

package net.opatry.h2go.app.dev

import android.content.Context
import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavBackStack
import androidx.navigation3.runtime.NavKey
import net.opatry.h2go.app.data.DATABASE_NAME
import net.opatry.h2go.settings.ui.DeveloperSection
import org.koin.core.module.Module

// Release builds ship no developer tools: no menu, no fake data, always the user's database.

val devToolsModules: List<Module> = emptyList()

internal fun databaseName(context: Context): String = DATABASE_NAME

fun EntryProviderScope<NavKey>.devToolsEntries(backStack: NavBackStack<NavKey>) {
}

fun devToolsSettingsSection(backStack: NavBackStack<NavKey>): DeveloperSection? = null
