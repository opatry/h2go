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

package net.opatry.h2go.app.sync.presentation

import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.daysUntil
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant

/** How long ago this device last synced, at the precision the Settings row shows. */
sealed interface SyncAge {
    data object Never : SyncAge

    data object JustNow : SyncAge

    data class Minutes(val count: Int) : SyncAge

    data class Hours(val count: Int) : SyncAge

    data object Yesterday : SyncAge

    data class Days(val count: Int) : SyncAge

    /** More than a week ago: the day itself, without hours. */
    data class Date(val date: LocalDate) : SyncAge

    companion object {
        private const val MAX_RELATIVE_DAYS = 7

        /** Counts days by the calendar in [zone], so that "yesterday" means the day before, not 24 hours earlier. */
        fun between(lastSyncedAt: Instant?, now: Instant, zone: TimeZone): SyncAge = when {
            lastSyncedAt == null -> Never
            now - lastSyncedAt < 1.minutes -> JustNow
            now - lastSyncedAt < 1.hours -> Minutes((now - lastSyncedAt).inWholeMinutes.toInt())
            else -> since(lastSyncedAt, now, zone)
        }

        private fun since(lastSyncedAt: Instant, now: Instant, zone: TimeZone): SyncAge {
            val day = lastSyncedAt.toLocalDateTime(zone).date
            val days = day.daysUntil(now.toLocalDateTime(zone).date)
            return when {
                days == 0 -> Hours((now - lastSyncedAt).inWholeHours.toInt())
                days == 1 -> Yesterday
                days <= MAX_RELATIVE_DAYS -> Days(days)
                else -> Date(day)
            }
        }
    }
}
