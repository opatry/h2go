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

package net.opatry.h2go.app.review

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.datetime.LocalDate
import net.opatry.h2go.app.review.domain.ReviewRequests
import net.opatry.h2go.app.review.domain.StoreReviews
import net.opatry.h2go.preference.domain.VolumeUnit
import net.opatry.h2go.tracking.domain.DailyRecord
import net.opatry.h2go.tracking.domain.DailyRecordRepository
import net.opatry.h2go.tracking.domain.Glass
import kotlin.time.Instant

class FakeReviewRequests(var date: LocalDate? = null) : ReviewRequests {
    override suspend fun lastDate(): LocalDate? = date

    override suspend fun record(date: LocalDate) {
        this.date = date
    }
}

class FakeStoreReviews(var answer: suspend () -> Unit = {}) : StoreReviews {
    override suspend fun prepare() = answer()
}

class FakeDailyRecordRepository : DailyRecordRepository {
    private val storage = MutableStateFlow(emptyMap<LocalDate, DailyRecord>())
    private var glassCount = 0

    /** Logs one glass of [volume] on each of [dates], for a target of 2000 ml. Returns the id of the last one. */
    suspend fun log(vararg dates: LocalDate, volume: Int = 250): String {
        dates.forEach { date ->
            val glass = Glass("glass-${++glassCount}", volume, VolumeUnit.Milliliter, Instant.fromEpochMilliseconds(0))
            addGlass(date, target = 2000, unit = VolumeUnit.Milliliter, glass = glass)
        }
        return "glass-$glassCount"
    }

    override fun observeRecord(date: LocalDate): Flow<DailyRecord?> = storage.map { it[date] }

    override fun observeRecords(from: LocalDate, to: LocalDate): Flow<List<DailyRecord>> = storage
        .map { records -> records.values.filter { it.date in from..to }.sortedBy(DailyRecord::date) }

    override fun observeFirstRecordDate(): Flow<LocalDate?> = storage.map { it.keys.minOrNull() }

    override suspend fun addGlass(date: LocalDate, target: Int, unit: VolumeUnit, glass: Glass) {
        storage.update { records ->
            val record = records[date] ?: DailyRecord(date, target, unit)
            records + (date to record.copy(glasses = record.glasses + glass))
        }
    }

    override suspend fun removeGlass(glassId: String, removedAt: Instant): Boolean {
        storage.update { records ->
            records.mapValues { (_, record) -> record.copy(glasses = record.glasses.filter { it.id != glassId }) }
        }
        return true
    }

    override suspend fun updateTarget(date: LocalDate, target: Int, unit: VolumeUnit) =
        error("The review never changes a target")
}
