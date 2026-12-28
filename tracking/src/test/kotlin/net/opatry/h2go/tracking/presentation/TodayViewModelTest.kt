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

package net.opatry.h2go.tracking.presentation

import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.currentTime
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import net.opatry.h2go.diagnostics.AnalyticsEvent
import net.opatry.h2go.preference.domain.VolumeUnit
import net.opatry.h2go.tracking.domain.AddGlassUseCase
import net.opatry.h2go.tracking.domain.Glass
import net.opatry.h2go.tracking.domain.ObserveCurrentDateUseCase
import net.opatry.h2go.tracking.domain.ObserveDayUseCase
import net.opatry.h2go.tracking.domain.ObserveDrinkingAdviceUseCase
import net.opatry.h2go.tracking.domain.RemoveGlassUseCase
import net.opatry.h2go.tracking.domain.SendDaySummaryUseCase
import net.opatry.h2go.tracking.domain.SendGlassAnalyticsUseCase
import net.opatry.h2go.tracking.domain.SendOncePerDayUseCase
import net.opatry.h2go.tracking.domain.SuggestWidgetUseCase
import net.opatry.h2go.tracking.fake.FakeDailyRecordRepository
import net.opatry.h2go.tracking.fake.FakeHomeScreenWidget
import net.opatry.h2go.tracking.fake.FakeUserPreferencesRepository
import net.opatry.h2go.tracking.fake.aUserPreferences
import net.opatry.test.util.InMemoryAnalyticsMarks
import net.opatry.test.util.MainDispatcherExtension
import net.opatry.test.util.RecordingAnalytics
import net.opatry.test.util.RecordingAppLogger
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.ExtendWith
import kotlin.time.Clock
import kotlin.time.Duration
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant

/** Following the date never ends, so tests use `runCurrent()` and stop it when done: the scheduler is never idle. */
@OptIn(ExperimentalCoroutinesApi::class)
@ExtendWith(MainDispatcherExtension::class)
class TodayViewModelTest {
    private val preferences = FakeUserPreferencesRepository()
    private val records = FakeDailyRecordRepository()
    private val logger = RecordingAppLogger()
    private val analytics = RecordingAnalytics()
    private val marks = InMemoryAnalyticsMarks()
    private var timeAsleep = Duration.ZERO
    private val widget = FakeHomeScreenWidget()
    private val viewModels = mutableListOf<TodayViewModel>()

    private fun runViewModelTest(testBody: suspend TestScope.() -> Unit) = runTest {
        try {
            testBody()
        } finally {
            viewModels.forEach { it.viewModelScope.cancel() }
        }
    }

    private fun TestScope.createViewModel(
        startTime: String = "2026-12-21T10:00:00Z",
        preferences: FakeUserPreferencesRepository = this@TodayViewModelTest.preferences,
        logger: RecordingAppLogger = this@TodayViewModelTest.logger,
    ): TodayViewModel {
        val origin = currentTime
        val clock = object : Clock {
            override fun now() = Instant.parse(startTime) + (currentTime - origin).milliseconds + timeAsleep
        }
        return TodayViewModel(
            observeCurrentDateUseCase = ObserveCurrentDateUseCase(clock) { TimeZone.UTC },
            observeDayUseCase = ObserveDayUseCase(records, preferences),
            observeDrinkingAdviceUseCase = ObserveDrinkingAdviceUseCase(
                clock,
                { TimeZone.UTC },
                ObserveDayUseCase(records, preferences),
                preferences
            ),
            addGlassUseCase = AddGlassUseCase(records, preferences, clock),
            removeGlassUseCase = RemoveGlassUseCase(records, clock),
            suggestWidgetUseCase = SuggestWidgetUseCase(widget, records, preferences),
            homeScreenWidget = widget,
            analytics = analytics,
            sendOncePerDay = SendOncePerDayUseCase(marks, analytics, clock) { TimeZone.UTC },
            sendGlassAnalytics = SendGlassAnalyticsUseCase(
                sendOncePerDay = SendOncePerDayUseCase(marks, analytics, clock) { TimeZone.UTC },
                marks = marks,
                analytics = analytics,
                clock = clock,
                timeZoneProvider = { TimeZone.UTC },
            ),
            sendDaySummary = SendDaySummaryUseCase(records, marks, analytics, clock) { TimeZone.UTC },
            logger = logger,
        ).also(viewModels::add)
    }

