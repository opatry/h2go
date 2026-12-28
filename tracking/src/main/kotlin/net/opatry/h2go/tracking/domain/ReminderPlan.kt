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

import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.atStartOfDayIn
import kotlinx.datetime.plus
import kotlinx.datetime.toLocalDateTime
import net.opatry.h2go.preference.domain.ReminderWindow
import kotlin.time.Duration
import kotlin.time.Duration.Companion.hours
import kotlin.time.Instant

/** What the reminders of today depend on, as read at one moment. */
data class ReminderState(
    /** When the last glass of today was logged, or null when none was. */
    val lastGlassAt: Instant?,
    /** When the reminder clock last started, see [ReminderLog]. Null when it never started. */
    val lastReminderAt: Instant? = null,
    val goalReached: Boolean,
    val frequency: Duration,
    val window: ReminderWindow,
)

/**
 * When to act next. If [remind] is true, the reminder is due at [at]. Otherwise [at] is only the moment
 * to look again: nothing is due before it.
 */
data class ReminderPlan(
    val at: Instant,
    val remind: Boolean,
)

/**
 * The next reminder for [state] as seen at [now], in [zone].
 *
 * The time since the last glass or reminder counts from the start of the window at the earliest, so a glass or
 * reminder from before the window does not make the first one come earlier. Reminders stop for the day once the
 * goal is reached, and resume at the start of the next window.
 */
fun nextReminderPlan(now: Instant, zone: TimeZone, state: ReminderState): ReminderPlan {
    val today = now.toLocalDateTime(zone).date
    val windowStart = today.windowStart(state.window.startHour, zone)
    val windowEnd = today.atStartOfDayIn(zone) + state.window.endHour.hours
    val tomorrowStart = today.plus(1, DateTimeUnit.DAY).windowStart(state.window.startHour, zone)
    if (state.goalReached || now >= windowEnd) {
        return ReminderPlan(at = tomorrowStart, remind = false)
    }
    val anchor = maxOf(windowStart, state.lastGlassAt ?: windowStart, state.lastReminderAt ?: windowStart)
    val due = anchor + state.frequency
    return when {
        due >= windowEnd -> ReminderPlan(at = tomorrowStart, remind = false)
        due <= now -> ReminderPlan(at = now, remind = true)
        else -> ReminderPlan(at = due, remind = true)
    }
}

private fun LocalDate.windowStart(startHour: Int, zone: TimeZone): Instant =
    atStartOfDayIn(zone) + startHour.hours
