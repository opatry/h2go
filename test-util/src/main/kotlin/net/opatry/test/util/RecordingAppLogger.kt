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

package net.opatry.test.util

import net.opatry.h2go.diagnostics.AppLogger

/** Keeps what the app reported, in order, for tests to assert on. */
class RecordingAppLogger : AppLogger {
    data class Event(val name: String, val attributes: Map<String, String>)

    data class NonFatal(val error: Throwable, val where: String)

    val events = mutableListOf<Event>()
    val screens = mutableListOf<String>()
    val nonFatals = mutableListOf<NonFatal>()

    override fun event(name: String, attributes: Map<String, String>) {
        events += Event(name, attributes)
    }

    override fun screen(name: String) {
        screens += name
    }

    override fun nonFatal(error: Throwable, where: String) {
        nonFatals += NonFatal(error, where)
    }
}
