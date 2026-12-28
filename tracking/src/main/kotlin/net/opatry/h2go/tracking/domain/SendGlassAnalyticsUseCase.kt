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

import kotlinx.datetime.toLocalDateTime
import net.opatry.h2go.diagnostics.Analytics
import net.opatry.h2go.diagnostics.AnalyticsEvent.FirstGlass
import net.opatry.h2go.diagnostics.AnalyticsEvent.GlassLogged
import net.opatry.h2go.diagnostics.AnalyticsMarkKeys
import net.opatry.h2go.diagnostics.AnalyticsMarks
import kotlin.time.Clock
import kotlin.time.Instant

/**
 * Reports a glass logged today, from the app, the widget or a reminder: `glass_logged` once a day for each source,
 * and `first_glass` for the first glass ever when onboarding was completed on this device.
 */
class SendGlassAnalyticsUseCase(
    private val sendOncePerDay: SendOncePerDayUseCase,
    private val marks: AnalyticsMarks,
    private val analytics: Analytics,
    private val clock: Clock,
    private val timeZoneProvider: TimeZoneProvider,
) {
    suspend operator fun invoke(source: GlassLogged.Source) {
        sendOncePerDay(GlassLogged(source))
        sendFirstGlass()
    }

    private suspend fun sendFirstGlass() {
        if (marks.read(AnalyticsMarkKeys.FIRST_GLASS) != null) return
        marks.write(AnalyticsMarkKeys.FIRST_GLASS, clock.now().toString())
        // Restored from an account, or upgraded from a version without analytics: no onboarding to compare with
        val completedAt = marks.read(AnalyticsMarkKeys.ONBOARDING_COMPLETED)?.let(Instant::parse) ?: return
        val zone = timeZoneProvider.current()
        val isSameDay = completedAt.toLocalDateTime(zone).date == clock.currentDate(timeZoneProvider)
        analytics.send(FirstGlass(delay = if (isSameDay) FirstGlass.Delay.SameDay else FirstGlass.Delay.Later))
    }
}
