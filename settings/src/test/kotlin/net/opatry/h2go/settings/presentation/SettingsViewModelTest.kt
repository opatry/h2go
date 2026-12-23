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

package net.opatry.h2go.settings.presentation

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import net.opatry.h2go.designsystem.component.VolumeUnitChoice
import net.opatry.h2go.preference.domain.ObserveUserPreferencesUseCase
import net.opatry.h2go.preference.domain.ReminderWindow
import net.opatry.h2go.preference.domain.ThemeMode
import net.opatry.h2go.preference.domain.VolumeUnit
import net.opatry.h2go.settings.fake.FakeDailyRecordRepository
import net.opatry.h2go.settings.fake.FakeHomeScreenWidget
import net.opatry.h2go.settings.fake.FakeNotificationPermission
import net.opatry.h2go.settings.fake.FakeUserPreferencesRepository
import net.opatry.h2go.settings.fake.aUserPreferences
import net.opatry.h2go.tracking.domain.ApplyPreferencesUseCase
import net.opatry.test.util.MainDispatcherExtension
import net.opatry.test.util.RecordingAppLogger
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.ExtendWith
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.CsvSource
import kotlin.time.Clock
import kotlin.time.Duration.Companion.hours
import kotlin.time.Instant

@OptIn(ExperimentalCoroutinesApi::class)
@ExtendWith(MainDispatcherExtension::class)
class SettingsViewModelTest {

    private fun createViewModel(
        repository: FakeUserPreferencesRepository,
        permission: FakeNotificationPermission = FakeNotificationPermission(),
        dailyRecordRepository: FakeDailyRecordRepository = FakeDailyRecordRepository(),
        logger: RecordingAppLogger = RecordingAppLogger(),
        widget: FakeHomeScreenWidget = FakeHomeScreenWidget(),
    ) = SettingsViewModel(
        observeUserPreferencesUseCase = ObserveUserPreferencesUseCase(repository),
        applyPreferencesUseCase = ApplyPreferencesUseCase(
            userPreferencesRepository = repository,
            dailyRecordRepository = dailyRecordRepository,
            clock = object : Clock {
                override fun now() = Instant.parse("2026-12-21T10:00:00Z")
            },
            timeZoneProvider = { TimeZone.UTC },
        ),
        notificationPermission = permission,
        homeScreenWidget = widget,
        logger = logger,
    )

    private fun SettingsViewModel.readyState() = uiState.value as SettingsUiState.Ready

    @Test
    fun `given stored preferences, when loading settings, then should show them`() = runTest {
        // Given
        val viewModel = createViewModel(FakeUserPreferencesRepository(aUserPreferences(dailyTarget = 2500)))

        // When
        viewModel.loadSettings()
        advanceUntilIdle()

        // Then
        assertThat(viewModel.readyState().preferences.dailyTarget).isEqualTo(2500)
        assertThat(viewModel.readyState().isReminderBlocked).isFalse()
    }

    @Test
    fun `given loaded settings, when changing a setting, then should log preferences_changed`() = runTest {
        // Given
        val logger = RecordingAppLogger()
        val viewModel = createViewModel(FakeUserPreferencesRepository(aUserPreferences()), logger = logger)
        viewModel.loadSettings()
        advanceUntilIdle()

        // When
        viewModel.enableReminders(true)
        advanceUntilIdle()

        // Then
        assertThat(logger.events).containsExactly(RecordingAppLogger.Event("preferences_changed", emptyMap()))
    }

    @Test
    fun `given notifications blocked, when loading, then should flag reminders as blocked`() = runTest {
        // Given
        val repository = FakeUserPreferencesRepository(aUserPreferences(areNotificationsEnabled = true))
        val viewModel = createViewModel(repository, FakeNotificationPermission(allowed = false))

        // When
        viewModel.loadSettings()
        advanceUntilIdle()

        // Then
        assertThat(viewModel.readyState().isReminderBlocked).isTrue()
    }

