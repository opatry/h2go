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

package net.opatry.h2go.tracking.presentation

import kotlinx.datetime.LocalDate
import net.opatry.h2go.tracking.presentation.TodayMotivation.AdvicePeak
import net.opatry.h2go.tracking.presentation.TodayMotivation.AdviceRising

sealed interface TodayUiState {
    data object Idle : TodayUiState

    /** Volumes are all in the same unit, ounces when [isOunce] and milliliters otherwise. */
    data class Ready(
        val date: LocalDate,
        val isOunce: Boolean,
        val consumedVolume: Int,
        val target: Int,
        val glasses: List<GlassItem>,
        val emptyGlassCount: Int,
        val glassVolume: Int,
        /** Previous and next day arrows, shown for a past day only. */
        val showsNavigation: Boolean = false,
        val canGoNext: Boolean = false,
        /** Editing it shows an info message. */
        val isFarInPast: Boolean = false,
        /** Encouragement under the progress, null for a past day or when there is nothing to say. */
        val motivation: TodayMotivation? = null,
        /** The sheet offering the home screen widget is open. */
        val isWidgetSuggested: Boolean = false,
    ) : TodayUiState {
        /** Progress towards the target, from 0 to 1. Stays at 1 past the target. */
        val waterLevel: Float get() = (consumedVolume.toFloat() / target).coerceAtMost(1f)

        /** Nothing on screen asks for attention: neither the widget offer nor the advice against drinking too much. */
        val hasRoomForPrompt: Boolean
            get() = !isWidgetSuggested && motivation != AdviceRising && motivation != AdvicePeak
    }
}

/** One-shot messages for the screen, shown once. */
sealed interface TodayEvent {
    data object EditedFarInPast : TodayEvent
}

data class GlassItem(
    val id: String,
    val volume: Int,
)
