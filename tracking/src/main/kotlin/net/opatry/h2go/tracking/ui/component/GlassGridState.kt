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

package net.opatry.h2go.tracking.ui.component

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import net.opatry.h2go.designsystem.H2GoMotion
import net.opatry.h2go.tracking.presentation.GlassItem

/** A removed glass that stays at [index] of the grid while its water drains. */
internal data class DrainingGlass(val glass: GlassItem, val index: Int)

/** The stored glasses, with those already removed but still draining at the place they had. */
internal fun List<GlassItem>.withDraining(draining: List<DrainingGlass>): List<GlassItem> {
    val stored = this
    return toMutableList().apply {
        draining
            .filter { drained -> stored.none { it.id == drained.glass.id } }
            .sortedBy(DrainingGlass::index)
            .forEach { add(it.index.coerceAtMost(size), it.glass) }
    }
}

/** Drops the glass that is empty now: those after it move one place back. */
internal fun List<DrainingGlass>.afterDrained(glassId: String): List<DrainingGlass> {
    val drained = find { it.glass.id == glassId } ?: return this
    return (this - drained).map { if (it.index > drained.index) it.copy(index = it.index - 1) else it }
}

/**
 * Water of the glasses of a day. It outlives the cells, which the grid drops when they scroll out of view. The [glasses]
 * known from the start are full; those added later fill up once.
 */
@Stable
internal class GlassGridState(glasses: List<GlassItem>) {
    private val levels = glasses.associateTo(mutableMapOf()) { it.id to Animatable(1f) }

    var draining by mutableStateOf(emptyList<DrainingGlass>())
        private set

    fun level(glassId: String): Animatable<Float, AnimationVector1D> = levels.getOrPut(glassId) { Animatable(0f) }

    fun isDraining(glassId: String): Boolean = draining.any { it.glass.id == glassId }

    suspend fun fill(glassId: String) {
        if (!isDraining(glassId)) level(glassId).animateTo(1f, tween(H2GoMotion.FILL))
    }

    suspend fun drain(glass: GlassItem, index: Int) {
        draining = draining + DrainingGlass(glass, index)
        level(glass.id).animateTo(0f, tween(H2GoMotion.FILL))
        draining = draining.afterDrained(glass.id)
    }
}