    @Test
    fun `given reminders blocked, when permission allowed and refreshed, then should unflag reminders`() = runTest {
        // Given
        val permission = FakeNotificationPermission(allowed = false)
        val repository = FakeUserPreferencesRepository(aUserPreferences(areNotificationsEnabled = true))
        val viewModel = createViewModel(repository, permission)
        viewModel.loadSettings()
        advanceUntilIdle()

        // When
        permission.allowed = true
        viewModel.refreshNotificationPermission()

        // Then
        assertThat(viewModel.readyState().isReminderBlocked).isFalse()
    }

    @Test
    fun `given loaded settings, when stepping daily target, then should store the next step`() = runTest {
        // Given
        val repository = FakeUserPreferencesRepository(aUserPreferences(dailyTarget = 2000))
        val viewModel = createViewModel(repository)
        viewModel.loadSettings()
        advanceUntilIdle()

        // When
        viewModel.stepDailyTarget(1)
        advanceUntilIdle()

        // Then
        assertThat(repository.getUserPreferences().first()?.dailyTarget).isEqualTo(2250)
    }

    @Test
    fun `given days already logged, when stepping daily target, then should only change today`() = runTest {
        // Given
        val yesterday = LocalDate(2026, 12, 20)
        val today = LocalDate(2026, 12, 21)
        val dailyRecordRepository = FakeDailyRecordRepository(mutableMapOf(yesterday to 2000, today to 2000))
        val viewModel = createViewModel(
            repository = FakeUserPreferencesRepository(aUserPreferences(dailyTarget = 2000)),
            dailyRecordRepository = dailyRecordRepository,
        )
        viewModel.loadSettings()
        advanceUntilIdle()

        // When
        viewModel.stepDailyTarget(1)
        advanceUntilIdle()

        // Then
        assertThat(dailyRecordRepository.targets).isEqualTo(mapOf(yesterday to 2000, today to 2250))
    }

    @Test
    fun `given loaded settings, when changing volume unit, then should store converted values`() = runTest {
        // Given
        val repository = FakeUserPreferencesRepository(aUserPreferences(dailyTarget = 2000, glassVolume = 250))
        val viewModel = createViewModel(repository)
        viewModel.loadSettings()
        advanceUntilIdle()

        // When
        viewModel.updateVolumeUnit(VolumeUnitChoice.Ounce)
        advanceUntilIdle()

        // Then
        assertThat(repository.current()).isEqualTo(
            aUserPreferences(dailyTarget = 68, glassVolume = 8, volumeUnit = VolumeUnit.Oz)
        )
    }

    @Test
    fun `given loaded settings, when enabling reminders and changing frequency, then should store both`() = runTest {
        // Given
        val repository = FakeUserPreferencesRepository(aUserPreferences())
        val viewModel = createViewModel(repository)
        viewModel.loadSettings()
        advanceUntilIdle()

        // When
        viewModel.enableReminders(true)
        viewModel.updateReminderFrequency(4)
        advanceUntilIdle()

        // Then
        assertThat(repository.current()).isEqualTo(
            aUserPreferences(areNotificationsEnabled = true, notificationsFrequency = 4.hours)
        )
    }

    @Test
    fun `given loaded settings, when changing the reminder window, then should store it`() = runTest {
        // Given
        val repository = FakeUserPreferencesRepository(aUserPreferences(areNotificationsEnabled = true))
        val viewModel = createViewModel(repository)
        viewModel.loadSettings()
        advanceUntilIdle()

        // When
        viewModel.updateReminderWindow(startHour = 9, endHour = 20)
        advanceUntilIdle()

        // Then
        assertThat(repository.current()?.reminderWindow).isEqualTo(ReminderWindow(startHour = 9, endHour = 20))
    }

    @Test
    fun `given loaded settings, when choosing a theme, then should store it`() = runTest {
        // Given
        val repository = FakeUserPreferencesRepository(aUserPreferences())
        val viewModel = createViewModel(repository)
        viewModel.loadSettings()
        advanceUntilIdle()

        // When
        viewModel.updateThemeMode(ThemeChoice.Dark)
        advanceUntilIdle()

        // Then
        assertThat(repository.current()?.themeMode).isEqualTo(ThemeMode.Dark)
    }

    @Test
    fun `given no stored preferences, when loading settings, then should keep waiting`() = runTest {
        // Given
        val viewModel = createViewModel(FakeUserPreferencesRepository())

        // When
        viewModel.loadSettings()
        advanceUntilIdle()

        // Then
        assertThat(viewModel.uiState.value).isEqualTo(SettingsUiState.Idle)
    }

