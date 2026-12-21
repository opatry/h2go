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

package net.opatry.h2go.tracking.domain

import kotlinx.coroutines.flow.Flow
import kotlinx.datetime.LocalDate
import net.opatry.h2go.preference.domain.VolumeUnit
import kotlin.time.Instant

interface DailyRecordRepository {
    /** The record of [date] with its glasses in the order they were logged, or null when nothing was ever logged. */
    fun observeRecord(date: LocalDate): Flow<DailyRecord?>

    /** Adds [glass] to [date]. [target] and [unit] are only used to create the record when there is none yet. */
    suspend fun addGlass(date: LocalDate, target: Int, unit: VolumeUnit, glass: Glass)

    /** Returns false when there is no such glass to remove. The glass stays in storage, flagged as removed. */
    suspend fun removeGlass(glassId: String, removedAt: Instant): Boolean

    /** The records from [from] to [to], both included, in date order. Days without a record are absent. */
    fun observeRecords(from: LocalDate, to: LocalDate): Flow<List<DailyRecord>>

    /** Date of the oldest record, or null when nothing was ever logged. */
    fun observeFirstRecordDate(): Flow<LocalDate?>

    /** Changes the target of [date] if it has a record, and does nothing otherwise. */
    suspend fun updateTarget(date: LocalDate, target: Int, unit: VolumeUnit)
}
