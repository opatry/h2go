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

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.datetime.LocalDate
import net.opatry.h2go.preference.domain.VolumeUnit
import net.opatry.h2go.tracking.data.entity.DailyRecordEntity
import net.opatry.h2go.tracking.domain.DailyRecord
import net.opatry.h2go.tracking.domain.DailyRecordRepository
import net.opatry.h2go.tracking.domain.Glass
import kotlin.time.Clock
import kotlin.time.Instant

class DailyRecordRepositoryImpl(
    private val dao: DailyRecordDao,
    private val mapper: DailyRecordMapper,
    private val clock: Clock,
) : DailyRecordRepository {

    // Room emits again on any change to the tables, including a change to another day.
    override fun observeRecord(date: LocalDate): Flow<DailyRecord?> = dao.getRecord(date.toString())
        .map(mapper::toDomain)
        .distinctUntilChanged()

    override fun observeRecords(from: LocalDate, to: LocalDate): Flow<List<DailyRecord>> =
        dao.getRecords(from.toString(), to.toString())
            .map(mapper::toDomainList)
            .distinctUntilChanged()

    override fun observeFirstRecordDate(): Flow<LocalDate?> = dao.getFirstDate()
        .map { it?.let(LocalDate::parse) }
        .distinctUntilChanged()

    override suspend fun addGlass(date: LocalDate, target: Int, unit: VolumeUnit, glass: Glass) {
        dao.addGlass(
            record = DailyRecordEntity(
                date = date.toString(),
                target = target,
                unit = unit.name,
                // a day created by a glass starts with the time of that glass
                updatedAt = glass.loggedAt.toEpochMilliseconds(),
            ),
            glass = mapper.toEntity(date, glass),
        )
    }

    override suspend fun removeGlass(glassId: String, removedAt: Instant): Boolean =
        dao.setGlassRemoved(glassId, isRemoved = true, updatedAt = removedAt.toEpochMilliseconds()) > 0

    override suspend fun updateTarget(date: LocalDate, target: Int, unit: VolumeUnit) {
        dao.updateTarget(date.toString(), target, unit.name, updatedAt = clock.now().toEpochMilliseconds())
    }
}
