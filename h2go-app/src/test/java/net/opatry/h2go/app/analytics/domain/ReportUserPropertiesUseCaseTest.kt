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

package net.opatry.h2go.app.analytics.domain

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.runTest
import net.opatry.h2go.diagnostics.UserProperty
import net.opatry.h2go.preference.domain.ObserveUserPreferencesUseCase
import net.opatry.h2go.preference.domain.UserPreferences
import net.opatry.h2go.preference.domain.UserPreferencesRepository
import net.opatry.h2go.preference.domain.defaultUserPreferences
import net.opatry.h2go.sync.domain.ObserveSyncStatusUseCase
import net.opatry.h2go.sync.fake.FakeSyncAccounts
import net.opatry.h2go.sync.fake.FakeSyncLocalStore
import net.opatry.h2go.tracking.domain.HomeScreenWidget
import net.opatry.test.util.RecordingAnalytics
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test

class ReportUserPropertiesUseCaseTest {
    private val analytics = RecordingAnalytics()
    private val preferences = InMemoryUserPreferences()
    private val widget = object : HomeScreenWidget {
        var placed = false
        override fun isPinningSupported(): Boolean = true
        override fun isPlaced(): Boolean = placed
        override fun requestPin() = Unit
    }
    private val accounts = FakeSyncAccounts()
    private val useCase = ReportUserPropertiesUseCase(
        observeUserPreferences = ObserveUserPreferencesUseCase(preferences),
        homeScreenWidget = widget,
        observeSyncStatus = ObserveSyncStatusUseCase(accounts, FakeSyncLocalStore()),
        analytics = analytics,
    )

    @Test
    fun `given reminders, widget and sync all on, when reporting, then should set the three properties on`() = runTest {
        // Given
        preferences.value.value = defaultUserPreferences(countryCode = "FR").copy(areNotificationsEnabled = true)
        widget.placed = true
        accounts.signedIn()

        // When
        useCase()

        // Then
        assertThat(analytics.userProperties).containsExactlyInAnyOrderEntriesOf(
            mapOf(
                UserProperty.RemindersOn to true,
                UserProperty.WidgetPlaced to true,
                UserProperty.SyncOn to true,
            ),
        )
    }

    @Test
    fun `given nothing set up yet, when reporting, then should set the three properties off`() = runTest {
        // When
        useCase()

        // Then
        assertThat(analytics.userProperties).containsExactlyInAnyOrderEntriesOf(
            mapOf(
                UserProperty.RemindersOn to false,
                UserProperty.WidgetPlaced to false,
                UserProperty.SyncOn to false,
            ),
        )
    }
}

private class InMemoryUserPreferences : UserPreferencesRepository {
    val value = MutableStateFlow<UserPreferences?>(null)
    override fun getUserPreferences(): Flow<UserPreferences?> = value
    override suspend fun updateUserPreferences(preferences: UserPreferences) {
        value.value = preferences
    }
    override suspend fun resetUserPreferences(defaultValue: UserPreferences) {
        value.value = defaultValue
    }
}
