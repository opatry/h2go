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

package net.opatry.h2go.tracking.domain

import net.opatry.h2go.diagnostics.Analytics
import net.opatry.h2go.diagnostics.AnalyticsEvent
import net.opatry.h2go.diagnostics.AnalyticsMarks
import kotlin.time.Clock

/**
 * Sends [event] at most once a day, for today: the event and its attributes make the key of the day's mark.
 * Returns false when it was already sent today.
 */
class SendOncePerDayUseCase(
    private val marks: AnalyticsMarks,
    private val analytics: Analytics,
    private val clock: Clock,
    private val timeZoneProvider: TimeZoneProvider,
) {
    suspend operator fun invoke(event: AnalyticsEvent): Boolean {
        val today = clock.currentDate(timeZoneProvider).toString()
        val key = (listOf(event.name) + event.attributes.values).joinToString(separator = ":")
        if (marks.read(key) == today) return false
        marks.write(key, today)
        analytics.send(event)
        return true
    }
}
