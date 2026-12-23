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

/**
 * Merge rules, the same on the device and on the remote. They only depend on the data itself and on the times
 * written with it, so the result does not depend on the order the changes arrive in.
 */
object SyncMerge {

    /** A glass is never edited, only removed: a removal wins over any version that does not know it. */
    fun glass(local: SyncedGlass?, remote: SyncedGlass): SyncedGlass {
        if (local == null) return remote
        require(local.id == remote.id) { "Only versions of the same glass merge" }
        val newest = if (remote.updatedAt > local.updatedAt) remote else local
        return newest.copy(
            isRemoved = local.isRemoved || remote.isRemoved,
            updatedAt = maxOf(local.updatedAt, remote.updatedAt),
        )
    }

    /** The target is the one of the latest change; the glasses of both versions are kept, merged by id. */
    fun day(local: SyncedDay?, remote: SyncedDay): SyncedDay {
        if (local == null) return remote
        require(local.date == remote.date) { "Only versions of the same day merge" }
        val target = if (remote.targetUpdatedAt > local.targetUpdatedAt) remote else local
        val glasses = (local.glasses + remote.glasses)
            .groupBy(SyncedGlass::id)
            .values
            .map { versions -> versions.reduce { merged, version -> glass(merged, version) } }
            .sortedWith(compareBy({ it.loggedAt }, { it.id }))
        return SyncedDay(
            date = local.date,
            target = target.target,
            unit = target.unit,
            targetUpdatedAt = maxOf(local.targetUpdatedAt, remote.targetUpdatedAt),
            glasses = glasses,
        )
    }

    /** The settings of the latest change replace the others as one record. */
    fun settings(local: SyncedSettings?, remote: SyncedSettings): SyncedSettings =
        if (local == null || remote.updatedAt > local.updatedAt) remote else local
}
