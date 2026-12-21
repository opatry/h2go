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

package net.opatry.h2go.app.diagnostics

import android.util.Log
import net.opatry.h2go.diagnostics.AppLogger
import net.opatry.h2go.diagnostics.formatEvent

/** Debug builds: everything goes to Logcat, the same stream the release build reports. */
internal class LogcatAppLogger : AppLogger {
    override fun event(name: String, attributes: Map<String, String>) {
        Log.i(TAG, formatEvent(name, attributes))
    }

    override fun screen(name: String) {
        Log.i(TAG, "screen $name")
    }

    override fun nonFatal(error: Throwable, where: String) {
        Log.w(TAG, "non-fatal at $where", error)
    }

    private companion object {
        const val TAG = "H2Go"
    }
}

fun buildAppLogger(): AppLogger = LogcatAppLogger()
