/*
 * Copyright (c) 2026 Olivier Patry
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

import android.text.format.DateFormat
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalConfiguration
import kotlinx.datetime.LocalDate
import kotlinx.datetime.toJavaLocalDate
import net.opatry.h2go.tracking.presentation.HistoryRangeOption
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
internal fun rememberHistoryFormatters(): HistoryFormatters {
    val locale = LocalConfiguration.current.locales[0]
    return remember(locale) { HistoryFormatters(locale) }
}

/** Date texts of the history, in the locale of the device. */
internal class HistoryFormatters(private val locale: Locale) {
    private val dayFormatter = formatter(locale, "d")
    private val weekdayFormatter = formatter(locale, "EEE")
    private val monthShortFormatter = formatter(locale, "MMM")
    private val fullDayFormatter = formatter(locale, "EEEEdMMMM")
    private val monthYearFormatter = formatter(locale, "MMMMy")
    private val yearFormatter = formatter(locale, "y")

    fun labelOf(range: HistoryRangeOption, date: LocalDate, selected: LocalDate?): String = when (range) {
        HistoryRangeOption.Week -> weekdayFormatter.format(date.toJavaLocalDate())
        HistoryRangeOption.Month ->
            if (isMonthDayLabelled(date.day, selected?.day)) dayFormatter.format(date.toJavaLocalDate()) else ""
        HistoryRangeOption.Year -> monthShortFormatter.format(date.toJavaLocalDate())
    }

    fun fullDay(date: LocalDate): String = fullDayFormatter.format(date.toJavaLocalDate())

    fun weekNumber(date: LocalDate): Int = weekNumber(date, locale)

    fun dayRange(start: LocalDate, end: LocalDate): String = dayRangeText(start, end, locale)

    fun month(date: LocalDate): String = monthYearFormatter.format(date.toJavaLocalDate())

    fun year(date: LocalDate): String = yearFormatter.format(date.toJavaLocalDate())

    private fun formatter(locale: Locale, skeleton: String): DateTimeFormatter =
        DateTimeFormatter.ofPattern(DateFormat.getBestDateTimePattern(locale, skeleton), locale)
}
