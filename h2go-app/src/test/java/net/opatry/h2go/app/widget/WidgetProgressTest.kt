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

package net.opatry.h2go.app.widget

import kotlinx.datetime.LocalDate
import net.opatry.h2go.preference.domain.VolumeUnit
import net.opatry.h2go.tracking.domain.DayProgress
import net.opatry.h2go.tracking.domain.LoggedGlass
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.Arguments
import org.junit.jupiter.params.provider.Arguments.arguments
import org.junit.jupiter.params.provider.MethodSource
import java.util.Locale

internal class WidgetProgressTest {

    private fun dayWith(glassCount: Int, target: Int = 2000) = DayProgress(
        date = LocalDate(2026, 12, 22),
        unit = VolumeUnit.Milliliter,
        target = target,
        consumedVolume = glassCount * 250,
        glasses = List(glassCount) { LoggedGlass(id = "$it", volume = 250) },
        emptyGlassCount = (8 - glassCount).coerceAtLeast(0),
        glassVolume = 250,
    )

    @Test
    fun `given 3 glasses out of 8, when showing progress, then should tell the volume left`() {
        // When
        val progress = dayWith(glassCount = 3).toWidgetProgress()

        // Then
        assertThat(progress.glasses).isEqualTo(3)
        assertThat(progress.total).isEqualTo(8)
        assertThat(progress.fraction).isEqualTo(3f / 8f)
        assertThat(progress.remainingVolume).isEqualTo(1250)
        assertThat(progress.isTargetReached).isFalse()
        assertThat(progress.canRemove).isTrue()
    }

    @Test
    fun `given more glasses than the target, when showing progress, then should be full with nothing left`() {
        // When
        val progress = dayWith(glassCount = 10).toWidgetProgress()

        // Then
        assertThat(progress.total).isEqualTo(10)
        assertThat(progress.fraction).isEqualTo(1f)
        assertThat(progress.remainingVolume).isZero()
        assertThat(progress.isTargetReached).isTrue()
    }

    @Test
    fun `given no glass logged, when showing progress, then should not be removable`() {
        // When
        val progress = dayWith(glassCount = 0).toWidgetProgress()

        // Then
        assertThat(progress.canRemove).isFalse()
        assertThat(progress.fraction).isZero()
    }

    @Test
    fun `given no target, when showing progress, then should stay empty`() {
        // When
        val progress = dayWith(glassCount = 0, target = 0).toWidgetProgress()

        // Then
        assertThat(progress.fraction).isZero()
    }

    @ParameterizedTest
    @MethodSource("volumes")
    fun `given a volume, when displaying it, then should use the unit and separator of the user`(
        volume: Int,
        unit: VolumeUnit,
        locale: Locale,
        expected: DisplayVolume,
    ) {
        // When
        val displayed = displayVolume(volume, unit, locale)

        // Then
        assertThat(displayed).isEqualTo(expected)
    }

    private companion object {
        @JvmStatic
        fun volumes(): List<Arguments> = listOf(
            arguments(1250, VolumeUnit.Milliliter, Locale.FRANCE, DisplayVolume("1,25", DisplayUnit.Liter)),
            arguments(1250, VolumeUnit.Milliliter, Locale.UK, DisplayVolume("1.25", DisplayUnit.Liter)),
            arguments(1000, VolumeUnit.Milliliter, Locale.UK, DisplayVolume("1", DisplayUnit.Liter)),
            arguments(950, VolumeUnit.Milliliter, Locale.FRANCE, DisplayVolume("950", DisplayUnit.Milliliter)),
            arguments(40, VolumeUnit.Oz, Locale.US, DisplayVolume("40", DisplayUnit.Ounce)),
        )
    }
}
