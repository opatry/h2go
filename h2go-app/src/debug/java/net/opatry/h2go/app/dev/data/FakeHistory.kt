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

package net.opatry.h2go.app.dev.data

import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.isoDayNumber
import kotlinx.datetime.minus
import kotlinx.datetime.plus
import kotlinx.datetime.toInstant
import net.opatry.h2go.preference.domain.UserPreferences
import net.opatry.h2go.preference.domain.VolumeUnit
import net.opatry.h2go.tracking.domain.Glass
import kotlin.random.Random
import kotlin.time.Duration.Companion.hours

/**
 * Generated history for screenshots and demos. The same [today] and time zone always give the same data, so a
 * screenshot can be taken again and look the same.
 */
object FakeHistory {

    const val MONTHS = 6
    private const val SEED = 2026
    private const val GLASS_VOLUME = 250
    private const val DAILY_TARGET = 2000
    private const val PERCENT = 100
    private const val PERCENT_WITHOUT_DATA = 12
    private const val WEEKDAY_GLASSES = 8
    private const val WEEKEND_GLASSES = 6
    private const val GLASS_SPREAD = 2
    private const val TODAY_GLASSES = 3
    private const val FIRST_HOUR = 7
    private const val LAST_HOUR = 22
    private const val WEEKEND_FROM_ISO_DAY = 6

    fun generate(today: LocalDate, timeZone: TimeZone): FakeData {
        val random = Random(SEED)
        val first = today.minus(MONTHS, DateTimeUnit.MONTH)
        val glasses = generateSequence(first) { it.plus(1, DateTimeUnit.DAY) }
            .takeWhile { it <= today }
            .flatMap { date -> glassesOn(date, today, random, timeZone) }
            .toList()
        return FakeData(
            preferences = UserPreferences(
                dailyTarget = DAILY_TARGET,
                glassVolume = GLASS_VOLUME,
                volumeUnit = VolumeUnit.Milliliter,
                areNotificationsEnabled = false,
                notificationsFrequency = 2.hours,
            ),
            glasses = glasses,
        )
    }

    private fun glassesOn(date: LocalDate, today: LocalDate, random: Random, timeZone: TimeZone): List<FakeGlass> {
        val base = if (date.dayOfWeek.isoDayNumber >= WEEKEND_FROM_ISO_DAY) WEEKEND_GLASSES else WEEKDAY_GLASSES
        return when {
            date == today -> glassesAt(date, TODAY_GLASSES, timeZone)
            random.nextInt(PERCENT) < PERCENT_WITHOUT_DATA -> emptyList()
            else -> glassesAt(date, base + random.nextInt(-GLASS_SPREAD, GLASS_SPREAD + 1), timeZone)
        }
    }

    private fun glassesAt(date: LocalDate, count: Int, timeZone: TimeZone): List<FakeGlass> =
        (0 until count.coerceAtLeast(0)).map { index ->
            // Glasses are spread over the waking hours, one after another.
            val hour = FIRST_HOUR + index * (LAST_HOUR - FIRST_HOUR) / count.coerceAtLeast(1)
            val loggedAt = LocalDateTime(date.year, date.month, date.day, hour, 0).toInstant(timeZone)
            FakeGlass(
                date = date,
                glass = Glass(
                    id = "fake-$date-$index",
                    volume = GLASS_VOLUME,
                    unit = VolumeUnit.Milliliter,
                    loggedAt = loggedAt,
                ),
            )
        }
}

data class FakeData(
    val preferences: UserPreferences,
    val glasses: List<FakeGlass>,
)

data class FakeGlass(
    val date: LocalDate,
    val glass: Glass,
)
