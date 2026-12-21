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

package net.opatry.h2go.tracking.data

import kotlinx.datetime.LocalDate
import net.opatry.h2go.preference.domain.VolumeUnit
import net.opatry.h2go.tracking.data.entity.DailyRecordRow
import net.opatry.h2go.tracking.data.entity.GlassEntity
import net.opatry.h2go.tracking.domain.DailyRecord
import net.opatry.h2go.tracking.domain.Glass
import kotlin.time.Instant

class DailyRecordMapper {

    /** Maps the [rows] of a single day, null when there are none. */
    fun toDomain(rows: List<DailyRecordRow>): DailyRecord? {
        if (rows.isEmpty()) return null
        val record = rows.first().record
        return DailyRecord(
            date = LocalDate.parse(record.date),
            target = record.target,
            unit = VolumeUnit.valueOf(record.unit),
            glasses = rows.mapNotNull(DailyRecordRow::glass).map(::toDomain),
        )
    }

    /** Maps the [rows] of several days, grouped by date and in date order. Days without a record are absent. */
    fun toDomainList(rows: List<DailyRecordRow>): List<DailyRecord> =
        rows.groupBy { it.record.date }.values.mapNotNull(::toDomain)

    private fun toDomain(entity: GlassEntity) = Glass(
        id = entity.id,
        volume = entity.volume,
        unit = VolumeUnit.valueOf(entity.unit),
        loggedAt = Instant.fromEpochMilliseconds(entity.loggedAt),
    )

    fun toEntity(date: LocalDate, glass: Glass) = GlassEntity(
        id = glass.id,
        date = date.toString(),
        volume = glass.volume,
        unit = glass.unit.name,
        loggedAt = glass.loggedAt.toEpochMilliseconds(),
        isRemoved = false,
        updatedAt = glass.loggedAt.toEpochMilliseconds(),
    )
}
