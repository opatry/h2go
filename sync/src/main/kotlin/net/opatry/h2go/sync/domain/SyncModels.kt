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

package net.opatry.h2go.sync.domain

import kotlinx.datetime.LocalDate
import net.opatry.h2go.preference.domain.UserPreferences
import net.opatry.h2go.preference.domain.VolumeUnit
import kotlin.time.Instant

/**
 * One glass as synced. A removed glass is kept as a tombstone, so a removal made on one device is never undone by
 * a device that has not seen it.
 */
data class SyncedGlass(
    val id: String,
    val volume: Int,
    val unit: VolumeUnit,
    val loggedAt: Instant,
    val isRemoved: Boolean,
    val updatedAt: Instant,
)

/** A day as synced: its target, and its glasses. The target is last-writer-wins, the glasses are merged by id. */
data class SyncedDay(
    val date: LocalDate,
    val target: Int,
    val unit: VolumeUnit,
    val targetUpdatedAt: Instant,
    val glasses: List<SyncedGlass>,
)

/** The preferences as synced, as one record: the latest change wins. */
data class SyncedSettings(
    val preferences: UserPreferences,
    val updatedAt: Instant,
)

/** A set of changes, either to send or to apply. Only the changed days and glasses are in it. */
data class SyncBatch(
    val days: List<SyncedDay> = emptyList(),
    val settings: SyncedSettings? = null,
) {
    val isEmpty: Boolean
        get() = days.isEmpty() && settings == null
}

/** What the remote holds after [cursor]: the changed days and settings, and the cursor to ask from next time. */
data class PullResult(
    val batch: SyncBatch,
    val cursor: Long,
)

/** The account the data is synced with. Its [id] is the user id on the remote. */
data class SyncAccount(
    val id: String,
    val email: String?,
)
