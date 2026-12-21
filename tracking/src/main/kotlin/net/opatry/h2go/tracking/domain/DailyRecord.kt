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
import net.opatry.h2go.preference.domain.convert
import kotlin.math.roundToInt
import kotlin.time.Instant

/** What was drunk on [date], with the [target] and [unit] that applied that day. */
data class DailyRecord(
    val date: LocalDate,
    val target: Int,
    val unit: VolumeUnit,
    val glasses: List<Glass> = emptyList(),
)

/** One logged glass. It keeps its own volume and unit, so later preference changes never alter it. */
data class Glass(
    val id: String,
    val volume: Int,
    val unit: VolumeUnit,
    val loggedAt: Instant,
)

/** Volume of all the glasses, converted to [unit]. Rounded once, on the total, so small errors do not add up. */
fun DailyRecord.consumedVolumeIn(unit: VolumeUnit): Int =
    glasses.sumOf { it.unit.convert(it.volume, to = unit) }.roundToInt()

fun DailyRecord.targetIn(unit: VolumeUnit): Int = this.unit.convert(target, to = unit).roundToInt()

fun Glass.volumeIn(unit: VolumeUnit): Int = this.unit.convert(volume, to = unit).roundToInt()
