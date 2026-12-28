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

import android.content.Context
import android.util.Log
import net.opatry.h2go.diagnostics.Analytics
import net.opatry.h2go.diagnostics.AnalyticsEvent
import net.opatry.h2go.diagnostics.UserProperty
import net.opatry.h2go.diagnostics.formatEvent

/** Debug builds: analytics events go to Logcat only, nothing is sent. */
internal class LogcatAnalytics : Analytics {
    override fun send(event: AnalyticsEvent) {
        Log.i(TAG, "analytics " + formatEvent(event.name, event.attributes))
    }

    override fun setUserProperty(property: UserProperty, enabled: Boolean) {
        Log.i(TAG, "analytics user property " + property.value + "=" + enabled)
    }

    private companion object {
        const val TAG = "H2Go"
    }
}

@Suppress("UNUSED_PARAMETER")
fun buildAnalytics(context: Context): Analytics = LogcatAnalytics()
