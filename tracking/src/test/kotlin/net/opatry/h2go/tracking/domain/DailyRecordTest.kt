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

import kotlinx.datetime.LocalDate
import net.opatry.h2go.preference.domain.VolumeUnit
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import kotlin.time.Instant

class DailyRecordTest {
    private val eightOunces = Glass("a", volume = 8, VolumeUnit.Oz, Instant.fromEpochMilliseconds(0))

    private fun aRecord(vararg glasses: Glass) = DailyRecord(
        date = LocalDate(2026, 12, 21),
        target = 64,
        unit = VolumeUnit.Oz,
        glasses = glasses.toList(),
    )

    @Test
    fun `given a day logged in ounces, when reading it in milliliters, then should convert every volume`() {
        // Given
        val record = aRecord(eightOunces)

        // When / Then
        assertThat(record.targetIn(VolumeUnit.Milliliter)).isEqualTo(1893)
        assertThat(record.consumedVolumeIn(VolumeUnit.Milliliter)).isEqualTo(237)
        assertThat(record.glasses.single().volumeIn(VolumeUnit.Milliliter)).isEqualTo(237)
    }

    @Test
    fun `given glasses in both units, when reading the total, then should round the sum and not each glass`() {
        // Given
        val record = aRecord(
            eightOunces,
            eightOunces.copy(id = "b"),
            eightOunces.copy(id = "c"),
            eightOunces.copy(id = "d", volume = 250, unit = VolumeUnit.Milliliter),
        )

        // When
        val consumed = record.consumedVolumeIn(VolumeUnit.Milliliter)

        // Then
        assertThat(consumed).isEqualTo(960) // 3 × 236.588 + 250 = 959.76, not 3 × 237 + 250
    }

    @Test
    fun `given a day without glass, when reading the total, then should be zero`() {
        // When / Then
        assertThat(aRecord().consumedVolumeIn(VolumeUnit.Milliliter)).isZero()
    }
}