    @Test
    fun `given today loaded, when adding glasses, then should send glass_logged once`() = runViewModelTest {
        // Given
        val viewModel = createViewModel()
        viewModel.loadToday()
        runCurrent()

        // When
        viewModel.addGlass()
        viewModel.addGlass()
        runCurrent()

        // Then
        assertThat(analytics.events).containsExactly(
            AnalyticsEvent.GlassLogged(AnalyticsEvent.GlassLogged.Source.App),
        )
    }

    @Test
    fun `given today loaded, when pinning the widget, then should send widget_pin_requested`() = runViewModelTest {
        // Given
        val viewModel = createViewModel()

        // When
        viewModel.addWidget()
        runCurrent()

        // Then
        assertThat(analytics.events).containsExactly(
            AnalyticsEvent.WidgetPinRequested(AnalyticsEvent.WidgetPinRequested.From.Suggestion),
        )
    }

    @Test
    fun `given a past day loaded, when adding a glass, then should send past_day_edited instead of glass_logged`() =
        runViewModelTest {
            // Given
            val viewModel = createViewModel()
            viewModel.loadDay(LocalDate(2026, 12, 20))
            runCurrent()

            // When
            viewModel.addGlass()
            runCurrent()

            // Then
            assertThat(analytics.events).containsExactly(AnalyticsEvent.PastDayEdited)
        }

    @Test
    fun `given a past day loaded, when editing it twice, then should send past_day_edited once`() = runViewModelTest {
        // Given
        val viewModel = createViewModel()
        viewModel.loadDay(LocalDate(2026, 12, 20))
        runCurrent()

        // When
        viewModel.addGlass()
        viewModel.addGlass()
        runCurrent()

        // Then
        assertThat(analytics.events).containsExactly(AnalyticsEvent.PastDayEdited)
    }

    @Test
    fun `given a glass added today, when removing it, then should send glass_removed from the app once`() =
        runViewModelTest {
            // Given
            val viewModel = createViewModel()
            viewModel.loadToday()
            runCurrent()
            viewModel.addGlass()
            runCurrent()
            val glassId = viewModel.ready.glasses.single().id

            // When
            viewModel.removeGlass(glassId)
            runCurrent()

            // Then
            assertThat(analytics.events).contains(
                AnalyticsEvent.GlassRemoved(AnalyticsEvent.GlassRemoved.Source.App),
            )
        }

    private val TodayViewModel.ready get() = uiState.value as TodayUiState.Ready

    @Test
    fun `given a total above the rising limit, when loading today, then the advice shows`() = runViewModelTest {
        // Given
        preferences.updateUserPreferences(aUserPreferences())
        repeat(6) { index ->
            records.addGlass(
                LocalDate(2026, 12, 21),
                target = 2000,
                unit = VolumeUnit.Milliliter,
                glass = Glass("glass-$index", 250, VolumeUnit.Milliliter, Instant.parse("2026-12-21T09:00:00Z")),
            )
        }
        val viewModel = createViewModel()

        // When
        viewModel.loadToday()
        runCurrent()

        // Then
        assertThat(viewModel.ready.motivation).isEqualTo(TodayMotivation.AdviceRising)
    }

    @Test
    fun `given a past day, when loading it, then no encouragement should show`() = runViewModelTest {
        // Given
        preferences.updateUserPreferences(aUserPreferences(64, 8, VolumeUnit.Oz))
        val viewModel = createViewModel()

        // When
        viewModel.loadDay(LocalDate(2026, 12, 20))
        runCurrent()

        // Then
        assertThat(viewModel.ready.motivation).isNull()
    }

    @Test
    fun `given onboarding choices in ounces, when loading today, then should show them`() = runViewModelTest {
        // Given
        preferences.updateUserPreferences(aUserPreferences(64, 8, VolumeUnit.Oz))
        val viewModel = createViewModel()

        // When
        viewModel.loadToday()
        runCurrent()

        // Then
        assertThat(viewModel.uiState.value).isEqualTo(
            TodayUiState.Ready(
                date = LocalDate(2026, 12, 21),
                isOunce = true,
                consumedVolume = 0,
                target = 64,
                glasses = emptyList(),
                emptyGlassCount = 8,
                glassVolume = 8,
                motivation = TodayMotivation.BehindSecond,
            )
        )
    }

