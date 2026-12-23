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

import kotlinx.coroutines.test.runTest
import net.opatry.h2go.diagnostics.AppLogger
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import kotlin.coroutines.cancellation.CancellationException

internal class WidgetActionsTest {

    private class RecordingLogger : AppLogger {
        val events = mutableListOf<String>()
        val errors = mutableListOf<Pair<Throwable, String>>()

        override fun event(name: String, attributes: Map<String, String>) {
            events += name
        }

        override fun screen(name: String) = Unit

        override fun nonFatal(error: Throwable, where: String) {
            errors += error to where
        }
    }

    @Test
    fun `given the action succeeds, when running it, then should log its event only`() = runTest {
        // Given
        val logger = RecordingLogger()

        // When
        runGlassAction(logger, event = "glass_added_from_widget", where = "widget.add_glass") { }

        // Then
        assertThat(logger.events).containsExactly("glass_added_from_widget")
        assertThat(logger.errors).isEmpty()
    }

    @Test
    fun `given the action fails, when running it, then should log the error with its place and no event`() = runTest {
        // Given
        val logger = RecordingLogger()
        val failure = IllegalStateException("database closed")

        // When
        runGlassAction(logger, event = "glass_added_from_widget", where = "widget.add_glass") { throw failure }

        // Then
        assertThat(logger.events).isEmpty()
        assertThat(logger.errors).containsExactly(failure to "widget.add_glass")
    }

    @Test
    fun `given the coroutine is cancelled, when running the action, then should rethrow and log nothing`() = runTest {
        // Given
        val logger = RecordingLogger()
        val cancellation = CancellationException("cancelled")

        // When
        val thrown = try {
            runGlassAction(logger, event = "glass_removed_from_widget", where = "widget.remove_glass") {
                throw cancellation
            }
            null
        } catch (exception: CancellationException) {
            exception
        }

        // Then
        assertThat(thrown).isSameAs(cancellation)
        assertThat(logger.events).isEmpty()
        assertThat(logger.errors).isEmpty()
    }
}
