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

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow
import net.opatry.h2go.tracking.data.entity.DailyRecordEntity
import net.opatry.h2go.tracking.data.entity.DailyRecordRow
import net.opatry.h2go.tracking.data.entity.GlassEntity

@Dao
interface DailyRecordDao {
    /** One row per glass left on that day, in the order they were logged. Empty when the day has no record. */
    @Query(
        """
        SELECT record.*,
            glass.id AS glass_id,
            glass.date AS glass_date,
            glass.volume AS glass_volume,
            glass.unit AS glass_unit,
            glass.loggedAt AS glass_loggedAt,
            glass.isRemoved AS glass_isRemoved,
            glass.updatedAt AS glass_updatedAt
        FROM daily_record AS record
        LEFT JOIN glass ON glass.date = record.date AND glass.isRemoved = 0
        WHERE record.date = :date
        ORDER BY glass.loggedAt, glass.id
        """
    )
    fun getRecord(date: String): Flow<List<DailyRecordRow>>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertRecordIfMissing(record: DailyRecordEntity)

    @Insert
    suspend fun insertGlass(glass: GlassEntity)

    @Transaction
    suspend fun addGlass(record: DailyRecordEntity, glass: GlassEntity) {
        insertRecordIfMissing(record)
        insertGlass(glass)
    }

    /** Returns the number of glasses changed: 0 when the glass is unknown or already in that state. */
    @Query("UPDATE glass SET isRemoved = :isRemoved, updatedAt = :updatedAt WHERE id = :id AND isRemoved != :isRemoved")
    suspend fun setGlassRemoved(id: String, isRemoved: Boolean, updatedAt: Long): Int

    @Query("UPDATE daily_record SET target = :target, unit = :unit WHERE date = :date")
    suspend fun updateTarget(date: String, target: Int, unit: String)
}
