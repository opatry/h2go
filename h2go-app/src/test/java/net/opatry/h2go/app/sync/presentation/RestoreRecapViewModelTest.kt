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

package net.opatry.h2go.app.sync.presentation

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import net.opatry.h2go.preference.domain.ObserveUserPreferencesUseCase
import net.opatry.h2go.preference.domain.ReminderWindow
import net.opatry.h2go.preference.domain.UserPreferences
import net.opatry.h2go.preference.domain.UserPreferencesRepository
import net.opatry.h2go.preference.domain.VolumeUnit
import net.opatry.h2go.sync.domain.DismissRestoreRecapUseCase
import net.opatry.h2go.sync.domain.ObserveRestoreRecapUseCase
import net.opatry.h2go.sync.fake.FakeSyncLocalStore
import net.opatry.test.util.MainDispatcherExtension
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.ExtendWith
import kotlin.time.Duration.Companion.hours

@OptIn(ExperimentalCoroutinesApi::class)
@ExtendWith(MainDispatcherExtension::class)
class RestoreRecapViewModelTest {

    private val store = FakeSyncLocalStore()
    private val preferences = InMemoryUserPreferencesRepository(
        UserPreferences(
            dailyTarget = 2000,
            glassVolume = 250,
            volumeUnit = VolumeUnit.Milliliter,
            areNotificationsEnabled = false,
            notificationsFrequency = 1.hours,
        ),
    )

    private fun viewModel(isPermissionAllowed: Boolean = true) = RestoreRecapViewModel(
        observeRestoreRecap = ObserveRestoreRecapUseCase(store),
        dismissRestoreRecap = DismissRestoreRecapUseCase(store),
        observeUserPreferences = ObserveUserPreferencesUseCase(preferences),
        notificationPermission = { isPermissionAllowed },
    )

    @Test
    fun `given no restore, when loading the recap, then nothing is shown`() = runTest {
        // Given
        val viewModel = viewModel()

        // When
        viewModel.loadRestoreRecap()
        advanceUntilIdle()

        // Then
        assertThat(viewModel.uiState.value).isEqualTo(RestoreRecapUiState.Idle)
    }

    @Test
    fun `given a restore is pending, when loading the recap, then the restored settings are shown`() = runTest {
        // Given
        store.setRestoreRecapPending(true)
        val viewModel = viewModel()

        // When
        viewModel.loadRestoreRecap()
        advanceUntilIdle()

        // Then
        assertThat(viewModel.uiState.value).isEqualTo(
            RestoreRecapUiState.Shown(dailyTarget = 2000, glassVolume = 250, isOunce = false),
        )
    }

    @Test
    fun `given restored reminders are on, when loading the recap, then their schedule is shown`() = runTest {
        // Given
        store.setRestoreRecapPending(true)
        preferences.current.value = preferences.current.value?.copy(
            areNotificationsEnabled = true,
            notificationsFrequency = 2.hours,
            reminderWindow = ReminderWindow(startHour = 9, endHour = 21),
        )
        val viewModel = viewModel()

        // When
        viewModel.loadRestoreRecap()
        advanceUntilIdle()

        // Then
        assertThat((viewModel.uiState.value as? RestoreRecapUiState.Shown)?.reminders)
            .isEqualTo(RestoredReminders(hours = 2, startHour = 9, endHour = 21))
    }

    @Test
    fun `given restored reminders and no permission, when loading the recap, then the permission is missing`() =
        runTest {
            // Given
            store.setRestoreRecapPending(true)
            preferences.current.value = preferences.current.value?.copy(areNotificationsEnabled = true)
            val viewModel = viewModel(isPermissionAllowed = false)

            // When
            viewModel.loadRestoreRecap()
            advanceUntilIdle()

            // Then
            assertThat((viewModel.uiState.value as? RestoreRecapUiState.Shown)?.reminders?.isPermissionMissing)
                .isTrue()
        }

    @Test
    fun `given reminders are off and no permission, when loading the recap, then no permission is needed`() =
        runTest {
            // Given
            store.setRestoreRecapPending(true)
            val viewModel = viewModel(isPermissionAllowed = false)

            // When
            viewModel.loadRestoreRecap()
            advanceUntilIdle()

            // Then
            assertThat((viewModel.uiState.value as? RestoreRecapUiState.Shown)?.reminders).isNull()
        }

    @Test
    fun `given a restore is pending and no preferences yet, when loading the recap, then nothing is shown`() =
        runTest {
            // Given
            store.setRestoreRecapPending(true)
            preferences.current.value = null
            val viewModel = viewModel()

            // When
            viewModel.loadRestoreRecap()
            advanceUntilIdle()

            // Then
            assertThat(viewModel.uiState.value).isEqualTo(RestoreRecapUiState.Idle)
        }

    @Test
    fun `given the recap is shown, when dismissing it, then it is no longer shown`() = runTest {
        // Given
        store.setRestoreRecapPending(true)
        val viewModel = viewModel()
        viewModel.loadRestoreRecap()
        advanceUntilIdle()

        // When
        viewModel.dismiss()
        advanceUntilIdle()

        // Then
        assertThat(viewModel.uiState.value).isEqualTo(RestoreRecapUiState.Idle)
    }

    private class InMemoryUserPreferencesRepository(initial: UserPreferences?) : UserPreferencesRepository {
        val current = MutableStateFlow(initial)
        override fun getUserPreferences() = current
        override suspend fun updateUserPreferences(preferences: UserPreferences) {
            current.value = preferences
        }
        override suspend fun resetUserPreferences(defaultValue: UserPreferences) {
            current.value = defaultValue
        }
    }
}
