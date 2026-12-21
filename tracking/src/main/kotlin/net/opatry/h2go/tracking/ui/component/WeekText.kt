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

package net.opatry.h2go.tracking.ui.component

import android.icu.text.DateIntervalFormat
import android.icu.util.DateInterval
import android.icu.util.TimeZone
import kotlinx.datetime.LocalDate
import kotlinx.datetime.toJavaLocalDate
import java.time.ZoneOffset
import java.time.temporal.WeekFields
import java.util.Locale

/** Week number in the calendar of the [locale], which sets the first day of the week and which week is the first. */
internal fun weekNumber(date: LocalDate, locale: Locale): Int =
    date.toJavaLocalDate().get(WeekFields.of(locale).weekOfWeekBasedYear())

/** Both days with short months, in the order of the [locale]. A month shared by both days is given once. */
internal fun dayRangeText(start: LocalDate, end: LocalDate, locale: Locale): String {
    val format = DateIntervalFormat.getInstance("dMMM", locale).apply { timeZone = TimeZone.GMT_ZONE }
    return format.format(DateInterval(start.utcMillis(), end.utcMillis()))
}

private fun LocalDate.utcMillis(): Long =
    toJavaLocalDate().atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
