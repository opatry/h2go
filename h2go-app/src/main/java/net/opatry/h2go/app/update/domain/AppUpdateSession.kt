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

package net.opatry.h2go.app.update.domain

/**
 * The offers made since the app started. The store reports an update until it is installed, so without them each return
 * to the app would offer it again. A dismissed update is offered again at the next launch.
 */
class AppUpdateSession {
    private val offeredVersions = mutableSetOf<Int>()

    /** The store does not say which kind of update is in progress, and only an immediate one has a flow to go back to. */
    var startedKind: AppUpdateKind? = null
        private set

    fun isOffered(versionCode: Int): Boolean = versionCode in offeredVersions

    fun record(offer: AppUpdateStep.Offer) {
        offeredVersions += offer.versionCode
        startedKind = offer.kind
    }
}
