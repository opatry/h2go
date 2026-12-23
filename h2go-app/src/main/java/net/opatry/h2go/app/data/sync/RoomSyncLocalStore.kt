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

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.datetime.LocalDate
import net.opatry.h2go.preference.data.UserPreferencesDao
import net.opatry.h2go.sync.domain.SyncBatch
import net.opatry.h2go.sync.domain.SyncLocalStore
import net.opatry.h2go.sync.domain.SyncState
import net.opatry.h2go.tracking.data.DailyRecordSyncDao
import net.opatry.h2go.tracking.data.entity.DailyRecordEntity
import net.opatry.h2go.tracking.data.entity.GlassEntity
import kotlin.time.Instant

/** The sync view of the Room database: the pending marks say what changed on this device since the last push. */
@Suppress("TooManyFunctions") // one method per port operation: the store is the whole Room side of sync
internal class RoomSyncLocalStore(
    private val dailyRecordDao: DailyRecordSyncDao,
    private val userPreferencesDao: UserPreferencesDao,
    private val syncStateDao: SyncStateDao,
    private val mapping: SyncMapping,
) : SyncLocalStore {

    override suspend fun pendingBatch(): SyncBatch {
        val records = dailyRecordDao.getPendingRecords()
        val glassesByDate = glassesOf(records.map(DailyRecordEntity::date))
        val settings = userPreferencesDao.getUserPreferencesOnce()?.takeIf { it.pendingSync }
        return SyncBatch(
            days = records.map { mapping.toSynced(it, glassesByDate[it.date].orEmpty()) },
            settings = settings?.let { mapping.toSynced(it) },
        )
    }

    override suspend fun currentBatch(dates: Set<LocalDate>, withSettings: Boolean): SyncBatch {
        val keys = dates.map(LocalDate::toString)
        val records = dailyRecordDao.getRecords(keys)
        val glassesByDate = glassesOf(keys)
        val settings = if (withSettings) userPreferencesDao.getUserPreferencesOnce() else null
        return SyncBatch(
            days = records.map { mapping.toSynced(it, glassesByDate[it.date].orEmpty()) },
            settings = settings?.let { mapping.toSynced(it) },
        )
    }

    override suspend fun markPushed(batch: SyncBatch) {
        batch.days.forEach { day ->
            dailyRecordDao.markRecordPushed(day.date.toString(), day.targetUpdatedAt.toEpochMilliseconds())
            day.glasses.forEach { glass ->
                dailyRecordDao.markGlassPushed(glass.id, glass.updatedAt.toEpochMilliseconds())
            }
        }
        batch.settings?.let { userPreferencesDao.markPushed(it.updatedAt.toEpochMilliseconds()) }
    }

    override suspend fun save(batch: SyncBatch) {
        if (batch.days.isNotEmpty()) {
            dailyRecordDao.upsertFromRemote(
                records = batch.days.map { mapping.toRecordEntity(it, pendingSync = false) },
                glasses = batch.days.flatMap { day ->
                    day.glasses.map { mapping.toGlassEntity(day, it, pendingSync = false) }
                },
            )
        }
        batch.settings?.let { settings ->
            // Not synced: each device offers its own widget.
            val isWidgetSuggestionDone = userPreferencesDao.getUserPreferencesOnce()?.isWidgetSuggestionDone == true
            userPreferencesDao.upsert(
                mapping.toSettingsEntity(settings, pendingSync = false)
                    .copy(isWidgetSuggestionDone = isWidgetSuggestionDone),
            )
        }
    }

    override suspend fun state(): SyncState = syncStateDao.getState()?.let { entity ->
        SyncState(
            accountId = entity.accountId,
            cursor = entity.pullCursor,
            lastSyncedAt = entity.lastSyncedAt?.let(Instant::fromEpochMilliseconds),
        )
    } ?: SyncState()

    override suspend fun saveState(state: SyncState) {
        val current = syncStateDao.getState() ?: SyncStateEntity()
        syncStateDao.save(
            current.copy(
                pullCursor = state.cursor,
                accountId = state.accountId,
                lastSyncedAt = state.lastSyncedAt?.toEpochMilliseconds(),
            ),
        )
    }

    override suspend fun setRestoreRecapPending(pending: Boolean) {
        val current = syncStateDao.getState() ?: SyncStateEntity()
        syncStateDao.save(current.copy(restoreRecapPending = pending))
    }

    override fun observeRestoreRecapPending(): Flow<Boolean> =
        syncStateDao.observeRestoreRecapPending().map { it == true }

    override suspend fun switchAccount(accountId: String?) {
        saveState(SyncState(accountId = accountId))
        dailyRecordDao.markAllDaysPending()
        dailyRecordDao.markAllGlassesPending()
        userPreferencesDao.markAllPending()
    }

    override fun observePendingCount(): Flow<Int> = syncStateDao.observePendingCount()

    override fun observeLastSyncedAt(): Flow<Instant?> =
        syncStateDao.observeLastSyncedAt().map { millis -> millis?.let(Instant::fromEpochMilliseconds) }

    private suspend fun glassesOf(dates: List<String>): Map<String, List<GlassEntity>> =
        dailyRecordDao.getGlassesOf(dates).groupBy(GlassEntity::date)
}
