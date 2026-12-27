/*
 * Copyright (c) 2026 Olivier Patry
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

package net.opatry.h2go.tracking.presentation

import kotlinx.datetime.LocalDate
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.CsvSource

class TodayUiStateTest {
    private val ready = TodayUiState.Ready(
        date = LocalDate(2026, 12, 21),
        isOunce = false,
        consumedVolume = 2000,
        target = 2000,
        glasses = emptyList(),
        emptyGlassCount = 0,
        glassVolume = 250,
    )

    @ParameterizedTest
    @CsvSource("GoalReachedFirst, true", "AdviceRising, false", "AdvicePeak, false")
    fun `given a message, when another prompt wants to show, then only advice should leave it no room`(
        motivation: TodayMotivation,
        expected: Boolean,
    ) {
        // When
        val hasRoom = ready.copy(motivation = motivation).hasRoomForPrompt

        // Then
        assertThat(hasRoom).isEqualTo(expected)
    }

    @Test
    fun `given the widget offer, when another prompt wants to show, then there should be no room`() {
        // When
        val hasRoom = ready.copy(isWidgetSuggested = true).hasRoomForPrompt

        // Then
        assertThat(hasRoom).isFalse()
    }
}