    @Test
    fun `given today loaded, when adding a glass, then should update the glasses and the total`() = runViewModelTest {
        // Given
        val viewModel = createViewModel()
        viewModel.loadToday()
        runCurrent()

        // When
        viewModel.addGlass()
        runCurrent()

        // Then
        assertThat(viewModel.ready.isOunce).isFalse()
        assertThat(viewModel.ready.consumedVolume).isEqualTo(250)
        assertThat(viewModel.ready.glasses.map { it.volume }).containsExactly(250)
        assertThat(viewModel.ready.emptyGlassCount).isEqualTo(7)
    }

    @Test
    fun `given today loaded, when adding a glass, then should log glass_added`() = runViewModelTest {
        // Given
        val viewModel = createViewModel()
        viewModel.loadToday()
        runCurrent()

        // When
        viewModel.addGlass()
        runCurrent()

        // Then
        assertThat(logger.events).containsExactly(RecordingAppLogger.Event("glass_added", emptyMap()))
    }

    @Test
    fun `given a glass, when removing it, then should log glass_removed`() = runViewModelTest {
        // Given
        val viewModel = createViewModel()
        viewModel.loadToday()
        runCurrent()
        viewModel.addGlass()
        runCurrent()
        logger.events.clear()

        // When
        viewModel.removeGlass(viewModel.ready.glasses.single().id)
        runCurrent()

        // Then
        assertThat(logger.events).containsExactly(RecordingAppLogger.Event("glass_removed", emptyMap()))
    }

    @Test
    fun `given glasses added past the target, then the water level should rise and stop at full`() = runViewModelTest {
        // Given
        val viewModel = createViewModel()
        viewModel.loadToday()
        runCurrent()
        val levels = mutableListOf(viewModel.ready.waterLevel)

        // When
        repeat(9) {
            viewModel.addGlass()
            runCurrent()
            levels += viewModel.ready.waterLevel
        }

        // Then
        assertThat(levels).containsExactly(0f, 0.125f, 0.25f, 0.375f, 0.5f, 0.625f, 0.75f, 0.875f, 1f, 1f)
    }

    @Test
    fun `given a glass, when removing it, then should remove it and update the total`() = runViewModelTest {
        // Given
        val viewModel = createViewModel()
        viewModel.loadToday()
        runCurrent()
        viewModel.addGlass()
        runCurrent()
        val glass = viewModel.ready.glasses.single()

        // When
        viewModel.removeGlass(glass.id)
        runCurrent()

        // Then
        assertThat(viewModel.ready.glasses).isEmpty()
        assertThat(viewModel.ready.consumedVolume).isZero()
    }

    @Test
    fun `given the screen open, when midnight passes, then should start an empty day`() = runViewModelTest {
        // Given
        val viewModel = createViewModel(startTime = "2026-12-21T23:55:00Z")
        viewModel.loadToday()
        runCurrent()
        viewModel.addGlass()
        runCurrent()

        // When
        advanceTimeBy(6.minutes)
        viewModel.addGlass()
        viewModel.addGlass()
        runCurrent()

        // Then
        assertThat(viewModel.ready.date).isEqualTo(LocalDate(2026, 12, 22))
        assertThat(viewModel.ready.glasses).hasSize(2)
    }

    @Test
    fun `given the device slept past midnight, when resuming, then should show the new day`() = runViewModelTest {
        // Given
        val viewModel = createViewModel()
        viewModel.loadToday()
        runCurrent()

        // When
        timeAsleep = 1.days
        viewModel.loadToday()
        runCurrent()

        // Then
        assertThat(viewModel.ready.date).isEqualTo(LocalDate(2026, 12, 22))
    }

    @Test
    fun `given today not loaded, when adding or removing a glass, then should stay idle`() = runViewModelTest {
        // Given
        val viewModel = createViewModel()

        // When
        viewModel.addGlass()
        viewModel.removeGlass("a")
        runCurrent()

        // Then
        assertThat(viewModel.uiState.value).isEqualTo(TodayUiState.Idle)
    }

