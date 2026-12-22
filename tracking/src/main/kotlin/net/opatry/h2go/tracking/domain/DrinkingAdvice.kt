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

import kotlinx.datetime.TimeZone
import kotlinx.datetime.atStartOfDayIn
import kotlinx.datetime.toLocalDateTime
import net.opatry.h2go.preference.domain.ReminderWindow
import kotlin.math.max
import kotlin.time.Duration.Companion.hours
import kotlin.time.Instant

/** Advice on Today when the total of the day is above the limit: the limit is still rising, or it has reached its top. */
enum class DrinkingAdvice {
    Rising,
    Peak,
}

private const val START_LIMIT_ML = 750.0
private const val MIN_PEAK_LIMIT_ML = 3000.0
private const val ABOVE_GOAL_ML = 1000.0
private const val RISE_FRACTION = 0.75

/**
 * Product choice, not a medical one, and never shown as a figure: the limit starts at 0.75 L and rises evenly
 * until three quarters of the reminder window, up to 3 L or the goal + 1 L, whichever is higher.
 * Only the total of the day and the time count, never when each glass was logged.
 */
fun drinkingAdvice(
    consumedMl: Double,
    now: Instant,
    zone: TimeZone,
    window: ReminderWindow,
    goalMl: Double,
): DrinkingAdvice? {
    val start = now.toLocalDateTime(zone).date.atStartOfDayIn(zone)
    val windowStart = start + window.startHour.hours
    val windowEnd = start + window.endHour.hours
    val riseEnd = windowStart + (windowEnd - windowStart) * RISE_FRACTION
    val limitMl = limitMl(now, windowStart, riseEnd, peakMl = max(MIN_PEAK_LIMIT_ML, goalMl + ABOVE_GOAL_ML))
    if (consumedMl <= limitMl) return null
    return if (now < riseEnd) DrinkingAdvice.Rising else DrinkingAdvice.Peak
}

private fun limitMl(now: Instant, riseStart: Instant, riseEnd: Instant, peakMl: Double): Double = when {
    now <= riseStart -> START_LIMIT_ML
    now >= riseEnd -> peakMl
    else -> START_LIMIT_ML + (peakMl - START_LIMIT_ML) * ((now - riseStart) / (riseEnd - riseStart))
}
