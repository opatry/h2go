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

/**
 * Encouragement shown on Today. Each situation has three phrasings, picked by day of year.
 * Goal reached takes precedence over pace.
 */
enum class MotivationMessage {
    BehindFirst,
    BehindSecond,
    BehindThird,
    OnPaceFirst,
    OnPaceSecond,
    OnPaceThird,
    GoalReachedFirst,
    GoalReachedSecond,
    GoalReachedThird,
}

private const val PHRASINGS_PER_SITUATION = 3

/** Message for the progress of a day, or null when there is nothing to say. */
fun motivationFor(consumedVolume: Int, target: Int, dayOfYear: Int): MotivationMessage? {
    if (target <= 0) return null
    val variant = dayOfYear % PHRASINGS_PER_SITUATION
    return when {
        consumedVolume >= target -> listOf(
            MotivationMessage.GoalReachedFirst,
            MotivationMessage.GoalReachedSecond,
            MotivationMessage.GoalReachedThird,
        )[variant]
        // Half the target is the pace expected at the middle of the reminder window.
        consumedVolume * 2 < target -> listOf(
            MotivationMessage.BehindFirst,
            MotivationMessage.BehindSecond,
            MotivationMessage.BehindThird,
        )[variant]
        else -> listOf(
            MotivationMessage.OnPaceFirst,
            MotivationMessage.OnPaceSecond,
            MotivationMessage.OnPaceThird,
        )[variant]
    }
}
