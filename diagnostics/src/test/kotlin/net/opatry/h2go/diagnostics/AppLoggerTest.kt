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

package net.opatry.h2go.diagnostics

import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test

class AppLoggerTest {

    @Test
    fun `given an event without attributes, when formatting, then should keep only its name`() {
        // Given
        val name = "glass_added"

        // When
        val message = formatEvent(name, emptyMap())

        // Then
        assertThat(message).isEqualTo("glass_added")
    }

    @Test
    fun `given an event with attributes, when formatting, then should list them in order after the name`() {
        // Given
        val attributes = linkedMapOf("screen" to "Today", "count" to "3")

        // When
        val message = formatEvent("glass_added", attributes)

        // Then
        assertThat(message).isEqualTo("glass_added screen=Today count=3")
    }
}
