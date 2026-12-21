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

package net.opatry.h2go.preference.domain

import kotlin.math.roundToInt

/**
 * Volume unit and the bounds of the two values the user sets in it.
 * Values are stored in this unit; steps keep them round enough to tap through.
 */
enum class VolumeUnit(
    val defaultDailyTarget: Int,
    val dailyTargetRange: IntRange,
    val dailyTargetStep: Int,
    val defaultGlassVolume: Int,
    val glassVolumeRange: IntRange,
    val glassVolumeStep: Int,
) {
    Milliliter(
        defaultDailyTarget = 2000,
        dailyTargetRange = 500..6000,
        dailyTargetStep = 250,
        defaultGlassVolume = 250,
        glassVolumeRange = 50..1000,
        glassVolumeStep = 50,
    ),
    Oz(
        defaultDailyTarget = 64,
        dailyTargetRange = 16..200,
        dailyTargetStep = 4,
        defaultGlassVolume = 8,
        glassVolumeRange = 2..32,
        glassVolumeStep = 1,
    );

    companion object {
        private val OunceRegions = setOf("US", "LR", "MM")

        /** Unit a user from [countryCode] (ISO 3166 alpha-2) expects by default. */
        fun forCountry(countryCode: String): VolumeUnit =
            if (countryCode.uppercase() in OunceRegions) Oz else Milliliter
    }

    /** Next daily target one step up or down, always on a step and within bounds. */
    fun stepDailyTarget(current: Int, direction: Int): Int =
        snap(current + direction * dailyTargetStep, dailyTargetStep, dailyTargetRange)

    /** Next glass volume one step up or down, always on a step and within bounds. */
    fun stepGlassVolume(current: Int, direction: Int): Int =
        snap(current + direction * glassVolumeStep, glassVolumeStep, glassVolumeRange)
}

/** Converts the preferences to [unit], keeping the targets as close as steps allow. */
fun UserPreferences.withVolumeUnit(unit: VolumeUnit): UserPreferences {
    if (unit == volumeUnit) return this
    return copy(
        volumeUnit = unit,
        dailyTarget = snap(
            value = volumeUnit.convert(dailyTarget, to = unit),
            step = unit.dailyTargetStep,
            range = unit.dailyTargetRange,
        ),
        glassVolume = snap(
            value = volumeUnit.convert(glassVolume, to = unit),
            step = unit.glassVolumeStep,
            range = unit.glassVolumeRange,
        ),
    )
}

private const val MILLILITERS_PER_OUNCE = 29.5735

/** Exact value of a [volume] in this unit once expressed in the unit [to]. Round it only to show it. */
fun VolumeUnit.convert(volume: Int, to: VolumeUnit): Double = when {
    this == to -> volume.toDouble()
    to == VolumeUnit.Milliliter -> volume * MILLILITERS_PER_OUNCE
    else -> volume / MILLILITERS_PER_OUNCE
}

private fun snap(value: Int, step: Int, range: IntRange): Int = snap(value.toDouble(), step, range)

private fun snap(value: Double, step: Int, range: IntRange): Int =
    ((value / step).roundToInt() * step).coerceIn(range.first, range.last)
