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

package net.opatry.h2go.settings.fake

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.datetime.LocalDate
import net.opatry.h2go.preference.domain.NotificationPermission
import net.opatry.h2go.preference.domain.ThemeMode
import net.opatry.h2go.preference.domain.UserPreferences
import net.opatry.h2go.preference.domain.UserPreferencesRepository
import net.opatry.h2go.preference.domain.VolumeUnit
import net.opatry.h2go.tracking.domain.DailyRecord
import net.opatry.h2go.tracking.domain.DailyRecordRepository
import net.opatry.h2go.tracking.domain.Glass
import net.opatry.h2go.tracking.domain.HomeScreenWidget
import kotlin.time.Duration
import kotlin.time.Duration.Companion.hours
import kotlin.time.Instant

class FakeUserPreferencesRepository(
    initialPreferences: UserPreferences? = null,
) : UserPreferencesRepository {

    private val storage = MutableStateFlow(initialPreferences)

    override fun getUserPreferences(): Flow<UserPreferences?> = storage

    override suspend fun updateUserPreferences(preferences: UserPreferences) {
        storage.value = preferences
    }

    override suspend fun resetUserPreferences(defaultValue: UserPreferences) {
        storage.value = defaultValue
    }

    fun current(): UserPreferences? = storage.value
}

/** Knows only the target of each day in [targets], which is all settings can change. */
class FakeDailyRecordRepository(
    val targets: MutableMap<LocalDate, Int> = mutableMapOf(),
) : DailyRecordRepository {
    override fun observeRecord(date: LocalDate): Flow<DailyRecord?> = error("settings never read a day")

    override fun observeRecords(from: LocalDate, to: LocalDate): Flow<List<DailyRecord>> =
        error("settings never read a range of days")

    override fun observeFirstRecordDate(): Flow<LocalDate?> = error("settings never read the first day")

    override suspend fun addGlass(date: LocalDate, target: Int, unit: VolumeUnit, glass: Glass) =
        error("settings never add a glass")

    override suspend fun removeGlass(glassId: String, removedAt: Instant): Boolean =
        error("settings never remove a glass")

    override suspend fun updateTarget(date: LocalDate, target: Int, unit: VolumeUnit) {
        targets.computeIfPresent(date) { _, _ -> target }
    }
}

/** Notification permission that can be flipped from a test, as the system does from its settings. */
class FakeNotificationPermission(
    var allowed: Boolean = true,
) : NotificationPermission {
    override fun isAllowed(): Boolean = allowed
}

@Suppress("LongParameterList")
fun aUserPreferences(
    dailyTarget: Int = 2000,
    glassVolume: Int = 250,
    volumeUnit: VolumeUnit = VolumeUnit.Milliliter,
    areNotificationsEnabled: Boolean = false,
    notificationsFrequency: Duration = 2.hours,
    themeMode: ThemeMode = ThemeMode.System,
) = UserPreferences(
    dailyTarget = dailyTarget,
    glassVolume = glassVolume,
    volumeUnit = volumeUnit,
    areNotificationsEnabled = areNotificationsEnabled,
    notificationsFrequency = notificationsFrequency,
    themeMode = themeMode,
)

class FakeHomeScreenWidget(
    var isSupported: Boolean = true,
    var placed: Boolean = false,
) : HomeScreenWidget {
    var pinRequests = 0

    override fun isPinningSupported(): Boolean = isSupported

    override fun isPlaced(): Boolean = placed

    override fun requestPin() {
        pinRequests++
    }
}
