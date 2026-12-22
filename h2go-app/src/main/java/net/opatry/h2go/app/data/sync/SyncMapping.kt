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

package net.opatry.h2go.app.data.sync

import kotlinx.datetime.LocalDate
import net.opatry.h2go.preference.data.UserPreferencesMapper
import net.opatry.h2go.preference.data.entity.UserPreferencesEntity
import net.opatry.h2go.preference.domain.VolumeUnit
import net.opatry.h2go.sync.domain.SyncedDay
import net.opatry.h2go.sync.domain.SyncedGlass
import net.opatry.h2go.sync.domain.SyncedSettings
import net.opatry.h2go.tracking.data.entity.DailyRecordEntity
import net.opatry.h2go.tracking.data.entity.GlassEntity
import kotlin.time.Instant

/** Converts the Room rows of the day and settings into the sync models, and back. Pending marks are not synced. */
internal class SyncMapping(private val preferencesMapper: UserPreferencesMapper) {

    fun toSynced(record: DailyRecordEntity, glasses: List<GlassEntity>) = SyncedDay(
        date = LocalDate.parse(record.date),
        target = record.target,
        unit = VolumeUnit.valueOf(record.unit),
        targetUpdatedAt = Instant.fromEpochMilliseconds(record.updatedAt),
        glasses = glasses.map(::toSynced),
    )

    fun toSynced(glass: GlassEntity) = SyncedGlass(
        id = glass.id,
        volume = glass.volume,
        unit = VolumeUnit.valueOf(glass.unit),
        loggedAt = Instant.fromEpochMilliseconds(glass.loggedAt),
        isRemoved = glass.isRemoved,
        updatedAt = Instant.fromEpochMilliseconds(glass.updatedAt),
    )

    fun toSynced(entity: UserPreferencesEntity) = SyncedSettings(
        preferences = preferencesMapper.toDomain(entity),
        updatedAt = Instant.fromEpochMilliseconds(entity.updatedAt),
    )

    fun toRecordEntity(day: SyncedDay, pendingSync: Boolean) = DailyRecordEntity(
        date = day.date.toString(),
        target = day.target,
        unit = day.unit.name,
        updatedAt = day.targetUpdatedAt.toEpochMilliseconds(),
        pendingSync = pendingSync,
    )

    fun toGlassEntity(day: SyncedDay, glass: SyncedGlass, pendingSync: Boolean) = GlassEntity(
        id = glass.id,
        date = day.date.toString(),
        volume = glass.volume,
        unit = glass.unit.name,
        loggedAt = glass.loggedAt.toEpochMilliseconds(),
        isRemoved = glass.isRemoved,
        updatedAt = glass.updatedAt.toEpochMilliseconds(),
        pendingSync = pendingSync,
    )

    fun toSettingsEntity(settings: SyncedSettings, pendingSync: Boolean): UserPreferencesEntity =
        preferencesMapper.toEntity(
            preferences = settings.preferences,
            updatedAt = settings.updatedAt.toEpochMilliseconds(),
            pendingSync = pendingSync,
        )
}