    @Test
    fun `given no stored preferences, when stepping daily target, then should stay idle`() = runTest {
        // Given
        val viewModel = createViewModel(FakeUserPreferencesRepository())
        viewModel.loadSettings()
        advanceUntilIdle()

        // When
        viewModel.stepDailyTarget(1)
        advanceUntilIdle()

        // Then
        assertThat(viewModel.uiState.value).isEqualTo(SettingsUiState.Idle)
    }

    @Test
    fun `given no stored preferences, when refreshing permission, then should stay idle`() = runTest {
        // Given
        val viewModel = createViewModel(FakeUserPreferencesRepository())

        // When
        viewModel.refreshNotificationPermission()
        advanceUntilIdle()

        // Then
        assertThat(viewModel.uiState.value).isEqualTo(SettingsUiState.Idle)
    }

    @Test
    fun `given already following preferences, when loading again, then should keep a single subscription`() = runTest {
        // Given
        val viewModel = createViewModel(FakeUserPreferencesRepository(aUserPreferences()))
        viewModel.loadSettings()
        advanceUntilIdle()

        // When
        viewModel.loadSettings()
        advanceUntilIdle()

        // Then
        assertThat(viewModel.readyState().preferences).isEqualTo(aUserPreferences())
    }

    private fun TestScope.eventsOf(viewModel: SettingsViewModel): List<SettingsEvent> {
        val events = mutableListOf<SettingsEvent>()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.events.collect(events::add) }
        return events
    }

    @ParameterizedTest
    @CsvSource("false, false, Unsupported", "true, false, Missing", "true, true, Placed")
    fun `given a launcher and a home screen, when loading, then should show the widget status`(
        isSupported: Boolean,
        isPlaced: Boolean,
        expected: WidgetStatus,
    ) = runTest {
        // Given
        val viewModel = createViewModel(
            FakeUserPreferencesRepository(aUserPreferences()),
            widget = FakeHomeScreenWidget(isSupported, isPlaced),
        )

        // When
        viewModel.loadSettings()
        advanceUntilIdle()

        // Then
        assertThat(viewModel.readyState().widget).isEqualTo(expected)
    }

    @Test
    fun `given a widget requested, when coming back with it placed, then should tell it once`() = runTest {
        // Given
        val widget = FakeHomeScreenWidget()
        val logger = RecordingAppLogger()
        val viewModel = createViewModel(
            FakeUserPreferencesRepository(aUserPreferences()),
            widget = widget,
            logger = logger,
        )
        val events = eventsOf(viewModel)
        viewModel.loadSettings()
        advanceUntilIdle()
        viewModel.addWidget()

        // When
        widget.placed = true
        viewModel.refreshWidgetStatus()
        viewModel.refreshWidgetStatus()
        advanceUntilIdle()

        // Then
        assertThat(widget.pinRequests).isEqualTo(1)
        assertThat(viewModel.readyState().widget).isEqualTo(WidgetStatus.Placed)
        assertThat(events).containsExactly(SettingsEvent.WidgetAdded)
        assertThat(logger.events.map { it.name }).containsExactly("widget_pin_requested")
    }

    @Test
    fun `given a widget requested, when coming back without it, then should tell nothing`() = runTest {
        // Given
        val viewModel = createViewModel(FakeUserPreferencesRepository(aUserPreferences()))
        val events = eventsOf(viewModel)
        viewModel.addWidget()

        // When
        viewModel.refreshWidgetStatus()
        advanceUntilIdle()

        // Then
        assertThat(events).isEmpty()
    }

    @Test
    fun `given a widget already placed, when adding another, then should tell nothing`() = runTest {
        // Given
        val viewModel = createViewModel(
            FakeUserPreferencesRepository(aUserPreferences()),
            widget = FakeHomeScreenWidget(placed = true),
        )
        val events = eventsOf(viewModel)
        viewModel.addWidget()

        // When
        viewModel.refreshWidgetStatus()
        advanceUntilIdle()

        // Then
        assertThat(events).isEmpty()
    }
}
