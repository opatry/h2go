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

import com.google.firebase.crashlytics.FirebaseCrashlytics
import net.opatry.h2go.diagnostics.AppLogger
import net.opatry.h2go.diagnostics.formatEvent

/**
 * Store builds: events and screens become breadcrumbs attached to the next crash report, the screen also
 * sets a custom key, and caught errors are recorded as non-fatal issues.
 */
internal class CrashlyticsAppLogger(private val crashlytics: FirebaseCrashlytics) : AppLogger {
    override fun event(name: String, attributes: Map<String, String>) {
        crashlytics.log(formatEvent(name, attributes))
    }

    override fun screen(name: String) {
        crashlytics.setCustomKey(KEY_SCREEN, name)
        crashlytics.log("screen $name")
    }

    override fun nonFatal(error: Throwable, where: String) {
        crashlytics.log("non-fatal at $where")
        crashlytics.recordException(error)
    }

    private companion object {
        const val KEY_SCREEN = "screen"
    }
}

fun buildAppLogger(): AppLogger = CrashlyticsAppLogger(FirebaseCrashlytics.getInstance())
