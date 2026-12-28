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

import kotlinx.coroutines.test.runTest
import kotlinx.datetime.TimeZone
import net.opatry.h2go.diagnostics.AnalyticsEvent.FirstGlass
import net.opatry.h2go.diagnostics.AnalyticsEvent.GlassLogged
import net.opatry.h2go.diagnostics.AnalyticsMarkKeys
import net.opatry.h2go.tracking.fake.FakeClock
import net.opatry.test.util.InMemoryAnalyticsMarks
import net.opatry.test.util.RecordingAnalytics
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import kotlin.time.Instant

class SendGlassAnalyticsUseCaseTest {
    private val marks = InMemoryAnalyticsMarks()
    private val analytics = RecordingAnalytics()
    private val clock = FakeClock(Instant.parse("2026-12-21T10:00:00Z"))
    private val timeZoneProvider = TimeZoneProvider { TimeZone.UTC }
    private val useCase = SendGlassAnalyticsUseCase(
        sendOncePerDay = SendOncePerDayUseCase(marks, analytics, clock, timeZoneProvider),
        marks = marks,
        analytics = analytics,
        clock = clock,
        timeZoneProvider = timeZoneProvider,
    )

    @Test
    fun `given onboarding earlier today, when the first glass is logged, then should send first_glass same_day`() =
        runTest {
            // Given
            marks.write(AnalyticsMarkKeys.ONBOARDING_COMPLETED, "2026-12-21T08:00:00Z")

            // When
            useCase(GlassLogged.Source.App)

            // Then
            assertThat(analytics.events).containsExactly(
                GlassLogged(GlassLogged.Source.App),
                FirstGlass(FirstGlass.Delay.SameDay),
            )
        }

    @Test
    fun `given onboarding yesterday, when the first glass is logged today, then should send first_glass later`() =
        runTest {
            // Given
            marks.write(AnalyticsMarkKeys.ONBOARDING_COMPLETED, "2026-12-20T23:00:00Z")

            // When
            useCase(GlassLogged.Source.Widget)

            // Then
            assertThat(analytics.events).contains(FirstGlass(FirstGlass.Delay.Later))
        }

    @Test
    fun `given no onboarding recorded, when the first glass is logged, then should send glass_logged only`() = runTest {
        // Given

        // When
        useCase(GlassLogged.Source.App)

        // Then
        assertThat(analytics.events).containsExactly(GlassLogged(GlassLogged.Source.App))
    }

    @Test
    fun `given a first glass already logged, when another glass is logged, then should not send first_glass again`() =
        runTest {
            // Given
            marks.write(AnalyticsMarkKeys.ONBOARDING_COMPLETED, "2026-12-21T08:00:00Z")
            useCase(GlassLogged.Source.App)
            clock.now = Instant.parse("2026-12-21T12:00:00Z")

            // When
            useCase(GlassLogged.Source.Reminder)

            // Then
            assertThat(analytics.events.filterIsInstance<FirstGlass>()).hasSize(1)
            assertThat(analytics.events.last()).isEqualTo(GlassLogged(GlassLogged.Source.Reminder))
        }

    @Test
    fun `given a glass logged twice from the app, when logging them, then should send glass_logged once`() = runTest {
        // Given

        // When
        useCase(GlassLogged.Source.App)
        useCase(GlassLogged.Source.App)

        // Then
        assertThat(analytics.events.filterIsInstance<GlassLogged>()).hasSize(1)
    }
}
