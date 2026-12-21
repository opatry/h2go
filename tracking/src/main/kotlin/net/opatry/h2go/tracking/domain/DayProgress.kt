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

package net.opatry.h2go.tracking.domain

import kotlinx.datetime.LocalDate
import net.opatry.h2go.preference.domain.VolumeUnit

/** Progress of a day, with every volume in the [unit] the user reads now. */
data class DayProgress(
    val date: LocalDate,
    val unit: VolumeUnit,
    val target: Int,
    val consumedVolume: Int,
    val glasses: List<LoggedGlass>,
    /** Glasses of [glassVolume] still needed to reach the target, the last one possibly going over it. */
    val emptyGlassCount: Int,
    /** Volume of the next glass to add. */
    val glassVolume: Int,
)

data class LoggedGlass(
    val id: String,
    val volume: Int,
)
