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

import kotlinx.coroutines.flow.first
import kotlinx.datetime.LocalDate
import kotlin.time.Clock

class RemoveGlassUseCase(
    private val dailyRecordRepository: DailyRecordRepository,
    private val clock: Clock,
) {
    /**
     * Removes [glassId] from [date], or the last glass logged when no glass is given.
     *
     * Returns the id of the removed glass, to put it back with [RestoreGlassUseCase], or null when there was
     * nothing to remove.
     */
    suspend operator fun invoke(date: LocalDate, glassId: String? = null): String? {
        val glasses = dailyRecordRepository.observeRecord(date).first()?.glasses.orEmpty()
        val glass = if (glassId == null) glasses.lastOrNull() else glasses.find { it.id == glassId }
        if (glass == null) return null
        val isRemoved = dailyRecordRepository.removeGlass(glass.id, removedAt = clock.now())
        return if (isRemoved) glass.id else null
    }
}
