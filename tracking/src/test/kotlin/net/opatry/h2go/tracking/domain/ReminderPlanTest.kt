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
import net.opatry.h2go.preference.domain.ReminderWindow
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import kotlin.time.Duration.Companion.hours
import kotlin.time.Instant

class ReminderPlanTest {
    private val utc = TimeZone.UTC
    private val window = ReminderWindow(startHour = 8, endHour = 22)

    private fun state(
        lastGlassAt: Instant? = null,
        lastReminderAt: Instant? = null,
        goalReached: Boolean = false,
        window: ReminderWindow = this.window,
    ) = ReminderState(
        lastGlassAt = lastGlassAt,
        lastReminderAt = lastReminderAt,
        goalReached = goalReached,
        frequency = 2.hours,
        window = window,
    )

    @Test
    fun `given no glass and window not started, when planning, then first reminder is one frequency after start`() {
        // Given
        val now = Instant.parse("2026-12-21T06:00:00Z")

        // When
        val plan = nextReminderPlan(now, utc, state())

        // Then
        assertThat(plan).isEqualTo(ReminderPlan(at = Instant.parse("2026-12-21T10:00:00Z"), remind = true))
    }

    @Test
    fun `given a glass logged recently, when planning, then the next reminder is postponed from it`() {
        // Given
        val now = Instant.parse("2026-12-21T09:40:00Z")

        // When
        val plan = nextReminderPlan(now, utc, state(lastGlassAt = Instant.parse("2026-12-21T09:30:00Z")))

        // Then
        assertThat(plan).isEqualTo(ReminderPlan(at = Instant.parse("2026-12-21T11:30:00Z"), remind = true))
    }

    @Test
    fun `given a reminder overdue inside the window, when planning, then it is due now`() {
        // Given
        val now = Instant.parse("2026-12-21T11:00:00Z")

        // When
        val plan = nextReminderPlan(now, utc, state())

        // Then
        assertThat(plan).isEqualTo(ReminderPlan(at = now, remind = true))
    }

    @Test
    fun `given a glass logged before the window, when planning, then the time counts from the window start`() {
        // Given
        val now = Instant.parse("2026-12-21T06:30:00Z")

        // When
        val plan = nextReminderPlan(now, utc, state(lastGlassAt = Instant.parse("2026-12-21T06:00:00Z")))

        // Then
        assertThat(plan).isEqualTo(ReminderPlan(at = Instant.parse("2026-12-21T10:00:00Z"), remind = true))
    }

    @Test
    fun `given the goal reached today, when planning, then no reminder is due until tomorrow's window`() {
        // Given
        val now = Instant.parse("2026-12-21T12:00:00Z")

        // When
        val plan = nextReminderPlan(now, utc, state(lastGlassAt = now, goalReached = true))

        // Then
        assertThat(plan).isEqualTo(ReminderPlan(at = Instant.parse("2026-12-22T08:00:00Z"), remind = false))
    }

    @Test
    fun `given the window already over, when planning, then tomorrow's window is the next check`() {
        // Given
        val now = Instant.parse("2026-12-21T22:30:00Z")

        // When
        val plan = nextReminderPlan(now, utc, state())

        // Then
        assertThat(plan).isEqualTo(ReminderPlan(at = Instant.parse("2026-12-22T08:00:00Z"), remind = false))
    }

    @Test
    fun `given the next reminder would fall after the window, when planning, then it waits for tomorrow`() {
        // Given
        val now = Instant.parse("2026-12-21T21:30:00Z")

        // When
        val plan = nextReminderPlan(now, utc, state(lastGlassAt = Instant.parse("2026-12-21T21:00:00Z")))

        // Then
        assertThat(plan).isEqualTo(ReminderPlan(at = Instant.parse("2026-12-22T08:00:00Z"), remind = false))
    }

    @Test
    fun `given a window ending at midnight, when planning late in the day, then it still reminds before midnight`() {
        // Given
        val now = Instant.parse("2026-12-21T22:00:00Z")
        val midnightWindow = ReminderWindow(startHour = 8, endHour = 24)

        // When
        val plan = nextReminderPlan(
            now,
            utc,
            state(lastGlassAt = Instant.parse("2026-12-21T21:00:00Z"), window = midnightWindow)
        )

        // Then
        assertThat(plan).isEqualTo(ReminderPlan(at = Instant.parse("2026-12-21T23:00:00Z"), remind = true))
    }

    @Test
    fun `given a reminder shown and no glass since, when planning, then the next one is a frequency after it`() {
        // Given
        val now = Instant.parse("2026-12-21T09:40:00Z")

        // When
        val plan = nextReminderPlan(now, utc, state(lastReminderAt = Instant.parse("2026-12-21T09:29:00Z")))

        // Then
        assertThat(plan).isEqualTo(ReminderPlan(at = Instant.parse("2026-12-21T11:29:00Z"), remind = true))
    }

    @Test
    fun `given reminders turned on late in the window, when planning, then the first one is a frequency after`() {
        // Given
        val enabledAt = Instant.parse("2026-12-21T14:00:00Z")

        // When
        val plan = nextReminderPlan(enabledAt, utc, state(lastReminderAt = enabledAt))

        // Then
        assertThat(plan).isEqualTo(ReminderPlan(at = Instant.parse("2026-12-21T16:00:00Z"), remind = true))
    }

    @Test
    fun `given a reminder from before the window, when planning, then it does not make the next one come earlier`() {
        // Given
        val now = Instant.parse("2026-12-21T06:00:00Z")

        // When
        val plan = nextReminderPlan(now, utc, state(lastReminderAt = Instant.parse("2026-12-20T21:00:00Z")))

        // Then
        assertThat(plan).isEqualTo(ReminderPlan(at = Instant.parse("2026-12-21T10:00:00Z"), remind = true))
    }
}