    @Test
    fun `given no preferences yet, when loading today, then should stay idle`() = runViewModelTest {
        // Given
        val viewModel = createViewModel(preferences = FakeUserPreferencesRepository(initialPreferences = null))

        // When
        viewModel.loadToday()
        runCurrent()

        // Then
        assertThat(viewModel.uiState.value).isEqualTo(TodayUiState.Idle)
    }

    @Test
    fun `given a past day, when loading it, then should show the arrows and allow the next day`() = runViewModelTest {
        // Given
        val viewModel = createViewModel()

        // When
        viewModel.loadDay(LocalDate(2026, 12, 14))
        runCurrent()

        // Then
        assertThat(viewModel.ready.date).isEqualTo(LocalDate(2026, 12, 14))
        assertThat(viewModel.ready.showsNavigation).isTrue()
        assertThat(viewModel.ready.canGoNext).isTrue()
    }

    @Test
    fun `given today shown as a past day, when going next, then should not go to the future`() = runViewModelTest {
        // Given
        val viewModel = createViewModel()
        viewModel.loadDay(LocalDate(2026, 12, 21))
        runCurrent()

        // When
        viewModel.showNextDay()
        runCurrent()

        // Then
        assertThat(viewModel.ready.date).isEqualTo(LocalDate(2026, 12, 21))
        assertThat(viewModel.ready.canGoNext).isFalse()
    }

    @Test
    fun `given a future day requested, when loading it, then should show today instead`() = runViewModelTest {
        // Given
        val viewModel = createViewModel()

        // When
        viewModel.loadDay(LocalDate(2026, 12, 22))
        runCurrent()

        // Then
        assertThat(viewModel.ready.date).isEqualTo(LocalDate(2026, 12, 21))
        assertThat(viewModel.ready.canGoNext).isFalse()
    }

    @Test
    fun `given a past day, when going to the previous day, then should show the day before`() = runViewModelTest {
        // Given
        val viewModel = createViewModel()
        viewModel.loadDay(LocalDate(2026, 12, 14))
        runCurrent()

        // When
        viewModel.showPreviousDay()
        runCurrent()

        // Then
        assertThat(viewModel.ready.date).isEqualTo(LocalDate(2026, 12, 13))
    }

    @Test
    fun `given a past day, when adding a glass, then should change only that day`() = runViewModelTest {
        // Given
        val viewModel = createViewModel()
        viewModel.loadDay(LocalDate(2026, 12, 14))
        runCurrent()

        // When
        viewModel.addGlass()
        runCurrent()

        // Then
        assertThat(viewModel.ready.consumedVolume).isEqualTo(250)
        assertThat(records.observeRecord(LocalDate(2026, 12, 21)).first()).isNull()
    }

    @Test
    fun `given a day more than a week back, when editing it, then should send the edited event`() = runViewModelTest {
        // Given
        val viewModel = createViewModel()
        viewModel.loadDay(LocalDate(2026, 12, 13))
        runCurrent()
        val events = mutableListOf<TodayEvent>()
        backgroundScope.launch { viewModel.events.collect(events::add) }

        // When
        viewModel.addGlass()
        runCurrent()

        // Then
        assertThat(events).containsExactly(TodayEvent.EditedFarInPast)
    }

    @Test
    fun `given a day exactly a week back, when editing it, then should send no event`() = runViewModelTest {
        // Given
        val viewModel = createViewModel()
        viewModel.loadDay(LocalDate(2026, 12, 14))
        runCurrent()
        val events = mutableListOf<TodayEvent>()
        backgroundScope.launch { viewModel.events.collect(events::add) }

        // When
        viewModel.addGlass()
        runCurrent()

        // Then
        assertThat(events).isEmpty()
    }

    @Test
    fun `given today shown, when going to the previous or next day, then should stay on today`() = runViewModelTest {
        // Given
        val viewModel = createViewModel()
        viewModel.loadToday()
        runCurrent()

        // When
        viewModel.showPreviousDay()
        viewModel.showNextDay()
        runCurrent()

        // Then
        assertThat(viewModel.ready.date).isEqualTo(LocalDate(2026, 12, 21))
        assertThat(viewModel.ready.showsNavigation).isFalse()
    }

