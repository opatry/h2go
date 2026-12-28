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

package net.opatry.h2go.diagnostics

import net.opatry.h2go.diagnostics.AnalyticsEvent.DaySummary
import net.opatry.h2go.diagnostics.AnalyticsEvent.FirstGlass
import net.opatry.h2go.diagnostics.AnalyticsEvent.GlassLogged
import net.opatry.h2go.diagnostics.AnalyticsEvent.GlassRemoved
import net.opatry.h2go.diagnostics.AnalyticsEvent.HistoryPeriodShown
import net.opatry.h2go.diagnostics.AnalyticsEvent.OnboardingCompleted
import net.opatry.h2go.diagnostics.AnalyticsEvent.PastDayEdited
import net.opatry.h2go.diagnostics.AnalyticsEvent.RatingDue
import net.opatry.h2go.diagnostics.AnalyticsEvent.ReminderShown
import net.opatry.h2go.diagnostics.AnalyticsEvent.ScreenView
import net.opatry.h2go.diagnostics.AnalyticsEvent.SettingChanged
import net.opatry.h2go.diagnostics.AnalyticsEvent.StoreListingOpened
import net.opatry.h2go.diagnostics.AnalyticsEvent.SyncSignInResult
import net.opatry.h2go.diagnostics.AnalyticsEvent.WidgetPinRequested
import net.opatry.h2go.diagnostics.AnalyticsEvent.WidgetSuggested
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.MethodSource
import java.util.stream.Stream

class AnalyticsEventTest {

    @ParameterizedTest
    @MethodSource("everyEvent")
    fun `given any event, when reading its name, then should follow the Analytics naming rules`(event: AnalyticsEvent) {
        // Given
        val name = event.name

        // When
        val isValid = ANALYTICS_NAME_PATTERN.matches(name)

        // Then
        assertThat(isValid).`as`("name of $event").isTrue()
    }

    @ParameterizedTest
    @MethodSource("everyEvent")
    fun `given any event, when reading its attributes, then should keep names in the naming rules and values non blank`(
        event: AnalyticsEvent,
    ) {
        // Given
        val attributes = event.attributes

        // When
        val allValid = attributes.all { (key, value) -> ANALYTICS_NAME_PATTERN.matches(key) && value.isNotBlank() }

        // Then
        assertThat(allValid).`as`("attributes of $event").isTrue()
    }

    @Test
    fun `given a day summary, when reading its attributes, then should send the goal and active days ranges`() {
        // Given
        val event = DaySummary(goal = DaySummary.Goal.From50To99, activeDays = DaySummary.ActiveDays.ThreeToFive)

        // When
        val attributes = event.attributes

        // Then
        assertThat(attributes).containsExactlyEntriesOf(mapOf("goal" to "50_to_99", "active_days" to "3_5"))
    }

    @Test
    fun `given a glass logged from the widget, when reading its attributes, then should send the source`() {
        // Given
        val event = GlassLogged(GlassLogged.Source.Widget)

        // When
        val attributes = event.attributes

        // Then
        assertThat(attributes).containsExactlyEntriesOf(mapOf("source" to "widget"))
    }

    @Test
    fun `given an onboarding completed, when reading its attributes, then should send each change as a boolean`() {
        // Given
        val event = OnboardingCompleted(
            isTargetChanged = true,
            isGlassChanged = false,
            isUnitChanged = false,
            areRemindersOn = true,
        )

        // When
        val attributes = event.attributes

        // Then
        assertThat(attributes).containsExactlyEntriesOf(
            mapOf(
                "target_changed" to "true",
                "glass_changed" to "false",
                "unit_changed" to "false",
                "reminders_on" to "true",
            ),
        )
    }

    @Test
    fun `given a screen view, when reading its attributes, then should send the screen name`() {
        // Given
        val event = ScreenView("Today")

        // When
        val attributes = event.attributes

        // Then
        assertThat(event.name).isEqualTo("screen_view")
        assertThat(attributes).containsExactlyEntriesOf(mapOf("screen_name" to "Today"))
    }

    @Test
    fun `given a rating due, when reading its attributes, then should send the rule, trigger and outcome`() {
        // Given
        val event = RatingDue(
            rule = RatingDue.Rule.DaysOfUse,
            trigger = RatingDue.Trigger.TodayOpened,
            outcome = RatingDue.Outcome.BlockedByAdvice,
        )

        // When
        val attributes = event.attributes

        // Then
        assertThat(attributes).containsExactlyEntriesOf(
            mapOf("rule" to "days_of_use", "trigger" to "today_opened", "outcome" to "blocked_by_advice"),
        )
    }

    @Test
    fun `given data objects without attributes, when reading them, then should send none`() {
        // Given
        val events = listOf(ReminderShown, WidgetSuggested, PastDayEdited, StoreListingOpened)

        // When
        val attributes = events.map { it.attributes }

        // Then
        assertThat(attributes).allMatch { it.isEmpty() }
    }

    companion object {
        @JvmStatic
        fun everyEvent(): Stream<AnalyticsEvent> = Stream.of(
            DaySummary(DaySummary.Goal.Under50, DaySummary.ActiveDays.OneOrTwo),
            DaySummary(DaySummary.Goal.Reached, DaySummary.ActiveDays.SixOrSeven),
            GlassLogged(GlassLogged.Source.Reminder),
            ReminderShown,
            ScreenView("Onboarding"),
            OnboardingCompleted(
                isTargetChanged = false,
                isGlassChanged = true,
                isUnitChanged = true,
                areRemindersOn = false,
            ),
            FirstGlass(FirstGlass.Delay.SameDay),
            GlassRemoved(GlassRemoved.Source.App),
            SettingChanged(SettingChanged.Setting.Theme),
            WidgetSuggested,
            WidgetPinRequested(WidgetPinRequested.From.Settings),
            HistoryPeriodShown(HistoryPeriodShown.Period.Year),
            PastDayEdited,
            SyncSignInResult(SyncSignInResult.Result.Failed),
            RatingDue(RatingDue.Rule.GoalReached, RatingDue.Trigger.GlassAdded, RatingDue.Outcome.Requested),
            StoreListingOpened,
        )
    }
}
