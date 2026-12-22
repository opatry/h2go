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

package net.opatry.h2go.sync.fake

import kotlinx.datetime.LocalDate
import net.opatry.h2go.sync.domain.PullResult
import net.opatry.h2go.sync.domain.SyncBatch
import net.opatry.h2go.sync.domain.SyncException
import net.opatry.h2go.sync.domain.SyncLocalStore
import net.opatry.h2go.sync.domain.SyncMerge
import net.opatry.h2go.sync.domain.SyncRemote
import net.opatry.h2go.sync.domain.SyncedDay
import net.opatry.h2go.sync.domain.SyncedSettings

/**
 * A remote that keeps days and settings in memory. Each write is merged with the stored version, as a transaction
 * would do on Firestore, and bumps a server cursor.
 */
class FakeSyncRemote : SyncRemote {
    var isSignedIn = true
    var failure: Exception? = null
    var remoteFormatVersion: Int? = null
    val days = mutableMapOf<LocalDate, SyncedDay>()
    var settings: SyncedSettings? = null
    private var serverClock = 0L
    private val changedAt = mutableMapOf<LocalDate, Long>()
    private var settingsChangedAt = 0L

    override suspend fun push(batch: SyncBatch) {
        checkAccess()
        batch.days.forEach { day ->
            days[day.date] = SyncMerge.day(local = days[day.date], remote = day)
            changedAt[day.date] = ++serverClock
        }
        batch.settings?.let { incoming ->
            settings = SyncMerge.settings(local = settings, remote = incoming)
            settingsChangedAt = ++serverClock
        }
    }

    override suspend fun pull(cursor: Long): PullResult {
        checkAccess()
        val changedDays = days.filterKeys { changedAt.getOrElse(it) { 0L } > cursor }.values.toList()
        val changedSettings = settings.takeIf { settingsChangedAt > cursor }
        return PullResult(SyncBatch(changedDays, changedSettings), serverClock)
    }

    private fun checkAccess() {
        val error = when {
            !isSignedIn -> SyncException.NotSignedIn()
            failure != null -> SyncException.Unavailable(checkNotNull(failure))
            remoteFormatVersion != null -> SyncException.FormatTooRecent(checkNotNull(remoteFormatVersion))
            else -> null
        }
        error?.let { throw it }
    }
}

/** A device store kept in memory, with the pending marks a Room store keeps. */
class FakeSyncLocalStore(
    var days: MutableMap<LocalDate, SyncedDay> = mutableMapOf(),
    var settings: SyncedSettings? = null,
) : SyncLocalStore {
    /** Dates or settings changed since their last push, as the Room store keeps them. */
    val pendingDates = mutableSetOf<LocalDate>()
    var isSettingsPending = false
    private var cursor = 0L

    /** Records a local change, as the DAO write does. */
    fun changeDay(day: SyncedDay) {
        days[day.date] = SyncMerge.day(local = days[day.date], remote = day)
        pendingDates += day.date
    }

    fun changeSettings(settings: SyncedSettings) {
        this.settings = settings
        isSettingsPending = true
    }

    override suspend fun pendingBatch(): SyncBatch = SyncBatch(
        days = pendingDates.mapNotNull { days[it] },
        settings = settings.takeIf { isSettingsPending },
    )

    override suspend fun currentBatch(dates: Set<LocalDate>, withSettings: Boolean) = SyncBatch(
        days = dates.mapNotNull { days[it] },
        settings = settings.takeIf { withSettings },
    )

    override suspend fun markPushed(batch: SyncBatch) {
        batch.days.forEach { pushed ->
            if (days[pushed.date] == pushed) pendingDates -= pushed.date
        }
        if (batch.settings != null && settings == batch.settings) isSettingsPending = false
    }

    override suspend fun save(batch: SyncBatch) {
        batch.days.forEach { days[it.date] = it }
        batch.settings?.let { settings = it }
    }

    override suspend fun cursor() = cursor

    override suspend fun saveCursor(cursor: Long) {
        this.cursor = cursor
    }
}