    @Test
    fun `given nothing loaded yet, when acting on glasses or days, then should do nothing`() = runViewModelTest {
        // Given
        val viewModel = createViewModel()

        // When
        viewModel.addGlass()
        viewModel.removeGlass("any")
        viewModel.showPreviousDay()
        viewModel.showNextDay()
        runCurrent()

        // Then
        assertThat(viewModel.uiState.value).isEqualTo(TodayUiState.Idle)
    }

    @Test
    fun `given a glass a week back or more, when removing it, then should send the edited event`() = runViewModelTest {
        // Given
        val viewModel = createViewModel()
        viewModel.loadDay(LocalDate(2026, 12, 13))
        runCurrent()
        viewModel.addGlass()
        runCurrent()
        val events = mutableListOf<TodayEvent>()
        backgroundScope.launch { viewModel.events.collect(events::add) }

        // When
        viewModel.removeGlass(viewModel.ready.glasses.single().id)
        runCurrent()

        // Then
        assertThat(events).containsExactly(TodayEvent.EditedFarInPast)
        assertThat(viewModel.ready.consumedVolume).isEqualTo(0)
    }

    private suspend fun logOnTwoPastDays() = listOf(19, 20).forEach { day ->
        records.addGlass(
            LocalDate(2026, 12, day),
            target = 2000,
            unit = VolumeUnit.Milliliter,
            glass = Glass("past-$day", 250, VolumeUnit.Milliliter, Instant.parse("2026-12-20T10:00:00Z")),
        )
    }

    private fun TestScope.addGlassAndWait(viewModel: TodayViewModel) {
        viewModel.addGlass()
        advanceTimeBy(2.seconds)
        runCurrent()
    }

    @Test
    fun `given glasses on two past days, when adding one today, then should offer the widget after a moment`() =
        runViewModelTest {
            // Given
            logOnTwoPastDays()
            val viewModel = createViewModel()
            viewModel.loadToday()
            runCurrent()

            // When
            viewModel.addGlass()
            runCurrent()
            val beforeDelay = viewModel.ready.isWidgetSuggested
            advanceTimeBy(2.seconds)
            runCurrent()

            // Then
            assertThat(beforeDelay).isFalse()
            assertThat(viewModel.ready.isWidgetSuggested).isTrue()
            assertThat(logger.events.map { it.name }).contains("widget_suggested")
        }

    @Test
    fun `given two glasses added in a row, when waiting, then should offer the widget`() = runViewModelTest {
        // Given
        logOnTwoPastDays()
        val viewModel = createViewModel()
        viewModel.loadToday()
        runCurrent()

        // When
        viewModel.addGlass()
        runCurrent()
        addGlassAndWait(viewModel)

        // Then
        assertThat(viewModel.ready.isWidgetSuggested).isTrue()
    }

    @Test
    fun `given the widget offered, when dismissing it, then should close the offer`() = runViewModelTest {
        // Given
        logOnTwoPastDays()
        val viewModel = createViewModel()
        viewModel.loadToday()
        runCurrent()
        addGlassAndWait(viewModel)

        // When
        viewModel.dismissWidgetSuggestion()
        runCurrent()

        // Then
        assertThat(viewModel.ready.isWidgetSuggested).isFalse()
        assertThat(widget.pinRequests).isZero()
    }

    @Test
    fun `given the widget offered, when accepting it, then should ask the launcher to pin it`() = runViewModelTest {
        // Given
        logOnTwoPastDays()
        val viewModel = createViewModel()
        viewModel.loadToday()
        runCurrent()
        addGlassAndWait(viewModel)

        // When
        viewModel.addWidget()
        runCurrent()

        // Then
        assertThat(viewModel.ready.isWidgetSuggested).isFalse()
        assertThat(widget.pinRequests).isEqualTo(1)
    }

    @Test
    fun `given a past day shown, when adding a glass to it, then should not offer the widget`() = runViewModelTest {
        // Given
        logOnTwoPastDays()
        val viewModel = createViewModel()
        viewModel.loadDay(LocalDate(2026, 12, 18))
        runCurrent()

        // When
        addGlassAndWait(viewModel)

        // Then
        assertThat(viewModel.ready.isWidgetSuggested).isFalse()
    }
}
