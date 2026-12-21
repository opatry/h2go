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

package net.opatry.h2go.tracking.presentation

import kotlinx.datetime.LocalDate

/** Sample states for previews, so UI files do not build them by hand. */
internal fun previewTodayState(
    glassCount: Int,
    isOunce: Boolean = false,
    target: Int = 2000,
    glassVolume: Int = 250,
) = TodayUiState.Ready(
    date = LocalDate(year = 2026, month = 12, day = 21),
    isOunce = isOunce,
    consumedVolume = glassCount * glassVolume,
    target = target,
    glasses = List(glassCount) { GlassItem(id = "$it", volume = glassVolume) },
    emptyGlassCount = (target / glassVolume - glassCount).coerceAtLeast(0),
    glassVolume = glassVolume,
)
