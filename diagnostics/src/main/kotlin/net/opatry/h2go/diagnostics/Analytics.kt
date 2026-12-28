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

/**
 * Usage statistics sent to Google Analytics. Unlike [AppLogger], nothing is sent here except the events of
 * [AnalyticsEvent], so the set of events is closed and reviewed with the privacy policy.
 */
interface Analytics {
    fun send(event: AnalyticsEvent)

    /** Sets [property] for the user from now on: it stays until it is set again. */
    fun setUserProperty(property: UserProperty, enabled: Boolean)
}

/** The user properties the app sets, each one a yes or no. */
enum class UserProperty(val value: String) {
    RemindersOn("reminders_on"),
    WidgetPlaced("widget_placed"),
    SyncOn("sync_on"),
}

/**
 * The only events the app sends. Each one lists its attributes: values are fixed identifiers, never volumes,
 * dates or free text. Event names are at most 40 characters, lowercase letters, digits and underscores.
 */
sealed interface AnalyticsEvent {
    val name: String
    val attributes: Map<String, String>

    /** Once for each day with a glass logged, after that day is over. */
    data class DaySummary(val goal: Goal, val activeDays: ActiveDays) : AnalyticsEvent {
        override val name = "day_summary"
        override val attributes = mapOf("goal" to goal.value, "active_days" to activeDays.value)

        enum class Goal(val value: String) { Under50("under_50"), From50To99("50_to_99"), Reached("reached") }
        enum class ActiveDays(val value: String) { OneOrTwo("1_2"), ThreeToFive("3_5"), SixOrSeven("6_7") }
    }

    /** First glass of the day from each source. */
    data class GlassLogged(val source: Source) : AnalyticsEvent {
        override val name = "glass_logged"
        override val attributes = mapOf("source" to source.value)

        enum class Source(val value: String) { App("app"), Widget("widget"), Reminder("reminder") }
    }

    /** First reminder of the day. */
    data object ReminderShown : AnalyticsEvent {
        override val name = "reminder_shown"
        override val attributes = emptyMap<String, String>()
    }

    /** The screen now in front of the user. */
    data class ScreenView(val screen: String) : AnalyticsEvent {
        override val name = "screen_view"
        override val attributes = mapOf("screen_name" to screen)
    }

    /** Preferences saved at the end of onboarding. Not sent when data is restored from an account. */
    data class OnboardingCompleted(
        val isTargetChanged: Boolean,
        val isGlassChanged: Boolean,
        val isUnitChanged: Boolean,
        val areRemindersOn: Boolean,
    ) : AnalyticsEvent {
        override val name = "onboarding_completed"
        override val attributes = mapOf(
            "target_changed" to isTargetChanged.toString(),
            "glass_changed" to isGlassChanged.toString(),
            "unit_changed" to isUnitChanged.toString(),
            "reminders_on" to areRemindersOn.toString(),
        )
    }

    /** First glass ever, compared with the end of onboarding. */
    data class FirstGlass(val delay: Delay) : AnalyticsEvent {
        override val name = "first_glass"
        override val attributes = mapOf("delay" to delay.value)

        enum class Delay(val value: String) { SameDay("same_day"), Later("later") }
    }

    /** First removal of the day. */
    data class GlassRemoved(val source: Source) : AnalyticsEvent {
        override val name = "glass_removed"
        override val attributes = mapOf("source" to source.value)

        enum class Source(val value: String) { App("app"), Widget("widget") }
    }

    /** A setting is changed. Its value is not sent. */
    data class SettingChanged(val setting: Setting) : AnalyticsEvent {
        override val name = "setting_changed"
        override val attributes = mapOf("setting" to setting.value)

        enum class Setting(val value: String) {
            Target("target"),
            Glass("glass"),
            Unit("unit"),
            Reminders("reminders"),
            Theme("theme"),
        }
    }

    /** The home screen widget offer is shown. */
    data object WidgetSuggested : AnalyticsEvent {
        override val name = "widget_suggested"
        override val attributes = emptyMap<String, String>()
    }

    /** The user taps the button that asks the launcher to pin the widget. */
    data class WidgetPinRequested(val from: From) : AnalyticsEvent {
        override val name = "widget_pin_requested"
        override val attributes = mapOf("from" to from.value)

        enum class From(val value: String) { Suggestion("suggestion"), Settings("settings") }
    }

    /** A history period chosen by the user. */
    data class HistoryPeriodShown(val period: Period) : AnalyticsEvent {
        override val name = "history_period_shown"
        override val attributes = mapOf("period" to period.value)

        enum class Period(val value: String) { Week("week"), Month("month"), Year("year") }
    }

    /** First edit of a past day, once a day. */
    data object PastDayEdited : AnalyticsEvent {
        override val name = "past_day_edited"
        override val attributes = emptyMap<String, String>()
    }

    /** A sync sign-in ends. */
    data class SyncSignInResult(val result: Result) : AnalyticsEvent {
        override val name = "sync_sign_in_result"
        override val attributes = mapOf("result" to result.value)

        enum class Result(val value: String) {
            SignedIn("signed_in"),
            DifferentAccount("different_account"),
            Cancelled("cancelled"),
            Failed("failed"),
        }
    }

    /** The user meets the rating rules, whether or not Play is asked. Once a day for each outcome. */
    data class RatingDue(val rule: Rule, val trigger: Trigger, val outcome: Outcome) : AnalyticsEvent {
        override val name = "rating_due"
        override val attributes = mapOf(
            "rule" to rule.value,
            "trigger" to trigger.value,
            "outcome" to outcome.value,
        )

        enum class Rule(val value: String) { GoalReached("goal_reached"), DaysOfUse("days_of_use") }
        enum class Trigger(val value: String) { GlassAdded("glass_added"), TodayOpened("today_opened") }
        enum class Outcome(val value: String) {
            Requested("requested"),
            BlockedByAdvice("blocked_by_advice"),
            BlockedByPrompt("blocked_by_prompt"),
            StoreUnavailable("store_unavailable"),
        }
    }

    /** Tap on the rating row in Settings. */
    data object StoreListingOpened : AnalyticsEvent {
        override val name = "store_listing_opened"
        override val attributes = emptyMap<String, String>()
    }
}

/** Event names as Google Analytics accepts them: starts with a letter, then letters, digits or underscores, 40 at most. */
val ANALYTICS_NAME_PATTERN = Regex("[a-z][a-z0-9_]{0,39}")
