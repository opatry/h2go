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

import kotlinx.datetime.LocalDate
import net.opatry.h2go.preference.domain.VolumeUnit
import net.opatry.h2go.tracking.data.entity.DailyRecordEntity
import net.opatry.h2go.tracking.data.entity.DailyRecordRow
import net.opatry.h2go.tracking.data.entity.GlassEntity
import net.opatry.h2go.tracking.domain.DailyRecord
import net.opatry.h2go.tracking.domain.Glass
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import kotlin.time.Instant

class DailyRecordMapperTest {
    private val mapper = DailyRecordMapper()

    private val record = DailyRecordEntity(date = "2026-12-21", target = 2000, unit = "Milliliter")

    private fun aGlassEntity(id: String, loggedAt: Long) = GlassEntity(
        id = id,
        date = "2026-12-21",
        volume = 8,
        unit = "Oz",
        loggedAt = loggedAt,
        isRemoved = false,
        updatedAt = loggedAt,
    )

    @Test
    fun `given a row per glass, when mapping to domain, then should group them in one record`() {
        // Given
        val rows = listOf(
            DailyRecordRow(record, aGlassEntity("early", loggedAt = 1_000)),
            DailyRecordRow(record, aGlassEntity("late", loggedAt = 3_000)),
        )

        // When
        val result = mapper.toDomain(rows)

        // Then
        assertThat(result).isEqualTo(
            DailyRecord(
                date = LocalDate(2026, 12, 21),
                target = 2000,
                unit = VolumeUnit.Milliliter,
                glasses = listOf(
                    Glass("early", volume = 8, VolumeUnit.Oz, Instant.fromEpochMilliseconds(1_000)),
                    Glass("late", volume = 8, VolumeUnit.Oz, Instant.fromEpochMilliseconds(3_000)),
                ),
            )
        )
    }

    @Test
    fun `given a day without glass, when mapping to domain, then should keep its target`() {
        // When
        val result = mapper.toDomain(listOf(DailyRecordRow(record, glass = null)))

        // Then
        assertThat(result).isEqualTo(DailyRecord(LocalDate(2026, 12, 21), target = 2000, VolumeUnit.Milliliter))
    }

    @Test
    fun `given no row, when mapping to domain, then should have no record`() {
        // When / Then
        assertThat(mapper.toDomain(emptyList())).isNull()
    }

    @Test
    fun `given a glass, when mapping to entity, then should last be updated when it was logged`() {
        // Given
        val glass = Glass("early", volume = 8, VolumeUnit.Oz, Instant.fromEpochMilliseconds(1_000))

        // When
        val entity = mapper.toEntity(LocalDate(2026, 12, 21), glass)

        // Then
        assertThat(entity).isEqualTo(aGlassEntity("early", loggedAt = 1_000))
    }
}
