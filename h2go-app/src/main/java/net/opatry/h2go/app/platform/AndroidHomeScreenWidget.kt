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

package net.opatry.h2go.app.platform

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import net.opatry.h2go.app.widget.H2GoWidgetReceiver
import net.opatry.h2go.tracking.domain.HomeScreenWidget

class AndroidHomeScreenWidget(
    private val context: Context,
) : HomeScreenWidget {
    private val manager get() = AppWidgetManager.getInstance(context)
    private val provider get() = ComponentName(context, H2GoWidgetReceiver::class.java)

    override fun isPinningSupported(): Boolean = manager.isRequestPinAppWidgetSupported

    override fun isPlaced(): Boolean = manager.getAppWidgetIds(provider).isNotEmpty()

    override fun requestPin() {
        manager.requestPinAppWidget(provider, null, null)
    }
}
