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

package net.opatry.h2go.tracking.fake

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.datetime.LocalDate
import net.opatry.h2go.preference.domain.UserPreferences
import net.opatry.h2go.preference.domain.UserPreferencesRepository
import net.opatry.h2go.preference.domain.VolumeUnit
import net.opatry.h2go.tracking.domain.AnalyticsMarks
import net.opatry.h2go.tracking.domain.DailyRecord
import net.opatry.h2go.tracking.domain.DailyRecordRepository
import net.opatry.h2go.tracking.domain.Glass
import net.opatry.h2go.tracking.domain.HomeScreenWidget
import net.opatry.h2go.tracking.domain.ReminderLog
import kotlin.time.Clock
import kotlin.time.Duration.Companion.hours
import kotlin.time.Instant

class FakeUserPreferencesRepository(
    initialPreferences: UserPreferences? = aUserPreferences(),
) : UserPreferencesRepository {
    private val storage = MutableStateFlow(initialPreferences)

    override fun getUserPreferences(): Flow<UserPreferences?> = storage

    override suspend fun updateUserPreferences(preferences: UserPreferences) {
        storage.value = preferences
    }

    override suspend fun resetUserPreferences(defaultValue: UserPreferences) {
        storage.value = defaultValue
    }
}

class FakeDailyRecordRepository(
    vararg records: DailyRecord,
) : DailyRecordRepository {
    private val storage = MutableStateFlow(records.associateBy(DailyRecord::date))

    override fun observeRecord(date: LocalDate): Flow<DailyRecord?> = storage.map { it[date] }.distinctUntilChanged()

    override fun observeRecords(from: LocalDate, to: LocalDate): Flow<List<DailyRecord>> = storage
        .map { records -> records.values.filter { it.date in from..to }.sortedBy(DailyRecord::date) }
        .distinctUntilChanged()

    override fun observeFirstRecordDate(): Flow<LocalDate?> = storage
        .map { records -> records.keys.minOrNull() }
        .distinctUntilChanged()

    override suspend fun addGlass(date: LocalDate, target: Int, unit: VolumeUnit, glass: Glass) {
        storage.update { records ->
            val record = records[date] ?: DailyRecord(date, target, unit)
            records + (date to record.copy(glasses = record.glasses + glass))
        }
    }

    override suspend fun removeGlass(glassId: String, removedAt: Instant): Boolean {
        val record = storage.value.values.find { record -> record.glasses.any { it.id == glassId } } ?: return false
        val glass = record.glasses.single { it.id == glassId }
        storage.update { it + (record.date to record.copy(glasses = record.glasses - glass)) }
        return true
    }

    override suspend fun updateTarget(date: LocalDate, target: Int, unit: VolumeUnit) {
        storage.update { records ->
            val record = records[date] ?: return
            records + (date to record.copy(target = target, unit = unit))
        }
    }
}

class FakeAnalyticsMarks : AnalyticsMarks {
    private val storage = mutableMapOf<String, String>()

    override suspend fun read(key: String): String? = storage[key]

    override suspend fun write(key: String, value: String) {
        storage[key] = value
    }
}

class FakeReminderLog(initialLastReminderAt: Instant? = null) : ReminderLog {
    private val storage = MutableStateFlow(initialLastReminderAt)

    override fun observeLastReminderAt(): Flow<Instant?> = storage

    override suspend fun record(at: Instant) {
        storage.value = at
    }

    override suspend fun clear() {
        storage.value = null
    }
}

class FakeClock(var now: Instant) : Clock {
    override fun now(): Instant = now
}

fun aUserPreferences(
    dailyTarget: Int = 2000,
    glassVolume: Int = 250,
    volumeUnit: VolumeUnit = VolumeUnit.Milliliter,
) = UserPreferences(
    dailyTarget = dailyTarget,
    glassVolume = glassVolume,
    volumeUnit = volumeUnit,
    areNotificationsEnabled = false,
    notificationsFrequency = 2.hours,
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
