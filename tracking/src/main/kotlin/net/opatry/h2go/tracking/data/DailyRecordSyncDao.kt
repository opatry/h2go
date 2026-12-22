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
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Upsert
import net.opatry.h2go.tracking.data.entity.DailyRecordEntity
import net.opatry.h2go.tracking.data.entity.GlassEntity

/** The queries of sync: what changed on this device, and the writes of what the remote changed. */
@Suppress("ComplexInterface") // the sync queries of the two tables, one DAO for the whole sync side
@Dao
interface DailyRecordSyncDao {
    /** Days with a change not pushed yet: their own target, or one of their glasses. */
    @Query(
        "SELECT * FROM daily_record WHERE pendingSync = 1 " +
            "OR date IN (SELECT date FROM glass WHERE pendingSync = 1)"
    )
    suspend fun getPendingRecords(): List<DailyRecordEntity>

    @Query("SELECT * FROM daily_record WHERE date IN (:dates)")
    suspend fun getRecords(dates: List<String>): List<DailyRecordEntity>

    @Query("SELECT * FROM glass WHERE date IN (:dates)")
    suspend fun getGlassesOf(dates: List<String>): List<GlassEntity>

    /** Makes every day and glass pending, so the next push sends all of them. */
    @Query("UPDATE daily_record SET pendingSync = 1")
    suspend fun markAllDaysPending()

    @Query("UPDATE glass SET pendingSync = 1")
    suspend fun markAllGlassesPending()

    /** Marks the target of [date] as pushed, unless it changed since the batch was read. */
    @Query("UPDATE daily_record SET pendingSync = 0 WHERE date = :date AND updatedAt = :updatedAt")
    suspend fun markRecordPushed(date: String, updatedAt: Long)

    /** Marks the glass as pushed, unless it changed since the batch was read. */
    @Query("UPDATE glass SET pendingSync = 0 WHERE id = :id AND updatedAt = :updatedAt")
    suspend fun markGlassPushed(id: String, updatedAt: Long)

    /** Writes the state received from the remote, in one transaction. The records go first, the glasses refer to them. */
    @Transaction
    suspend fun upsertFromRemote(records: List<DailyRecordEntity>, glasses: List<GlassEntity>) {
        upsertRecords(records)
        upsertGlasses(glasses)
    }

    @Upsert
    suspend fun upsertRecords(records: List<DailyRecordEntity>)

    @Upsert
    suspend fun upsertGlasses(glasses: List<GlassEntity>)
}
