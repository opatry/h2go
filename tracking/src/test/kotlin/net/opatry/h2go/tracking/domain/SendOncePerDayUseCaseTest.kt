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
import net.opatry.h2go.diagnostics.AnalyticsEvent
import net.opatry.h2go.tracking.fake.FakeAnalyticsMarks
import net.opatry.h2go.tracking.fake.FakeClock
import net.opatry.test.util.RecordingAnalytics
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import kotlin.time.Instant

class SendOncePerDayUseCaseTest {
    private val marks = FakeAnalyticsMarks()
    private val analytics = RecordingAnalytics()
    private val clock = FakeClock(Instant.parse("2026-12-21T10:00:00Z"))
    private val useCase = SendOncePerDayUseCase(marks, analytics, clock) { TimeZone.UTC }

    @Test
    fun `given an event not sent today, when sending it, then should send it and return true`() = runTest {
        // Given
        val event = AnalyticsEvent.ReminderShown

        // When
        val isSent = useCase(event)

        // Then
        assertThat(isSent).isTrue()
        assertThat(analytics.events).containsExactly(event)
    }

    @Test
    fun `given an event already sent today, when sending it again, then should not send it`() = runTest {
        // Given
        useCase(AnalyticsEvent.ReminderShown)

        // When
        val isSent = useCase(AnalyticsEvent.ReminderShown)

        // Then
        assertThat(isSent).isFalse()
        assertThat(analytics.events).hasSize(1)
    }

    @Test
    fun `given an event sent yesterday, when sending it today, then should send it again`() = runTest {
        // Given
        useCase(AnalyticsEvent.ReminderShown)
        clock.now = Instant.parse("2026-12-22T10:00:00Z")

        // When
        val isSent = useCase(AnalyticsEvent.ReminderShown)

        // Then
        assertThat(isSent).isTrue()
        assertThat(analytics.events).hasSize(2)
    }

    @Test
    fun `given the same event with other attributes, when sending it today, then should send it too`() = runTest {
        // Given
        useCase(AnalyticsEvent.GlassLogged(AnalyticsEvent.GlassLogged.Source.App))

        // When
        val isSent = useCase(AnalyticsEvent.GlassLogged(AnalyticsEvent.GlassLogged.Source.Widget))

        // Then
        assertThat(isSent).isTrue()
        assertThat(analytics.events).hasSize(2)
    }
}
